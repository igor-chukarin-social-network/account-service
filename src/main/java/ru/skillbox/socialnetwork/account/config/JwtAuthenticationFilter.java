package ru.skillbox.socialnetwork.account.config;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.Base64;
import java.util.Collections;
import java.util.UUID;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(JwtAuthenticationFilter.class);

    @Autowired
    private JwtClient jwtClient;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {

        // 1. Логируем, что фильтр начал работу
        log.info("JwtAuthenticationFilter: Processing request to {}", request.getRequestURI());

        // 2. Извлекаем токен из заголовка
        String token = extractToken(request);
        log.info("JWT Token extracted: {}", token != null ? "present" : "null");

        if (token != null) {
            try {
                // 3. Отправляем токен на проверку в MC-AUTH
                log.info("Validating token with MC-AUTH service...");
                JwtValidationResponse validationResponse = jwtClient.validate(token);

                // 4. Логируем результат проверки
                log.info("Token validation result: valid={}, userId={}",
                        validationResponse.isValid(),
                        validationResponse.getUserId());

                if (validationResponse.isValid()) {
                    String userId = validationResponse.getUserId();
                    UsernamePasswordAuthenticationToken authentication =
                            new UsernamePasswordAuthenticationToken(userId, null, Collections.emptyList());
                    SecurityContextHolder.getContext().setAuthentication(authentication);
                    log.info("User {} successfully authenticated via JWT", userId);
                } else {
                    log.warn("Token is invalid or expired");
                }
            } catch (Exception e) {
                // 5. Если произошла ошибка (например, нет связи с MC-AUTH)
                log.error("Error during JWT validation: {}", e.getMessage(), e);
                response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                return;
            }
        } else {
            log.debug("No JWT token found in Authorization header");
        }

        // Продолжаем цепочку фильтров
        chain.doFilter(request, response);
    }

    private String extractToken(HttpServletRequest request) {
        String bearerToken = request.getHeader("Authorization");
        if (bearerToken != null && bearerToken.startsWith("Bearer ")) {
            return bearerToken.substring(7);
        }
        return null;
    }

    private UUID extractUserIdFromToken(String token) {
        // Парсим только payload (без проверки подписи)
        String[] chunks = token.split("\\.");
        String payload = new String(Base64.getUrlDecoder().decode(chunks[1]));

        ObjectMapper mapper = new ObjectMapper();
        JsonNode jsonNode;
        try {
            jsonNode = mapper.readTree(payload);
        } catch (Exception e) {
            throw new RuntimeException("Cannot parse JWT payload", e);
        }

        String userIdStr = jsonNode.get("userId").asText();
        return UUID.fromString(userIdStr);
    }
}