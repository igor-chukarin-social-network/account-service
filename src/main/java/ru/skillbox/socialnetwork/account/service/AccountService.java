package ru.skillbox.socialnetwork.account.service;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import lombok.extern.slf4j.Slf4j;
import ru.skillbox.socialnetwork.account.client.AuthClient;
import ru.skillbox.socialnetwork.account.dto.*;
import ru.skillbox.socialnetwork.account.entity.AccountEntity;
import ru.skillbox.socialnetwork.account.dto.AccountStatus;
import ru.skillbox.socialnetwork.account.repository.AccountRepository;
import ru.skillbox.socialnetwork.authentication.events.NewUserRegisteredEvent;

import java.time.LocalDateTime;
import java.util.List;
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
                .isBlocked(false)
                .isDeleted(false)
                .regDate(LocalDateTime.now())
                .createdOn(LocalDateTime.now())
                .build();

        accountRepository.save(account);
        log.info("✅ Аккаунт сохранён: id={}, email={}", account.getId(), account.getEmail());
    }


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

    public Page<AccountDto> getAccountsByIds(List<UUID> ids, Pageable pageable) {
        if (ids == null || ids.isEmpty()) {
            return Page.empty(pageable);
        }

        List<AccountEntity> entities = accountRepository.findByIdIn(ids);

        List<AccountDto> accounts = entities.stream()
                .map(this::mapToDto) // ✅ Используем существующий mapToDto
                .collect(Collectors.toList());

        // ✅ Сравниваем UUID.fromString(dto.getId) с входящим списком UUID
        List<AccountDto> filteredAccounts = accounts.stream()
                .filter(dto -> ids.contains(dto.getId()))
                .collect(Collectors.toList());

        int start = (int) Math.min(pageable.getOffset(), filteredAccounts.size());
        int end = Math.min(start + pageable.getPageSize(), filteredAccounts.size());

        List<AccountDto> pagedContent = filteredAccounts.subList(start, end);

        return new PageImpl<>(pagedContent, pageable, filteredAccounts.size());
    }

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

    public AccountDto createAccount(AccountDto dto) {
        log.info("🆕 Создание нового аккаунта: {}", dto.getEmail());
        accountValidator.validateCreate(dto);

        AccountEntity entity = new AccountEntity();
        mapToEntity(dto, entity);

        entity.setRegDate(LocalDateTime.now());
        entity.setCreatedOn(LocalDateTime.now());
        entity.setUpdatedOn(LocalDateTime.now());
        entity.setIsBlocked(false);
        entity.setIsDeleted(false);

        AccountEntity saved = accountRepository.save(entity);
        log.info("✅ Аккаунт создан успешно: id={}, email={}", saved.getId(), saved.getEmail());
        return mapToDto(saved);
    }

    @CacheEvict(cacheNames = {"account", "account_status"}, key = "#id")
    public AccountDto updateCurrentAccount(UUID id, AccountDto dto) {
        log.info("✏️ Обновление аккаунта: {}", id);

        AccountEntity existing = accountRepository.findById(id)
                .orElseThrow(() -> {
                    log.error("❌ Аккаунт не найден для обновления: {}", id);
                    return new RuntimeException("Account not found");
                });

        checkAccountAvailability(existing);
        accountValidator.validateUpdate(dto, existing.getEmail());

        mapToEntity(dto, existing);

        existing.setUpdatedOn(LocalDateTime.now());
        AccountEntity updated = accountRepository.save(existing);
        return mapToDto(updated);
    }

    @CacheEvict(cacheNames = {"account", "account_status"}, key = "#id")
    public void deleteAccount(UUID id) {
        log.info("🗑️ Удаление аккаунта: {}", id);

        AccountEntity entity = accountRepository.findById(id)
                .orElseThrow(() -> {
                    log.error("❌ Аккаунт не найден для удаления: {}", id);
                    return new RuntimeException("Account not found");
                });

        entity.setIsDeleted(true);
        entity.setUpdatedOn(LocalDateTime.now());
        accountRepository.save(entity);
        log.info("✅ Аккаунт помечен как удаленный: {}", id);
    }

    public Page<AccountDto> getAll(int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        Page<AccountEntity> entities = accountRepository.findAll(pageable);
        return entities.map(this::mapToDto);
    }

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

    public Page<AccountDto> searchByFilter(AccountByFilterDto filterDto) {
        AccountSearchDto searchDto = filterDto.getAccountSearchDto();
        Pageable pageable = PageRequest.of(
                filterDto.getPageNumber() != null ? filterDto.getPageNumber() : 0,
                filterDto.getPageSize() != null ? filterDto.getPageSize() : 10
        );

        log.info("🔍 [SERVICE] searchByFilter - Начало поиска по фильтру");
        log.info("📋 [SERVICE] Параметры поиска:");
        log.info("   - IDs: {}", searchDto.getIds());
        log.info("   - Author: {}", searchDto.getAuthor());
        log.info("   - FirstName: {}", searchDto.getFirstName());
        log.info("   - LastName: {}", searchDto.getLastName());
        log.info("   - City: {}", searchDto.getCity());
        log.info("   - Country: {}", searchDto.getCountry());
        log.info("   - IsBlocked: {}", searchDto.getIsBlocked());
        log.info("   - IsDeleted: {}", searchDto.getIsDeleted());
        log.info("   - BirthDateFrom: {}", searchDto.getBirthDateFrom());
        log.info("   - BirthDateTo: {}", searchDto.getBirthDateTo());
        log.info("   - Pageable: page={}, size={}", pageable.getPageNumber(), pageable.getPageSize());

        Page<AccountEntity> result = accountRepository.searchByFilter(
                searchDto.getIds(),
                //searchDto.getEmail(),
                searchDto.getAuthor(),
                searchDto.getFirstName(),
                searchDto.getLastName(),
                searchDto.getCity(),
                searchDto.getCountry(),
                searchDto.getIsBlocked(),
                searchDto.getIsDeleted(),
                searchDto.getBirthDateFrom(),
                searchDto.getBirthDateTo(),
                pageable
        );
        log.info("✅ Найдено {} аккаунтов по фильтру", result.getTotalElements());
        return result.map(this::mapToDto);
    }

    public List<AccountDto> find(List<UUID> ids) {
        List<AccountEntity> entities = accountRepository.findAllById(ids);
        return entities.stream().map(this::mapToDto).collect(Collectors.toList());
    }

    public List<AccountDto> search(String query) {
        List<AccountEntity> entities = accountRepository.findByQuery("%" + query.toLowerCase() + "%");
        return entities.stream().map(this::mapToDto).collect(Collectors.toList());
    }

    public List<String> getAccountIds() {
        return accountRepository.findAllIds()
                .stream()
                .map(UUID::toString)
                .collect(Collectors.toList());
    }

    /**
     * Получить статус аккаунта.
     * ВАЖНО: userId должен быть извлечён из JWT токена внешним фильтром.
     */
    public AccountStatus getAccountStatus(UUID userId) {
        log.info("Получение статуса аккаунта для userId: {}", userId);

        AccountEntity account = accountRepository.findById(userId)
                .orElseThrow(() -> {
                    log.error("❌ Аккаунт не найден: {}", userId);
                    return new RuntimeException("Account not found");
                });

        // СОЗДАЕМ DTO record вместо enum
        AccountStatus status = new AccountStatus(
                account.getId(),                    // UUID id
                Boolean.TRUE.equals(account.getIsDeleted()),  // boolean isDeleted
                Boolean.TRUE.equals(account.getIsBlocked()),  // boolean isBlocked
                false                               // boolean isNotFound (всегда false, т.к. аккаунт найден)
        );

        log.info("Статус аккаунта: id={}, deleted={}, blocked={}, notFound={}",
                status.id(), status.isDeleted(), status.isBlocked(), status.isNotFound());
        return status;
    }

    // === Приватные методы маппинга ===

    /**
     * Определяет статус аккаунта на основе полей entity
     */
