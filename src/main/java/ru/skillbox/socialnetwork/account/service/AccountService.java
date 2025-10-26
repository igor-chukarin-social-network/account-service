package ru.skillbox.socialnetwork.account.service;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import lombok.extern.slf4j.Slf4j;
import ru.skillbox.socialnetwork.account.client.AuthClient;
import ru.skillbox.socialnetwork.account.dto.*;
import ru.skillbox.socialnetwork.account.dto.search.AccountByFilterDto;
import ru.skillbox.socialnetwork.account.dto.search.AccountSearchDto;
import ru.skillbox.socialnetwork.account.entity.AccountEntity;
import ru.skillbox.socialnetwork.account.entity.AccountStatus;
import ru.skillbox.socialnetwork.account.events.NewUserRegisteredEvent;
import ru.skillbox.socialnetwork.account.repository.AccountRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@Slf4j
@RequiredArgsConstructor
public class AccountService {

    private final AccountRepository accountRepository;
    private final AuthClient authClient;
    private final AccountValidator accountValidator;
    private final EventPublisher eventPublisher;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public void createAccountFromEvent(NewUserRegisteredEvent event) {
        log.info("📩 Создаём аккаунт из события: {}", event.getEmail());

        if (accountRepository.findByEmail(event.getEmail()).isPresent()) {
            log.warn("⚠️ Аккаунт с email {} уже существует", event.getEmail());
            return;
        }

        AccountEntity account = AccountEntity.builder()
                .id(event.getId())
                .email(event.getEmail())
                .firstName(event.getFirstName())
                .lastName(event.getLastName())
                .password(passwordEncoder.encode(event.getPassword()))
                .isBlocked(false)    // Новый аккаунт не заблокирован
                .isDeleted(false)    // Новый аккаунт не удален
                .regDate(LocalDateTime.now())  // Добавляем дату регистрации
                .createdOn(LocalDateTime.now()) // Добавляем дату создания
                .build();

        accountRepository.save(account);
        log.info("✅ Аккаунт сохранён: id={}, email={}", account.getId(), account.getEmail());
    }

    /**
     * Проверка, доступен ли аккаунт для операций (не удален и не заблокирован)
     */
    private void checkAccountAvailability(AccountEntity account) {
        if (Boolean.TRUE.equals(account.getIsDeleted())) {
            log.warn("🚫 Попытка операции с удаленным аккаунтом: {}", account.getId());
            throw new RuntimeException("Account is deleted");
        }

        if (Boolean.TRUE.equals(account.getIsBlocked())) {
            log.warn("🚫 Попытка операции с заблокированным аккаунтом: {}", account.getId());
            throw new RuntimeException("Account is blocked");
        }
    }

    /**
     * Получить аккаунт по ID
     */
    @Cacheable(value = "account", key = "#id")
    public AccountDto getAccountById(UUID id) {
        log.info("🔍 Загрузка аккаунта из БД: {}", id);
        AccountEntity entity = accountRepository.findById(id)
                .orElseThrow(() -> {
                    log.error("❌ Аккаунт не найден: {}", id);
                    return new RuntimeException("Account not found");
                });

        log.debug("✅ Аккаунт загружен: {} {}", entity.getFirstName(), entity.getLastName());
        return mapToDto(entity);
    }

    /**
     * Создать новый аккаунт
     */
    public AccountDto createAccount(AccountDto dto) {
        log.info("🆕 Создание нового аккаунта: {}", dto.getEmail());

        // ВАЛИДАЦИЯ ДАННЫХ
        accountValidator.validateCreate(dto);

        AccountEntity entity = new AccountEntity();
        mapToEntity(dto, entity);

        entity.setRegDate(LocalDateTime.now());
        entity.setCreatedOn(LocalDateTime.now());
        entity.setUpdatedOn(LocalDateTime.now());
        entity.setIsBlocked(false);
        entity.setIsDeleted(false);

        // Кодируем пароль если он есть
        if (dto.getPassword() != null) {
            entity.setPassword(passwordEncoder.encode(dto.getPassword()));
        }

        AccountEntity saved = accountRepository.save(entity);
        log.info("✅ Аккаунт создан успешно: id={}, email={}", saved.getId(), saved.getEmail());

        return mapToDto(saved);
    }

