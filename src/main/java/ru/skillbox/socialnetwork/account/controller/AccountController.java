package ru.skillbox.socialnetwork.account.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import ru.skillbox.socialnetwork.account.dto.AccountDto;
import ru.skillbox.socialnetwork.account.entity.AccountStatus;
import ru.skillbox.socialnetwork.account.dto.PageAccountDto;
import ru.skillbox.socialnetwork.account.dto.AccountByFilterDto;
import ru.skillbox.socialnetwork.account.service.AccountService;

import java.util.List;
import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/api/v1/account")
@RequiredArgsConstructor
@Tag(name = "ACCOUNT_SERVICE", description = "Операции с аккаунтами пользователей")
public class AccountController {

    private final AccountService accountService;

    // GET /api/v1/account/me → получить свой профиль
    @GetMapping("/me")
    @ResponseStatus(HttpStatus.OK)
    @Operation(summary = "Получить текущий аккаунт", security = @SecurityRequirement(name = "bearerAuth"))
    public AccountDto getCurrentAccount() {
        log.info("🔍 [CONTROLLER] GET /me - Получение текущего аккаунта");

        // TODO: Получить реальный userId из SecurityContext после настройки JWT
        UUID userId = getCurrentUserIdFromSecurityContext();
        log.info("✅ [CONTROLLER] Получение аккаунта для userId: {}", userId);

        return accountService.getAccountById(userId);
    }

    // PUT /api/v1/account/me → обновить свой профиль
    @PutMapping("/me")
    @ResponseStatus(HttpStatus.OK)
    @Operation(summary = "Обновить свой профиль", security = @SecurityRequirement(name = "bearerAuth"))
    public AccountDto updateCurrentAccount(@RequestBody AccountDto dto) {
        log.info("✏️ [CONTROLLER] PUT /me - Обновление текущего аккаунта: {}", dto.getEmail());

        UUID userId = getCurrentUserIdFromSecurityContext();
        log.info("✅ [CONTROLLER] Обновление аккаунта для userId: {}", userId);

        return accountService.updateCurrentAccount(userId, dto);
    }

    // DELETE /api/v1/account/me → удалить свой аккаунт
    @DeleteMapping("/me")
    @ResponseStatus(HttpStatus.OK)
    @Operation(summary = "Удалить свой аккаунт", security = @SecurityRequirement(name = "bearerAuth"))
    public String deleteCurrentAccount() {
        log.info("🗑️ [CONTROLLER] DELETE /me - Удаление текущего аккаунта");

        UUID userId = getCurrentUserIdFromSecurityContext();
        log.info("✅ [CONTROLLER] Удаление аккаунта для userId: {}", userId);

        accountService.deleteAccount(userId);
        return "Account deleted successfully";
    }

    // GET /api/v1/account/{id} → получить аккаунт по ID
    @GetMapping("/{id}")
    @ResponseStatus(HttpStatus.OK)
    @Operation(summary = "Получить аккаунт по ID")
    public AccountDto getAccountById(@PathVariable UUID id) {
        log.info("🔍 [CONTROLLER] GET /{} - Получение аккаунта по ID", id);
        AccountDto result = accountService.getAccountById(id);
        log.info("✅ [CONTROLLER] Аккаунт найден: {} {}", result.getFirstName(), result.getLastName());
        return result;
    }

    // GET /api/v1/account → получить всех пользователей
    @GetMapping
    @ResponseStatus(HttpStatus.OK)
    @Operation(summary = "Получить всех пользователей")
    public PageAccountDto getAll(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        log.info("📋 [CONTROLLER] GET / - Получение всех пользователей: page={}, size={}", page, size);
        Page<AccountDto> result = accountService.getAll(page, size);
        PageAccountDto pageDto = convertToPageAccountDto(result);
        log.info("✅ [CONTROLLER] Найдено {} пользователей, всего страниц: {}",
                pageDto.getTotalElements(), pageDto.getTotalPages());
        return pageDto;
    }

    // POST /api/v1/account → создать аккаунт
    @PostMapping
    @ResponseStatus(HttpStatus.OK)
    @Operation(summary = "Создать новый аккаунт")
    public AccountDto createAccount(@RequestBody AccountDto dto) {
        log.info("🆕 [CONTROLLER] POST / - Создание нового аккаунта: {}", dto.getEmail());
        AccountDto created = accountService.createAccount(dto);
        log.info("✅ [CONTROLLER] Аккаунт создан: id={}, email={}", created.getId(), created.getEmail());
        return created;
    }

