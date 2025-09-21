package ru.skillbox.socialnetwork.account.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import ru.skillbox.socialnetwork.account.dto.AccountDto;
import ru.skillbox.socialnetwork.account.dto.AccountFilterDto;
import ru.skillbox.socialnetwork.account.dto.PageAccountDto;
import ru.skillbox.socialnetwork.account.service.AccountService;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/account")
@Tag(name = "ACCOUNT_SERVICE", description = "Операции с аккаунтами пользователей")
public class AccountController {

    private final AccountService accountService;

    public AccountController(AccountService accountService) {
        this.accountService = accountService;
    }

    // GET /api/v1/account/me
    @GetMapping("/me")
    @Operation(summary = "Получить текущий аккаунт")
    public ResponseEntity<AccountDto> getCurrentAccount() {
        UUID currentUserId = UUID.fromString("123e4567-e89b-12d3-a456-426614174000");
        AccountDto dto = accountService.getAccountById(currentUserId);
        return ResponseEntity.ok(dto);
    }

    // GET /api/v1/account
    @GetMapping
    @Operation(summary = "Получить всех пользователей")
    public ResponseEntity<PageAccountDto> getAll(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        Page<AccountDto> result = accountService.getAll(page, size);
        return ResponseEntity.ok(convertToPageAccountDto(result));
    }

    // GET /api/v1/account/{id}
    @GetMapping("/{id}")
    @Operation(summary = "Получить аккаунт по ID")
    public ResponseEntity<AccountDto> getAccountById(@PathVariable UUID id) {
        AccountDto dto = accountService.getAccountById(id);
        return ResponseEntity.ok(dto);
    }

    // POST /api/v1/account
    @PostMapping
    @Operation(summary = "Создать новый аккаунт")
    public ResponseEntity<AccountDto> createAccount(@RequestBody AccountDto dto) {
        AccountDto created = accountService.createAccount(dto);
        return ResponseEntity.status(200).body(created);
    }

    // PUT /api/v1/account/me
    @PutMapping("/me")
    @Operation(summary = "Обновить свой профиль")
    public ResponseEntity<AccountDto> updateCurrentAccount(@RequestBody AccountDto dto) {
        UUID currentUserId = UUID.fromString("123e4567-e89b-12d3-a456-426614174000");
        AccountDto updated = accountService.updateCurrentAccount(currentUserId, dto);
        return ResponseEntity.ok(updated);
    }

    // DELETE /api/v1/account/me
    @DeleteMapping("/me")
    @Operation(summary = "Удалить свой аккаунт")
    public ResponseEntity<String> deleteCurrentAccount() {
        UUID currentUserId = UUID.fromString("123e4567-e89b-12d3-a456-426614174000");
        accountService.deleteAccount(currentUserId);
        return ResponseEntity.ok("Account deleted");
    }

    // PUT /api/v1/account/block/{id}
    @PutMapping("/block/{id}")
    @Operation(summary = "Блокировать аккаунт")
    public ResponseEntity<String> blockAccount(@PathVariable UUID id) {
        accountService.blockAccount(id);
        return ResponseEntity.ok("Account blocked");
    }

    // DELETE /api/v1/account/block/{id}
    @DeleteMapping("/block/{id}")
    @Operation(summary = "Разблокировать аккаунт")
    public ResponseEntity<String> unblockAccount(@PathVariable UUID id) {
        accountService.unblockAccount(id);
        return ResponseEntity.ok("Account unblocked");
    }

    // POST /api/v1/account/searchByFilter
    @PostMapping("/searchByFilter")
    @Operation(summary = "Поиск по фильтру")
    public ResponseEntity<PageAccountDto> searchByFilter(
            @RequestBody AccountFilterDto filter,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        Page<AccountDto> result = accountService.searchByFilter(filter, page, size);
        return ResponseEntity.ok(convertToPageAccountDto(result));
    }

    // POST /api/v1/account/find
    @PostMapping("/find")
    @Operation(summary = "Найти по списку ID")
    public ResponseEntity<List<AccountDto>> find(@RequestBody List<UUID> ids) {
        List<AccountDto> result = accountService.find(ids);
        return ResponseEntity.ok(result);
    }

    // GET /api/v1/account/search
    @GetMapping("/search")
    @Operation(summary = "Поиск по строке")
    public ResponseEntity<List<AccountDto>> search(@RequestParam String query) {
        List<AccountDto> result = accountService.search(query);
        return ResponseEntity.ok(result);
    }

    // GET /api/v1/account/accountIds
    @GetMapping("/accountIds")
    @Operation(summary = "Получить список всех ID")
    public ResponseEntity<List<String>> getAccountIds() {
        List<String> result = accountService.getAccountIds();
        return ResponseEntity.ok(result);
    }

    // Приватный метод для конвертации Page<AccountDto>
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