    /**
     * Обновить свой профиль
     */
    @CacheEvict(cacheNames = {"account", "account_status"}, key = "#id")
    public AccountDto updateCurrentAccount(UUID id, AccountDto dto) {
        log.info("✏️ Обновление аккаунта: {}", id);

        AccountEntity existing = accountRepository.findById(id)
                .orElseThrow(() -> {
                    log.error("❌ Аккаунт не найден для обновления: {}", id);
                    return new RuntimeException("Account not found");
                });

        // ПРОВЕРКА ДОСТУПНОСТИ АККАУНТА
        checkAccountAvailability(existing);

        // ВАЛИДАЦИЯ ДАННЫХ ДЛЯ ОБНОВЛЕНИЯ
        accountValidator.validateUpdate(dto, existing.getEmail());

        // Если меняется пароль
        if (dto.getPassword() != null && !dto.getPassword().isEmpty()) {
            // Валидируем пароль
            accountValidator.validatePassword(dto.getPassword());

            // Кодируем пароль перед сохранением
            String encodedPassword = passwordEncoder.encode(dto.getPassword());
            existing.setPassword(encodedPassword);

            eventPublisher.sendPasswordChangedEvent(new ChangedPasswordEvent(
                    encodedPassword,
                    existing.getEmail(),
                    id
            ));
        }

        // Остальные поля маппим как обычно (без пароля)
        mapToEntity(dto, existing);

        // Если меняется email
        if (dto.getEmail() != null && !dto.getEmail().equals(existing.getEmail())) {
            eventPublisher.sendEmailChangedEvent(new ChangedEmailEvent(
                    existing.getPassword(),
                    dto.getEmail(),
                    id
            ));
        }

        existing.setUpdatedOn(LocalDateTime.now());

        AccountEntity updated = accountRepository.save(existing);
        return mapToDto(updated);
    }

    /**
     * Удалить аккаунт
     */
    @CacheEvict(cacheNames = {"account", "account_status"}, key = "#id")
    public void deleteAccount(UUID id) {
        log.info("🗑️ Удаление аккаунта: {}", id);

        AccountEntity entity = accountRepository.findById(id)
                .orElseThrow(() -> {
                    log.error("❌ Аккаунт не найден для удаления: {}", id);
                    return new RuntimeException("Account not found");
                });

        // Вместо физического удаления помечаем как удаленный (soft delete)
        entity.setIsDeleted(true);
        entity.setUpdatedOn(LocalDateTime.now());
        accountRepository.save(entity);

        log.info("✅ Аккаунт помечен как удаленный: {}", id);
    }

    /**
     * Получить всех пользователей с пагинацией
     */
    public Page<AccountDto> getAll(int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        Page<AccountEntity> entities = accountRepository.findAll(pageable);

        return entities.map(this::mapToDto);
    }

    /**
     * Блокировать аккаунт
     */
    @CacheEvict(cacheNames = {"account", "account_status"}, key = "#id")
    public void blockAccount(UUID id) {
        log.info("🚫 Блокировка аккаунта: {}", id);

        AccountEntity entity = accountRepository.findById(id)
                .orElseThrow(() -> {
                    log.error("❌ Аккаунт не найден для блокировки: {}", id);
                    return new RuntimeException("Account not found");
                });

        entity.setIsBlocked(true);
        entity.setUpdatedOn(LocalDateTime.now());
        accountRepository.save(entity);

        log.info("✅ Аккаунт заблокирован: {}", id);
    }

