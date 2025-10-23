package ru.skillbox.socialnetwork.account.service;

import jakarta.transaction.Transactional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import lombok.extern.slf4j.Slf4j;
import ru.skillbox.socialnetwork.account.dto.AccountDto;
import ru.skillbox.socialnetwork.account.dto.AccountStatusResponse;
import ru.skillbox.socialnetwork.account.dto.ChangedEmailEvent;
import ru.skillbox.socialnetwork.account.dto.ChangedPasswordEvent;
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

public class AccountService {

    private final AccountRepository accountRepository;
    @Autowired
    private EventPublisher eventPublisher;

    @Autowired
    private PasswordEncoder passwordEncoder;

    public AccountService(AccountRepository accountRepository) {
        this.accountRepository = accountRepository;
    }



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
                .status(AccountStatus.ACTIVE) // Теперь из пакета entity
                .build();

        accountRepository.save(account);
        log.info("✅ Аккаунт сохранён: id={}, email={}", account.getId(), account.getEmail());
    }

    /**
     * Получить аккаунт по ID
     */
    @Cacheable(value = "account", key = "#id")
    public AccountDto getAccountById(UUID id) {
        log.info("🔍 Загрузка аккаунта из БД: {}", id);
        AccountEntity entity = accountRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Account not found"));
        return mapToDto(entity);
    }

    /**
     * Создать новый аккаунт
     */
    public AccountDto createAccount(AccountDto dto) {
        AccountEntity entity = new AccountEntity();
        mapToEntity(dto, entity);

        entity.setRegDate(LocalDateTime.now());
        entity.setCreatedOn(LocalDateTime.now());
        entity.setUpdatedOn(LocalDateTime.now());

        AccountEntity saved = accountRepository.save(entity);
        return mapToDto(saved);
    }

    /**
     * Обновить свой профиль
     */
    @CacheEvict(value = "account", key = "#id")
    public AccountDto updateCurrentAccount(UUID id, AccountDto dto) {
        AccountEntity existing = accountRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Account not found"));

        // Если меняется пароль
        if (dto.getPassword() != null && !dto.getPassword().equals(existing.getPassword())) {
            eventPublisher.sendPasswordChangedEvent(new ChangedPasswordEvent(
                    dto.getPassword(),
                    existing.getEmail(),
                    id
            ));
        }

        // Если меняется email
        if (dto.getEmail() != null && !dto.getEmail().equals(existing.getEmail())) {
            eventPublisher.sendEmailChangedEvent(new ChangedEmailEvent(
                    existing.getPassword(),
                    dto.getEmail(),
                    id
            ));
        }

        mapToEntity(dto, existing);
        existing.setUpdatedOn(LocalDateTime.now());

        AccountEntity updated = accountRepository.save(existing);
        return mapToDto(updated);
    }

    /**
     * Удалить аккаунт
     */
    @CacheEvict(value = "account", key = "#id")
    public void deleteAccount(UUID id) {
        if (!accountRepository.existsById(id)) {
            throw new RuntimeException("Account not found");
        }
        accountRepository.deleteById(id);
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
    @CacheEvict(value = "account", key = "#id")
    public void blockAccount(UUID id) {
        AccountEntity entity = accountRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Account not found"));
        entity.setIsBlocked(true);
        accountRepository.save(entity);
    }

    /**
     * Разблокировать аккаунт
     */
    @CacheEvict(value = "account", key = "#id")
    public void unblockAccount(UUID id) {
        AccountEntity entity = accountRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Account not found"));
        entity.setIsBlocked(false);
        accountRepository.save(entity);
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

    @Cacheable(value = "account_status", key = "#id")
    public AccountStatusResponse getAccountStatus(UUID id) {
        Optional<AccountEntity> entityOpt = accountRepository.findById(id);

        if (entityOpt.isEmpty()) {
            return AccountStatusResponse.builder()
                    .active(false)
                    .blocked(false)
                    .deleted(true)
                    .build();
        }

        AccountEntity entity = entityOpt.get();
        AccountStatus status = entity.getStatus();

        return AccountStatusResponse.builder()
                .active(status == AccountStatus.ACTIVE)
                .blocked(status == AccountStatus.BLOCKED)
                .deleted(status == AccountStatus.DELETED)
                .build();
    }


    // === Приватные методы маппинга ===

    /**
     * Преобразует Entity в DTO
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
        dto.setPassword(entity.getPassword());
        return dto;
    }

    /**
     * Преобразует DTO в Entity (для создания/обновления)
     */
    private void mapToEntity(AccountDto dto, AccountEntity entity) {
        entity.setEmail(dto.getEmail());
        entity.setPhone(dto.getPhone());
        entity.setPhoto(dto.getPhoto());
        entity.setAbout(dto.getAbout());
        entity.setCity(dto.getCity());
        entity.setCountry(dto.getCountry());
        entity.setFirstName(dto.getFirstName());
        entity.setLastName(dto.getLastName());
        entity.setBirthDate(dto.getBirthDate());
        entity.setLastOnlineTime(dto.getLastOnlineTime());
        entity.setIsOnline(dto.getIsOnline());
        entity.setIsBlocked(dto.getIsBlocked());
        entity.setIsDeleted(dto.getIsDeleted());
        entity.setPhotoName(dto.getPhotoName());
        entity.setUpdatedOn(LocalDateTime.now());
        entity.setEmojiStatus(dto.getEmojiStatus());
        entity.setPassword(dto.getPassword());
    }
}