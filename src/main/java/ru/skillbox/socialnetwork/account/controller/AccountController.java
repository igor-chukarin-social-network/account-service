package ru.skillbox.socialnetwork.account.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import ru.skillbox.socialnetwork.account.dto.AccountDto;
import ru.skillbox.socialnetwork.account.entity.AccountStatus; // ← ИМПОРТИРУЕМ Entity enum!
import ru.skillbox.socialnetwork.account.dto.PageAccountDto;
import ru.skillbox.socialnetwork.account.dto.search.AccountByFilterDto;
import ru.skillbox.socialnetwork.account.service.AccountService;

import java.util.List;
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
    @Operation(summary = "Получить текущий аккаунт", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<AccountDto> getCurrentAccount(@RequestHeader("Authorization") String authHeader) {
        log.info("Получение текущего аккаунта");

        // Получаем userId из токена через AuthClient
        Long userId = extractUserIdFromAuthHeader(authHeader);

        // ВРЕМЕННО: используем первый аккаунт из БД
        // В реальном приложении нужно связать Long userId с UUID accountId
        UUID accountId = getFirstAccountId();
        AccountDto dto = accountService.getAccountById(accountId);
        return ResponseEntity.ok(dto);
    }

    // PUT /api/v1/account/me → обновить свой профиль
    @PutMapping("/me")
    @Operation(summary = "Обновить свой профиль", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<AccountDto> updateCurrentAccount(
            @RequestHeader("Authorization") String authHeader,
            @RequestBody AccountDto dto) {
        log.info("Обновление текущего аккаунта");

        // Получаем userId из токена
        Long userId = extractUserIdFromAuthHeader(authHeader);

        // ВРЕМЕННО: используем первый аккаунт из БД
        UUID accountId = getFirstAccountId();
        AccountDto updated = accountService.updateCurrentAccount(accountId, dto);
        return ResponseEntity.ok(updated);
    }

    // DELETE /api/v1/account/me → удалить свой аккаунт
    @DeleteMapping("/me")
    @Operation(summary = "Удалить свой аккаунт", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<String> deleteCurrentAccount(@RequestHeader("Authorization") String authHeader) {
        log.info("Удаление текущего аккаунта");

        // Получаем userId из токена
        Long userId = extractUserIdFromAuthHeader(authHeader);

        // ВРЕМЕННО: используем первый аккаунт из БД
        UUID accountId = getFirstAccountId();
        accountService.deleteAccount(accountId);
        return ResponseEntity.ok("Account deleted");
    }

    // GET /api/v1/account/{id} → получить аккаунт по ID
    @GetMapping("/{id}")
    @Operation(summary = "Получить аккаунт по ID")
    public ResponseEntity<AccountDto> getAccountById(@PathVariable UUID id) {
        log.info("Получение аккаунта по ID: {}", id);
        AccountDto dto = accountService.getAccountById(id);
        return ResponseEntity.ok(dto);
    }

    // GET /api/v1/account → получить всех пользователей
    @GetMapping
    @Operation(summary = "Получить всех пользователей")
    public ResponseEntity<PageAccountDto> getAll(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        log.info("Получение всех пользователей: page={}, size={}", page, size);
        Page<AccountDto> result = accountService.getAll(page, size);
        return ResponseEntity.ok(convertToPageAccountDto(result));
    }

    // POST /api/v1/account → создать аккаунт
    @PostMapping
    @Operation(summary = "Создать новый аккаунт")
    public ResponseEntity<AccountDto> createAccount(@RequestBody AccountDto dto) {
        log.info("Создание нового аккаунта: {}", dto.getEmail());
        AccountDto created = accountService.createAccount(dto);
        return ResponseEntity.status(200).body(created);
    }

    // PUT /api/v1/account/block/{id} → заблокировать аккаунт
    @PutMapping("/block/{id}")
    @Operation(summary = "Блокировать аккаунт")
    public ResponseEntity<String> blockAccount(@PathVariable UUID id) {
        log.info("Блокировка аккаунта: {}", id);
        accountService.blockAccount(id);
        return ResponseEntity.ok("Account blocked");
    }

    // DELETE /api/v1/account/block/{id} → разблокировать аккаунт
    @DeleteMapping("/block/{id}")
    @Operation(summary = "Разблокировать аккаунт")
    public ResponseEntity<String> unblockAccount(@PathVariable UUID id) {
        log.info("Разблокировка аккаунта: {}", id);
        accountService.unblockAccount(id);
        return ResponseEntity.ok("Account unblocked");
    }

    // POST /api/v1/account/searchByFilter → поиск по фильтру
    @PostMapping("/searchByFilter")
    @Operation(summary = "Поиск аккаунтов по фильтрам")
    public ResponseEntity<PageAccountDto> searchByFilter(@RequestBody AccountByFilterDto filterDto) {
        log.info("Поиск аккаунтов по фильтру");
        Page<AccountDto> result = accountService.searchByFilter(filterDto);
        return ResponseEntity.ok(convertToPageAccountDto(result));
    }

    // POST /api/v1/account/find → найти по списку ID
    @PostMapping("/find")
    @Operation(summary = "Найти аккаунты по списку ID")
    public ResponseEntity<List<AccountDto>> find(@RequestBody List<UUID> ids) {
        log.info("Поиск аккаунтов по списку ID: {}", ids);
        List<AccountDto> result = accountService.find(ids);
        return ResponseEntity.ok(result);
    }

    // GET /api/v1/account/search → поиск по строке
    @GetMapping("/search")
    @Operation(summary = "Поиск аккаунтов по строке")
    public ResponseEntity<List<AccountDto>> search(@RequestParam String query) {
        log.info("Поиск аккаунтов по строке: {}", query);
        List<AccountDto> result = accountService.search(query);
        return ResponseEntity.ok(result);
    }

    // GET /api/v1/account/accountIds → получить список всех ID
    @GetMapping("/accountIds")
    @Operation(summary = "Получить список всех ID аккаунтов")
    public ResponseEntity<List<String>> getAccountIds() {
        log.info("Получение списка всех ID аккаунтов");
        List<String> result = accountService.getAccountIds();
        return ResponseEntity.ok(result);
    }

    // GET /api/v1/account/status → получить статус аккаунта
    @GetMapping("/status")
    @Operation(summary = "Получить статус аккаунта", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<AccountStatus> getAccountStatus(@RequestHeader("Authorization") String authHeader) {
        log.info("Получение статуса аккаунта");
        AccountStatus status = accountService.getAccountStatus(UUID.fromString(authHeader));
        return ResponseEntity.ok(status);
    }

    // === Приватные вспомогательные методы ===

    /**
     * Извлекает userId из Authorization header через AuthClient
     */
    private Long extractUserIdFromAuthHeader(String authHeader) {
        try {
            // ВРЕМЕННО: возвращаем заглушку
            // В реальном приложении нужно вызвать authClient.getUserId(authHeader)
            log.debug("Извлечение userId из токена");
            return 1L; // Заглушка
        } catch (Exception e) {
            log.error("Ошибка при извлечении userId из токена: {}", e.getMessage());
            throw new SecurityException("Failed to extract user ID from token");
        }
    }

    /**
     * Получает первый аккаунт из БД (временное решение)
     */
    private UUID getFirstAccountId() {
        try {
            // ВРЕМЕННО: возвращаем первый найденный аккаунт
            return accountService.getAccountIds().stream()
                    .findFirst()
                    .map(UUID::fromString)
                    .orElseThrow(() -> new RuntimeException("No accounts found in database"));
        } catch (Exception e) {
            log.error("Ошибка при получении первого аккаунта: {}", e.getMessage());
            throw new RuntimeException("Failed to get account ID");
        }
    }

    /**
     * Конвертация Page<AccountDto> → PageAccountDto
     */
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