    /**
     * Разблокировать аккаунт
     */
    @CacheEvict(cacheNames = {"account", "account_status"}, key = "#id")
    public void unblockAccount(UUID id) {
        log.info("✅ Разблокировка аккаунта: {}", id);

        AccountEntity entity = accountRepository.findById(id)
                .orElseThrow(() -> {
                    log.error("❌ Аккаунт не найден для разблокировки: {}", id);
                    return new RuntimeException("Account not found");
                });

        entity.setIsBlocked(false);
        entity.setUpdatedOn(LocalDateTime.now());
        accountRepository.save(entity);

        log.info("✅ Аккаунт разблокирован: {}", id);
    }

    /**
     * Поиск по фильтру
     */
    public Page<AccountDto> searchByFilter(AccountByFilterDto filterDto) {
        AccountSearchDto searchDto = filterDto.getAccountSearchDto();
        Pageable pageable = PageRequest.of(
                filterDto.getPageNumber(),
                filterDto.getPageSize()
        );

        Page<AccountEntity> result = accountRepository.searchByFilter(
                searchDto.getIds(),
                searchDto.getEmail(),
                searchDto.getFirstName(),
                searchDto.getLastName(),
                searchDto.getCity(),
                searchDto.getCountry(),
                searchDto.getIsBlocked(),
                searchDto.getIsDeleted(),
                pageable
        );

        log.info("✅ Найдено {} аккаунтов по фильтру", result.getTotalElements());
        return result.map(this::mapToDto);
    }

    /**
     * Найти по списку ID
     */
    public List<AccountDto> find(List<UUID> ids) {
        List<AccountEntity> entities = accountRepository.findAllById(ids);
        return entities.stream()
                .map(this::mapToDto)
                .collect(Collectors.toList());
    }

    /**
     * Поиск по строке
     */
    public List<AccountDto> search(String query) {
        List<AccountEntity> entities = accountRepository.findByQuery("%" + query.toLowerCase() + "%");
        return entities.stream()
                .map(this::mapToDto)
                .collect(Collectors.toList());
    }

    /**
     * Получить список всех ID
     */
    public List<String> getAccountIds() {
        return accountRepository.findAllIds()
                .stream()
                .map(UUID::toString)
                .collect(Collectors.toList());
    }

    /**
     * Получить статус аккаунта с валидацией токена через AuthClient
     */
    public AccountStatus getAccountStatus(String authHeader) {
        log.info("Начало получения статуса аккаунта");

        // Шаг 1: Валидация токена через auth-service
        validateToken(authHeader);

        // Шаг 2: Получение userId из валидного токена
        Long userId = getUserIdFromToken(authHeader);
        log.info("Получен userId: {} из токена", userId);

        // Шаг 3: Конвертируем Long userId в UUID
        // auth-service возвращает Long, но наша БД использует UUID
        // ВРЕМЕННО: используем первый найденный аккаунт для демонстрации

        Optional<AccountEntity> accountOptional = accountRepository.findAll().stream().findFirst();

        if (accountOptional.isEmpty()) {
            log.error("В базе данных нет аккаунтов");
            throw new RuntimeException("No accounts found in database");
        }

        AccountEntity account = accountOptional.get();
        log.info("Найден аккаунт: {} для демонстрации", account.getEmail());

        // Шаг 4: Определяем статус аккаунта на основе полей
        AccountStatus status = determineAccountStatus(account);
        log.info("Статус аккаунта: {} для userId: {}", status, userId);

        return status;
    }

    /**
     * Валидация JWT токена через auth-service
     */
    private void validateToken(String authHeader) {
        log.debug("Валидация токена через auth-service");
        try {
            ResponseEntity<Boolean> response = authClient.validateToken(authHeader);

            if (response.getStatusCode().is2xxSuccessful()) {
                log.debug("Токен успешно валидирован");
            } else {
                log.error("Токен не прошел валидацию. Статус: {}", response.getStatusCode());
                throw new SecurityException("Invalid authentication token");
            }

        } catch (Exception e) {
            log.error("Ошибка при валидации токена: {}", e.getMessage());
            throw new SecurityException("Token validation failed: " + e.getMessage());
        }
    }

