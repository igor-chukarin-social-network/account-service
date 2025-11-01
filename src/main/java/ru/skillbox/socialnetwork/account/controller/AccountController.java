package ru.skillbox.socialnetwork.account.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.*;
import ru.skillbox.socialnetwork.account.dto.*;
import ru.skillbox.socialnetwork.account.entity.AccountStatus;
import ru.skillbox.socialnetwork.account.service.AccountService;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.nio.charset.StandardCharsets;
import java.util.*;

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
        UUID userId = getCurrentUserIdFromSecurityContext();
        AccountDto result = accountService.getAccountById(userId);
        log.info("✅ [CONTROLLER] Текущий аккаунт получен: {}", result.getEmail());
        return result;
    }

    // PUT /api/v1/account/me → обновить свой профиль
    @PutMapping("/me")
    @ResponseStatus(HttpStatus.OK)
    @Operation(summary = "Обновить свой профиль", security = @SecurityRequirement(name = "bearerAuth"))
    public AccountDto updateCurrentAccount(@RequestBody AccountDto dto) {
        log.info("✏️ [CONTROLLER] PUT /me - Обновление текущего аккаунта: {}", dto.getEmail());
        UUID userId = getCurrentUserIdFromSecurityContext();
        AccountDto result = accountService.updateCurrentAccount(userId, dto);
        log.info("✅ [CONTROLLER] Аккаунт обновлен: {}", result.getEmail());
        return result;
    }

    // DELETE /api/v1/account/me → удалить свой аккаунт
    @DeleteMapping("/me")
    @ResponseStatus(HttpStatus.OK)
    @Operation(summary = "Удалить свой аккаунт", security = @SecurityRequirement(name = "bearerAuth"))
    public String deleteCurrentAccount() {
        log.info("🗑️ [CONTROLLER] DELETE /me - Удаление текущего аккаунта");
        UUID userId = getCurrentUserIdFromSecurityContext();
        accountService.deleteAccount(userId);
        log.info("✅ [CONTROLLER] Аккаунт удален: {}", userId);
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
    public PageAccountDto getAllAccounts(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        log.info("📋 [CONTROLLER] GET / - Получение всех пользователей: page={}, size={}", page, size);
        Page<AccountDto> result = accountService.getAll(page, size);
        PageAccountDto pageDto = convertToPageAccountDto(result);
        log.info("✅ [CONTROLLER] Найдено {} пользователей", pageDto.getTotalElements());
        return pageDto;
    }

    // POST /api/v1/account → создать аккаунт
    @PostMapping
    @ResponseStatus(HttpStatus.OK)
    @Operation(summary = "Создать новый аккаунт")
    public AccountDto createAccount(@RequestBody AccountDto dto) {
        log.info("🆕 [CONTROLLER] POST / - Создание нового аккаунта: {}", dto.getEmail());
        AccountDto result = accountService.createAccount(dto);
        log.info("✅ [CONTROLLER] Аккаунт создан: id={}", result.getId());
        return result;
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
    public PageAccountDto searchAccountsByFilter(@RequestBody AccountByFilterDto filterDto) {
        log.info("🔍 [CONTROLLER] POST /searchByFilter - Поиск по фильтру");
        Page<AccountDto> result = accountService.searchByFilter(filterDto);
        PageAccountDto pageDto = convertToPageAccountDto(result);
        log.info("✅ [CONTROLLER] Найдено {} аккаунтов по фильтру", pageDto.getTotalElements());
        return pageDto;
    }

    //
    @PostMapping("/find")
    @ResponseStatus(HttpStatus.OK)
    @Operation(summary = "Найти аккаунты по списку ID")
    public List<AccountDto> findAccountsByIds(@RequestBody List<UUID> ids) {
        log.info("🔍 [CONTROLLER] POST /find - Поиск по {} ID", ids.size());
        List<AccountDto> result = accountService.find(ids);
        log.info("✅ [CONTROLLER] Найдено {} аккаунтов", result.size());
        return result;
    }

    // POST /api/v1/account/find → найти по списку ID
    @GetMapping("/accountIds")
    @ResponseStatus(HttpStatus.OK)
    @Operation(summary = "Получить аккаунты по списку ID с пагинацией")
    public PageAccountDto getAccountsByIds(
            @RequestParam("ids") List<UUID> ids,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "10") int size,
            @RequestParam(name = "sort", required = false) List<String> sort) {

        log.info("📋 GET /accountIds - Поиск по {} ID, page={}, size={}", ids.size(), page, size);

        Pageable pageable = PageRequest.of(page, size, buildSort(sort));
        Page<AccountDto> accountPage = accountService.getAccountsByIds(ids, pageable);

        PageAccountDto result = convertToPageAccountDto(accountPage);
        log.info("✅ Найдено {} аккаунтов", result.getContent().size());
        return result;
    }

    private Sort buildSort(List<String> sortParams) {
        if (sortParams == null || sortParams.isEmpty()) {
            return Sort.by(Sort.Direction.ASC, "id");
        }

        List<Sort.Order> orders = new ArrayList<>();
        for (String param : sortParams) {
            String property;
            Sort.Direction direction = Sort.Direction.ASC;

            if (param.contains(",")) {
                String[] parts = param.split(",", 2);
                property = parts[0].trim();
                try {
                    direction = Sort.Direction.fromString(parts[1].trim());
                } catch (IllegalArgumentException e) {
                    direction = Sort.Direction.ASC;
                }
            } else {
                property = param.trim();
            }

            orders.add(Sort.Order.by(property).with(direction));
        }
        return Sort.by(orders);
    }

    // GET /api/v1/account/search → поиск по строке
//    @GetMapping("/search")
//    @ResponseStatus(HttpStatus.OK)
//    @Operation(summary = "Поиск аккаунтов с пагинацией")
//    public PageAccountDto searchAccounts(
//            @RequestParam(required = false) List<UUID> ids,
//            @RequestParam(required = false) String author,
//            @RequestParam(required = false) String firstName,
//            @RequestParam(required = false) String lastName,
//            @RequestParam(required = false) String city,
//            @RequestParam(required = false) String country,
//            @RequestParam(required = false) Boolean isBlocked,
//            @RequestParam(required = false) Boolean isDeleted,
//            @RequestParam(required = false) Integer ageTo,
//            @RequestParam(required = false) Integer ageFrom,
//            @RequestParam(defaultValue = "0") int page,
//            @RequestParam(defaultValue = "10") int size,
//            @RequestParam(required = false) List<String> sort) {
//
//        log.info("🔍 [CONTROLLER] GET /search - Расширенный поиск");
//
//
//        log.info("📋 Параметры поиска: ids={}, author={}, firstName={}, lastName={}, city={}, country={}, " +
//                        "isBlocked={}, isDeleted={}, ageTo={}, ageFrom={}, page={}, size={}",
//                ids, author, firstName, lastName, city, country,
//                isBlocked, isDeleted, ageTo, ageFrom, page, size);
//
//        Pageable pageable = PageRequest.of(page, size, buildSort(sort));
//        Page<AccountDto> result = accountService.searchWithPagination(
//                ids, author, firstName, lastName, city, country,
//                isBlocked, isDeleted, ageTo, ageFrom, pageable);
//
//        PageAccountDto pageDto = convertToPageAccountDto(result);
//        log.info("✅ [CONTROLLER] Найдено {} аккаунтов", pageDto.getTotalElements());
//        return pageDto;
//    }

    @GetMapping("/search")
    public PageAccountDto searchAccounts(
            @RequestParam(required = false) List<UUID> ids,
            @RequestParam(required = false) String author,
            @RequestParam(required = false) String firstName,
            @RequestParam(required = false) String lastName,
            @RequestParam(required = false) String city,
            @RequestParam(required = false) String country,
            @RequestParam(required = false) Boolean isBlocked,
            @RequestParam(required = false) Boolean isDeleted,
            @RequestParam(required = false) Integer ageTo,
            @RequestParam(required = false) Integer ageFrom,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) List<String> sort
    ) {
        log.info("📬 [CONTROLLER] GET /search - Начало обработки запроса");
        log.info("📋 Сырые параметры: ids={}, author={}, firstName={}, lastName={}, city={}, country={}, " +
                        "isBlocked={}, isDeleted={}, ageTo={}, ageFrom={}, page={}, size={}, sort={}",
                ids, author, firstName, lastName, city, country,
                isBlocked, isDeleted, ageTo, ageFrom, page, size, sort);

        // Если пришёл кривой параметр '0=size%3D3', попробуем его распарсить
        if (author == null && firstName == null && lastName == null && city == null) {
            String rawParam = java.net.URLDecoder.decode(author != null ? author : "", StandardCharsets.UTF_8);
            if (rawParam.contains("=")) {
                Map<String, String> parsed = new HashMap<>();
                for (String pair : rawParam.split("&")) {
                    String[] parts = pair.split("=", 2);
                    if (parts.length == 2) {
                        parsed.put(parts[0], parts[1]);
                    }
                }
                // Перезаписываем параметры, если нашли
                if (parsed.containsKey("author")) author = parsed.get("author");
                if (parsed.containsKey("firstName")) firstName = parsed.get("firstName");
                if (parsed.containsKey("lastName")) lastName = parsed.get("lastName");
                if (parsed.containsKey("city")) city = parsed.get("city");
                if (parsed.containsKey("country")) country = parsed.get("country");
                if (parsed.containsKey("isBlocked")) isBlocked = Boolean.parseBoolean(parsed.get("isBlocked"));
                if (parsed.containsKey("isDeleted")) isDeleted = Boolean.parseBoolean(parsed.get("isDeleted"));
                if (parsed.containsKey("ageTo")) ageTo = Integer.parseInt(parsed.get("ageTo"));
                if (parsed.containsKey("ageFrom")) ageFrom = Integer.parseInt(parsed.get("ageFrom"));
                if (parsed.containsKey("page")) page = Integer.parseInt(parsed.get("page"));
                if (parsed.containsKey("size")) size = Integer.parseInt(parsed.get("size"));
            }
        }

        Pageable pageable = PageRequest.of(page, size, buildSort(sort));
        Page<AccountDto> result = accountService.searchWithPagination(
                ids, author, firstName, lastName, city, country,
                isBlocked, isDeleted, ageTo, ageFrom, pageable
        );

        PageAccountDto pageDto = convertToPageAccountDto(result);
        log.info("✅ [CONTROLLER] Поиск завершён. Найдено: {} записей", pageDto.getTotalElements());
        return pageDto;
    }

    // GET /api/v1/account/status → получить статус аккаунта
    @GetMapping("/status")
    @ResponseStatus(HttpStatus.OK)
    @Operation(summary = "Получить статус аккаунта", security = @SecurityRequirement(name = "bearerAuth"))
    public AccountStatus getAccountStatus() {
        log.info("📊 [CONTROLLER] GET /status - Получение статуса аккаунта");
        UUID userId = getCurrentUserIdFromSecurityContext();
        AccountStatus status = accountService.getAccountStatus(userId);
        log.info("✅ [CONTROLLER] Статус аккаунта: {}", status);
        return status;
    }

    // === Приватные вспомогательные методы ===
    /**
     * Получает текущий userId из SecurityContext
     */
    private UUID getCurrentUserIdFromSecurityContext() {
        // Получаем аутентификацию из контекста безопасности
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        // Проверяем, что пользователь аутентифицирован
        if (authentication == null) {
            log.error("❌ [CONTROLLER] SecurityContext не содержит аутентификации");
            throw new AccessDeniedException("User not authenticated - no authentication found");
        }

        if (!authentication.isAuthenticated()) {
            log.error("❌ [CONTROLLER] Пользователь не аутентифицирован");
            throw new AccessDeniedException("User not authenticated");
        }

        // Логируем информацию для отладки
        log.info("🔐 [CONTROLLER] Principal type: {}", authentication.getPrincipal().getClass().getSimpleName());
        log.info("🔐 [CONTROLLER] Authentication name: {}", authentication.getName());
        log.info("🔐 [CONTROLLER] Authorities: {}", authentication.getAuthorities());

        try {
            // Извлекаем userId из authentication
            String userIdStr = authentication.getName();

            // Проверяем, что userId не пустой
            if (userIdStr == null || userIdStr.trim().isEmpty()) {
                log.error("❌ [CONTROLLER] UserId is null or empty in authentication");
                throw new AccessDeniedException("User ID not found in security context");
            }

            // Конвертируем в UUID
            UUID userId = UUID.fromString(userIdStr);
            log.info("✅ [CONTROLLER] Успешно извлечен UserId: {}", userId);

            return userId;

        } catch (IllegalArgumentException e) {
            log.error("❌ [CONTROLLER] Неверный формат UserId в SecurityContext: {}", e.getMessage());
            throw new AccessDeniedException("Invalid user ID format in security context");
        } catch (Exception e) {
            log.error("❌ [CONTROLLER] Неожиданная ошибка при извлечении UserId: {}", e.getMessage());
            throw new AccessDeniedException("Cannot extract user ID from security context: " + e.getMessage());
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

        // TODO: Добавить реализацию для sort и pageable объектов
        dto.setSort(new SortObject());
        dto.setPageable(new PageableObject());

        return dto;
    }
}