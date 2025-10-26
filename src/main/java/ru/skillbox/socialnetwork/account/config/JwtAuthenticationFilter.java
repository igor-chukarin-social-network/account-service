package ru.skillbox.socialnetwork.account.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ru.skillbox.socialnetwork.account.client.AuthClient;

import java.io.IOException;
import java.util.Collections;
import java.util.UUID;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(JwtAuthenticationFilter.class);

    @Autowired
    private AuthClient authClient;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {

        log.info("JwtAuthenticationFilter: Processing request to {}", request.getRequestURI());

        String token = extractToken(request);
        if (token != null) {
            try {
                // Шаг 1: Валидируем токен через mc-authentication
                ResponseEntity<Boolean> validationResponse = authClient.validateToken(token);

                if (validationResponse.getStatusCode().is2xxSuccessful() && Boolean.TRUE.equals(validationResponse.getBody())) {
                    // Шаг 2: Извлекаем userId из payload JWT (подпись НЕ проверяем)
                    UUID userId = extractUserIdFromTokenWithoutSignatureCheck(token);

                    log.info("✅ Token validated by mc-authentication. User ID: {}", userId);

                    var authentication = new UsernamePasswordAuthenticationToken(
                            userId.toString(), null, Collections.emptyList()
                    );
                    authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                    SecurityContextHolder.getContext().setAuthentication(authentication);
                }
            } catch (Exception e) {
                log.error("❌ Failed to validate token via mc-authentication: {}", e.getMessage(), e);
                response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                response.getWriter().write("Invalid or expired token");
                return;
            }
        }

        chain.doFilter(request, response);
    }

    /**
     * Извлекает userId из JWT без проверки подписи.
     * Подпись уже проверена mc-authentication.
     */
    private UUID extractUserIdFromTokenWithoutSignatureCheck(String token) {
        try {
            // Разделяем токен на части: header.payload.signature
            String[] parts = token.split("\\.");
            if (parts.length != 3) {
                throw new IllegalArgumentException("Invalid JWT token format");
            }

            // Декодируем payload (вторая часть)
            String payloadJson = new String(java.util.Base64.getUrlDecoder().decode(parts[1]));

            // Создаём ObjectMapper
            com.fasterxml.jackson.databind.ObjectMapper mapper = new ObjectMapper();

            // Парсим JSON в Map<String, Object>
            java.util.Map<String, Object> claims = mapper.readValue(payloadJson,
                    new com.fasterxml.jackson.core.type.TypeReference<java.util.HashMap<String, Object>>() {});

            // Извлекаем поле 'sub' (subject), которое содержит userId
            String subject = (String) claims.get("sub");

            if (subject == null || subject.isBlank()) {
                throw new RuntimeException("Subject (sub) is missing in the token");
            }

            return UUID.fromString(subject);

        } catch (Exception e) {
            log.error("Failed to extract user ID from token", e);
            throw new RuntimeException("Failed to extract user ID from token", e);
        }
    }

    /**
     * Извлекает чистый JWT токен из заголовка Authorization.
     */
    private String extractToken(HttpServletRequest request) {
        String bearer = request.getHeader("Authorization");
        if (bearer != null && bearer.startsWith("Bearer ")) {
            return bearer.substring(7); // Удаляем "Bearer "
        }
        return null;
    }
}