package ru.skillbox.socialnetwork.account.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;

/**
 * Feign клиент для взаимодействия с сервисом аутентификации
 *
 * @FeignClient - аннотация Spring Cloud OpenFeign, которая:
 *   - name = "auth-client" - логическое имя клиента
 *   - url = "${auth.service.url}" - динамический URL из конфигурации
 *
 * Этот клиент автоматически генерирует реализацию для вызовов REST API
 */
@FeignClient(
        name = "auth-client",
        url = "${auth.service.url:http://ms-authentication:8081}"
)
public interface AuthClient {

    /**
     * Валидация JWT токена через auth-service
     *
     * @param token - JWT токен в формате "Bearer {token}"
     * @return ResponseEntity<Void> - если токен валиден, возвращает 200 OK, иначе ошибку
     */
    @GetMapping("/api/v1/auth/validate")
    ResponseEntity<Void> validateToken(@RequestHeader("Authorization") String token);

    /**
     * Получение userId из валидного JWT токена
     *
     * @param token - JWT токен в формате "Bearer {token}"
     * @return Long - идентификатор пользователя из токена
     *
     * Этот метод вызывается ТОЛЬКО после успешной валидации токена
     */
    @GetMapping("/api/v1/auth/user-id")
    Long getUserId(@RequestHeader("Authorization") String token);
}