    // PUT /api/v1/account/block/{id} → заблокировать аккаунт
    @PutMapping("/block/{id}")
    @ResponseStatus(HttpStatus.OK)
    @Operation(summary = "Блокировать аккаунт")
    public String blockAccount(@PathVariable UUID id) {
        log.info("🚫 [CONTROLLER] PUT /block/{} - Блокировка аккаунта", id);
        accountService.blockAccount(id);
        log.info("✅ [CONTROLLER] Аккаунт заблокирован: {}", id);
        return "Account blocked successfully";
    }

    // DELETE /api/v1/account/block/{id} → разблокировать аккаунт
    @DeleteMapping("/block/{id}")
    @ResponseStatus(HttpStatus.OK)
    @Operation(summary = "Разблокировать аккаунт")
    public String unblockAccount(@PathVariable UUID id) {
        log.info("✅ [CONTROLLER] DELETE /block/{} - Разблокировка аккаунта", id);
        accountService.unblockAccount(id);
        log.info("✅ [CONTROLLER] Аккаунт разблокирован: {}", id);
        return "Account unblocked successfully";
    }

    // POST /api/v1/account/searchByFilter → поиск по фильтру
    @PostMapping("/searchByFilter")
    @ResponseStatus(HttpStatus.OK)
    @Operation(summary = "Поиск аккаунтов по фильтрам")
    public PageAccountDto searchByFilter(@RequestBody AccountByFilterDto filterDto) {
        log.info("🔍 [CONTROLLER] POST /searchByFilter - Поиск по фильтру");
        Page<AccountDto> result = accountService.searchByFilter(filterDto);
        PageAccountDto pageDto = convertToPageAccountDto(result);
        log.info("✅ [CONTROLLER] Найдено {} аккаунтов по фильтру", pageDto.getTotalElements());
        return pageDto;
    }

    // POST /api/v1/account/find → найти по списку ID
    @PostMapping("/find")
    @ResponseStatus(HttpStatus.OK)
    @Operation(summary = "Найти аккаунты по списку ID")
    public List<AccountDto> find(@RequestBody List<UUID> ids) {
        log.info("🔍 [CONTROLLER] POST /find - Поиск по списку ID: {} IDs", ids.size());
        List<AccountDto> result = accountService.find(ids);
        log.info("✅ [CONTROLLER] Найдено {} аккаунтов", result.size());
        return result;
    }

    // GET /api/v1/account/search → поиск по строке
    @GetMapping("/search")
    @ResponseStatus(HttpStatus.OK)
    @Operation(summary = "Поиск аккаунтов по строке")
    public List<AccountDto> search(@RequestParam String query) {
        log.info("🔍 [CONTROLLER] GET /search - Поиск по строке: '{}'", query);
        List<AccountDto> result = accountService.search(query);
        log.info("✅ [CONTROLLER] Найдено {} аккаунтов по запросу '{}'", result.size(), query);
        return result;
    }

    // GET /api/v1/account/accountIds → получить список всех ID
    @GetMapping("/accountIds")
    @ResponseStatus(HttpStatus.OK)
    @Operation(summary = "Получить список всех ID аккаунтов")
    public List<String> getAccountIds() {
        log.info("📋 [CONTROLLER] GET /accountIds - Получение списка всех ID");
        List<String> result = accountService.getAccountIds();
        log.info("✅ [CONTROLLER] Получено {} ID аккаунтов", result.size());
        return result;
    }

    // GET /api/v1/account/status → получить статус аккаунта
    @GetMapping("/status")
    @ResponseStatus(HttpStatus.OK)
    @Operation(summary = "Получить статус аккаунта", security = @SecurityRequirement(name = "bearerAuth"))
    public AccountStatus getAccountStatus() {
        log.info("📊 [CONTROLLER] GET /status - Получение статуса аккаунта");

        UUID userId = getCurrentUserIdFromSecurityContext();
        log.info("✅ [CONTROLLER] Получение статуса для userId: {}", userId);

        AccountStatus status = accountService.getAccountStatus(userId);
        log.info("✅ [CONTROLLER] Статус аккаунта: {}", status);
        return status;
    }

    // === Приватные вспомогательные методы ===

    /**
     * Получает текущий userId из SecurityContext (после JWT аутентификации)
     */
    private UUID getCurrentUserIdFromSecurityContext() {
        // TODO: Реализовать после настройки JwtAuthenticationFilter
        // Сейчас возвращаем временный ID для тестирования
        log.warn("⚠️ [CONTROLLER] Используется временный userId для тестирования");

        // Временное решение: возвращаем первый найденный ID
        List<String> accountIds = accountService.getAccountIds();
        if (!accountIds.isEmpty()) {
            return UUID.fromString(accountIds.get(0));
        }

        throw new RuntimeException("No accounts found for testing");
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