//    private AccountStatus determineAccountStatus(AccountEntity account) {
//        if (Boolean.TRUE.equals(account.getIsDeleted())) {
//            return AccountStatus.DELETED;
//        } else if (Boolean.TRUE.equals(account.getIsBlocked())) {
//            return AccountStatus.BLOCKED;
//        } else {
//            return AccountStatus.ACTIVE;
//        }
//    }

    //  метод для GET /search
    public Page<AccountDto> searchWithPagination(
            List<UUID> ids, String author, String firstName, String lastName,
            String city, String country, Boolean isBlocked, Boolean isDeleted,
            Integer ageTo, Integer ageFrom, Pageable pageable) {

        // ✅ РАСЧЕТ ДАТ НА ОСНОВЕ ВОЗРАСТА
        LocalDateTime birthDateTo = null;
        LocalDateTime birthDateFrom = null;

        if (ageFrom != null) {
            birthDateTo = LocalDateTime.now().minusYears(ageFrom).withHour(0).withMinute(0).withSecond(0);
        }
        if (ageTo != null) {
            birthDateFrom = LocalDateTime.now().minusYears(ageTo + 1).plusDays(1).withHour(0).withMinute(0).withSecond(0);
        }

        Page<AccountEntity> result = accountRepository.searchByFilter(
                ids, author, firstName, lastName, city, country,
                isBlocked, isDeleted,
                birthDateFrom,
                birthDateTo,
                pageable);

        return result.map(this::mapToDto);
    }

    private AccountDto mapToDto(AccountEntity entity) {
        AccountDto dto = new AccountDto();
        dto.setId(entity.getId()); //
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

        return dto;
    }

    private void mapToEntity(AccountDto dto, AccountEntity entity) {
        if (dto.getEmail() != null) entity.setEmail(dto.getEmail());
        if (dto.getPhone() != null) entity.setPhone(dto.getPhone());
        if (dto.getPhoto() != null) entity.setPhoto(dto.getPhoto());
        if (dto.getAbout() != null) entity.setAbout(dto.getAbout());
        if (dto.getCity() != null) entity.setCity(dto.getCity());
        if (dto.getCountry() != null) entity.setCountry(dto.getCountry());
        if (dto.getFirstName() != null) entity.setFirstName(dto.getFirstName());
        if (dto.getLastName() != null) entity.setLastName(dto.getLastName());

        // ✅ Прямое присвоение без парсинга из String
        if (dto.getBirthDate() != null) entity.setBirthDate(dto.getBirthDate());
        if (dto.getLastOnlineTime() != null) entity.setLastOnlineTime(dto.getLastOnlineTime());
        if (dto.getIsOnline() != null) entity.setIsOnline(dto.getIsOnline());
        if (dto.getIsBlocked() != null) entity.setIsBlocked(dto.getIsBlocked());
        if (dto.getIsDeleted() != null) entity.setIsDeleted(dto.getIsDeleted());
        if (dto.getPhotoName() != null) entity.setPhotoName(dto.getPhotoName());
        if (dto.getEmojiStatus() != null) entity.setEmojiStatus(dto.getEmojiStatus());

        entity.setUpdatedOn(LocalDateTime.now());
    }
}