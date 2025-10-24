package ru.skillbox.socialnetwork.account.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import ru.skillbox.socialnetwork.account.dto.AccountDto;
import ru.skillbox.socialnetwork.account.dto.AccountStatusRecord;
import ru.skillbox.socialnetwork.account.dto.PageAccountDto;
import ru.skillbox.socialnetwork.account.dto.search.AccountByFilterDto;
import ru.skillbox.socialnetwork.account.entity.AccountEntity;
import ru.skillbox.socialnetwork.account.service.AccountService;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/api/v1/account")
@Tag(name = "ACCOUNT_SERVICE", description = "Операции с аккаунтами пользователей")
public class AccountController {

    private final AccountService accountService;

    public AccountController(AccountService accountService) {
        this.accountService = accountService;
    }
    

    // GET /api/v1/account/me → получить свой профиль
    @GetMapping("/me")
    @Operation(summary = "Получить текущий аккаунт",security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<AccountDto> getCurrentAccount() {
        // TODO: Получить ID из SecurityContext (JWT)
        UUID currentUserId = UUID.fromString("123e4567-e89b-12d3-a456-426614174000");
        AccountDto dto = accountService.getAccountById(currentUserId);
        return ResponseEntity.ok(dto);
    }

    // PUT /api/v1/account/me → обновить свой профиль
    @PutMapping("/me")
    @Operation(summary = "Обновить свой профиль")
    public ResponseEntity<AccountDto> updateCurrentAccount(@RequestBody AccountDto dto) {
        // TODO: Получить ID из SecurityContext (JWT)
        UUID currentUserId = UUID.fromString("123e4567-e89b-12d3-a456-426614174000");
        AccountDto updated = accountService.updateCurrentAccount(currentUserId, dto);
        return ResponseEntity.ok(updated);
    }

    // DELETE /api/v1/account/me → удалить свой аккаунт
    @DeleteMapping("/me")
    @Operation(summary = "Удалить свой аккаунт")
    public ResponseEntity<String> deleteCurrentAccount() {
        // TODO: Получить ID из SecurityContext (JWT)
        UUID currentUserId = UUID.fromString("123e4567-e89b-12d3-a456-426614174000");
        accountService.deleteAccount(currentUserId);
        return ResponseEntity.ok("Account deleted");
    }

    // GET /api/v1/account/{id} → получить аккаунт по ID
    @GetMapping("/{id}")
    @Operation(summary = "Получить аккаунт по ID")
    public ResponseEntity<AccountDto> getAccountById(@PathVariable UUID id) {
        AccountDto dto = accountService.getAccountById(id);
        return ResponseEntity.ok(dto);
    }

    // GET /api/v1/account → получить всех пользователей
    @GetMapping
    @Operation(summary = "Получить всех пользователей")
    public ResponseEntity<PageAccountDto> getAll(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        Page<AccountDto> result = accountService.getAll(page, size);
        return ResponseEntity.ok(convertToPageAccountDto(result));
    }

    // POST /api/v1/account → создать аккаунт
    @PostMapping
    @Operation(summary = "Создать новый аккаунт")
    public ResponseEntity<AccountDto> createAccount(@RequestBody AccountDto dto) {
        AccountDto created = accountService.createAccount(dto);
        return ResponseEntity.status(200).body(created);
    }

    // PUT /api/v1/account/block/{id} → заблокировать аккаунт
    @PutMapping("/block/{id}")
    @Operation(summary = "Блокировать аккаунт")
    public ResponseEntity<String> blockAccount(@PathVariable UUID id) {
        accountService.blockAccount(id);
        return ResponseEntity.ok("Account blocked");
    }

    // DELETE /api/v1/account/block/{id} → разблокировать аккаунт
    @DeleteMapping("/block/{id}")
    @Operation(summary = "Разблокировать аккаунт")
    public ResponseEntity<String> unblockAccount(@PathVariable UUID id) {
        accountService.unblockAccount(id);
        return ResponseEntity.ok("Account unblocked");
    }

    // POST /api/v1/account/searchByFilter → поиск по фильтру
    @PostMapping("/searchByFilter")
    @Operation(summary = "Поиск аккаунтов по фильтрам")
    public ResponseEntity<PageAccountDto> searchByFilter(@RequestBody AccountByFilterDto filterDto) {
        Page<AccountDto> result = accountService.searchByFilter(filterDto);
        return ResponseEntity.ok(convertToPageAccountDto(result));
    }

    // POST /api/v1/account/find → найти по списку ID
    @PostMapping("/find")
    @Operation(summary = "Найти аккаунты по списку ID")
    public ResponseEntity<List<AccountDto>> find(@RequestBody List<UUID> ids) {
        List<AccountDto> result = accountService.find(ids);
        return ResponseEntity.ok(result);
    }

    // GET /api/v1/account/search → поиск по строке
    @GetMapping("/search")
    @Operation(summary = "Поиск аккаунтов по строке")
    public ResponseEntity<List<AccountDto>> search(@RequestParam String query) {
        List<AccountDto> result = accountService.search(query);
        return ResponseEntity.ok(result);
    }

    // GET /api/v1/account/accountIds → получить список всех ID
    @GetMapping("/accountIds")
    @Operation(summary = "Получить список всех ID аккаунтов")
    public ResponseEntity<List<String>> getAccountIds() {
        List<String> result = accountService.getAccountIds();
        return ResponseEntity.ok(result);
    }

    @GetMapping("/status/{id}")
    @Operation(summary = "Получить статус аккаунта")
    public ResponseEntity<AccountStatusRecord> getAccountStatus(@PathVariable UUID id) {
        AccountStatusRecord response = accountService.getAccountStatus(id);
        return ResponseEntity.ok(response);
    }

    // === Приватный метод для конвертации Page<AccountDto> → PageAccountDto ===
    private PageAccountDto convertToPageAccountDto(Page<AccountDto> page) {
        PageAccountDto dto = new PageAccountDto();
        dto.setContent(page.getContent());
        dto.setTotalElements(page.getTotalElements());
        dto.setTotalPages(page.getTotalPages());
        dto.setSize(page.getSize());
        dto.setNumber(page.getNumber());
        dto.setFirst(page.isFirst());
        dto.setLast(page.isLast());
        dto.setNumberOfElements(page.getNumberOfElements());
        dto.setEmpty(page.isEmpty());
        return dto;
    }
}