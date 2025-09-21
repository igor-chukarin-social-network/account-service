package ru.skillbox.socialnetwork.account.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import ru.skillbox.socialnetwork.account.dto.AccountDto;
import ru.skillbox.socialnetwork.account.dto.AccountFilterDto;
import ru.skillbox.socialnetwork.account.entity.AccountEntity;
import ru.skillbox.socialnetwork.account.repository.AccountRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class AccountService {

    private final AccountRepository accountRepository;

    public AccountService(AccountRepository accountRepository) {
        this.accountRepository = accountRepository;
    }

    /**
     * Получить аккаунт по ID
     */
    public AccountDto getAccountById(UUID id) {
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

        entity.setId(UUID.randomUUID());
        entity.setRegDate(LocalDateTime.now());
        entity.setCreatedOn(LocalDateTime.now());
        entity.setUpdatedOn(LocalDateTime.now());

        AccountEntity saved = accountRepository.save(entity);
        return mapToDto(saved);
    }

    /**
     * Обновить свой профиль
     */
    public AccountDto updateCurrentAccount(UUID id, AccountDto dto) {
        AccountEntity existing = accountRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Account not found"));

        mapToEntity(dto, existing);
        existing.setUpdatedOn(LocalDateTime.now());

        AccountEntity updated = accountRepository.save(existing);
        return mapToDto(updated);
    }

    /**
     * Удалить аккаунт
     */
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

    // === НОВЫЕ МЕТОДЫ ===

    /**
     * Блокировать аккаунт
     */
    public void blockAccount(UUID id) {
        AccountEntity entity = accountRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Account not found"));
        entity.setIsBlocked(true);
        accountRepository.save(entity);
    }

    /**
     * Разблокировать аккаунт
     */
    public void unblockAccount(UUID id) {
        AccountEntity entity = accountRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Account not found"));
        entity.setIsBlocked(false);
        accountRepository.save(entity);
    }

    /**
     * Поиск по фильтру
     */
    public Page<AccountDto> searchByFilter(AccountFilterDto filter, int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        Page<AccountEntity> result = accountRepository.searchByFilter(
                filter.getEmail(),
                filter.getFirstName(),
                filter.getLastName(),
                filter.getCity(),
                filter.getIsBlocked(),
                pageable
        );
        return result.map(this::mapToDto);
    }

    /**
     * Поиск по списку ID
     */
    public List<AccountDto> find(List<UUID> ids) {
        List<AccountEntity> entities = accountRepository.findAllById(ids);
        return entities.stream()
                .map(this::mapToDto)
                .collect(Collectors.toList());
    }

    /**
     * Поиск по строке (по email, имени, фамилии, городу)
     */
    public List<AccountDto> search(String query) {
        List<AccountEntity> entities = accountRepository.searchByQuery("%" + query.toLowerCase() + "%");
        return entities.stream()
                .map(this::mapToDto)
                .collect(Collectors.toList());
    }

    /**
     * Получить список ID всех аккаунтов
     */
    public List<String> getAccountIds() {
        return accountRepository.findAllIds()
                .stream()
                .map(UUID::toString)
                .collect(Collectors.toList());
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
    }
}