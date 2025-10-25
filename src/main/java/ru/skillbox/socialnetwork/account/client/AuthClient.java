package ru.skillbox.socialnetwork.account.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;

@FeignClient(name = "auth-client", url = "${auth.service.url:http://ms-authentication:8081}")
public interface AuthClient {

    /**
     * Проверяет валидность JWT токена через mc-authentication
     *
     * @param authorization Bearer токен из заголовка
     * @return 200 если валиден, 401 если нет
     */
    @GetMapping("/api/v1/auth/validate")
    ResponseEntity<Void> validateToken(@RequestHeader("Authorization") String authorization);

    /**
     * Получает userId из валидного токена
     *
     * @param authorization Bearer токен
     * @return Long userId
     */
    @GetMapping("/api/v1/auth/user-id")
    Long getUserId(@RequestHeader("Authorization") String authorization);
}