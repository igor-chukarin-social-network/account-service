package ru.skillbox.socialnetwork.account.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@FeignClient(name = "auth-client", url = "${auth.service.url:http://mc-authentication:8081}")
public interface AuthClient {

    /**
     * Проверяет валидность JWT токена через mc-authentication
     *
     * @param token Чистый JWT токен (без Bearer)
     * @return true если валиден
     */
    @GetMapping("/api/v1/auth/validate")
    ResponseEntity<Boolean> validateToken(@RequestParam("token") String token);

    /**
     * Получает userId из валидного токена
     *
     * @param token Чистый JWT токен
     * @return Long userId
     */
    @GetMapping("/api/v1/auth/user-id")
    ResponseEntity<Long> getUserId(@RequestParam("token") String token);
}