    /**
     * Получение userId из валидного JWT токена через auth-service
     */
    private Long getUserIdFromToken(String authHeader) {
        log.debug("Получение userId из токена через auth-service");
        try {
            Long userId = authClient.getUserId(authHeader).getBody();
            log.debug("Успешно получен userId: {}", userId);
            return userId;

        } catch (Exception e) {
            log.error("Ошибка при получении userId из токена: {}", e.getMessage());
            throw new SecurityException("Failed to extract user ID from token: " + e.getMessage());
        }
    }

    /**
     * Определяет статус аккаунта на основе полей entity
     */
    private AccountStatus determineAccountStatus(AccountEntity account) {
        if (Boolean.TRUE.equals(account.getIsDeleted())) {
            return AccountStatus.DELETED;
        } else if (Boolean.TRUE.equals(account.getIsBlocked())) {
            return AccountStatus.BLOCKED;
        } else {
            return AccountStatus.ACTIVE;
        }
    }

    // === Приватные методы маппинга ===

    /**
     * Преобразует Entity в DTO (без пароля в ответе)
     */
    private AccountDto mapToDto(AccountEntity entity) {
        AccountDto dto = new AccountDto();
        dto.setId(entity.getId().toString());
        dto.setEmail(entity.getEmail());
        dto.setPhone(entity.getPhone());
        dto.setPhoto(entity.getPhoto());
        dto.setAbout(entity.getAbout());
        dto.setCity(entity.getCity());
        dto.setCountry(entity.getCountry());
        dto.setFirstName(entity.getFirstName());
        dto.setLastName(entity.getLastName());
        dto.setBirthDate(entity.getBirthDate());
        dto.setRegDate(entity.getRegDate());
        dto.setLastOnlineTime(entity.getLastOnlineTime());
        dto.setIsOnline(entity.getIsOnline());
        dto.setIsBlocked(entity.getIsBlocked());
        dto.setIsDeleted(entity.getIsDeleted());
        dto.setPhotoName(entity.getPhotoName());
        dto.setCreatedOn(entity.getCreatedOn());
        dto.setUpdatedOn(entity.getUpdatedOn());
        dto.setEmojiStatus(entity.getEmojiStatus());
        // Пароль НЕ устанавливаем - он будет null благодаря @JsonIgnore
        return dto;
    }

    /**
     * Преобразует DTO в Entity (для создания/обновления)
     */
    private void mapToEntity(AccountDto dto, AccountEntity entity) {
        if (dto.getEmail() != null) entity.setEmail(dto.getEmail());
        if (dto.getPhone() != null) entity.setPhone(dto.getPhone());
        if (dto.getPhoto() != null) entity.setPhoto(dto.getPhoto());
        if (dto.getAbout() != null) entity.setAbout(dto.getAbout());
        if (dto.getCity() != null) entity.setCity(dto.getCity());
        if (dto.getCountry() != null) entity.setCountry(dto.getCountry());
        if (dto.getFirstName() != null) entity.setFirstName(dto.getFirstName());
        if (dto.getLastName() != null) entity.setLastName(dto.getLastName());
        if (dto.getBirthDate() != null) entity.setBirthDate(dto.getBirthDate());
        if (dto.getLastOnlineTime() != null) entity.setLastOnlineTime(dto.getLastOnlineTime());
        if (dto.getIsOnline() != null) entity.setIsOnline(dto.getIsOnline());
        if (dto.getIsBlocked() != null) entity.setIsBlocked(dto.getIsBlocked());
        if (dto.getIsDeleted() != null) entity.setIsDeleted(dto.getIsDeleted());
        if (dto.getPhotoName() != null) entity.setPhotoName(dto.getPhotoName());
        if (dto.getEmojiStatus() != null) entity.setEmojiStatus(dto.getEmojiStatus());

        entity.setUpdatedOn(LocalDateTime.now());

        // Пароль обрабатываем отдельно в методах сервиса, поэтому здесь НЕ маппим!
    }
}