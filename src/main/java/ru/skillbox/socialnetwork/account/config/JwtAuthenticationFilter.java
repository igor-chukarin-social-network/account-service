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
import java.util.Collections;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(JwtAuthenticationFilter.class);

    @Autowired
    private JwtClient jwtClient;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {

        log.info("JwtAuthenticationFilter: Processing request to {}", request.getRequestURI());

        // Извлекаем токен из заголовка
        String token = extractToken(request);
        log.info("JWT Token extracted: {}", token != null ? "present" : "null");

        if (token != null) {
            try {
                // ПАРСИМ JWT САМИ (без вызова MC-AUTH)
                String userId = extractUserIdFromToken(token);
                log.info("✅ User ID extracted from JWT: {}", userId);

                // Создаем аутентификацию
                UsernamePasswordAuthenticationToken authentication =
                        new UsernamePasswordAuthenticationToken(userId, null, Collections.emptyList());
                authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));

                SecurityContextHolder.getContext().setAuthentication(authentication);
                log.info("✅ User {} successfully authenticated via JWT", userId);

            } catch (Exception e) {
                log.error("❌ Error during JWT parsing: {}", e.getMessage());
                response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                response.getWriter().write("Invalid JWT token");
                return;
            }
        } else {
            log.debug("No JWT token found in Authorization header");
        }

        chain.doFilter(request, response);
    }

    private String extractToken(HttpServletRequest request) {
        String bearerToken = request.getHeader("Authorization");
        if (bearerToken != null && bearerToken.startsWith("Bearer ")) {
            return bearerToken.substring(7);
        }
        return null;
    }

    private String extractUserIdFromToken(String token) {
        try {
            // JWT токен состоит из 3 частей: header.payload.signature
            String[] chunks = token.split("\\.");

            // Декодируем payload (вторая часть)
            String payload = new String(java.util.Base64.getUrlDecoder().decode(chunks[1]));

            // Парсим JSON payload
            ObjectMapper mapper = new ObjectMapper();
            JsonNode jsonNode = mapper.readTree(payload);

            // userId хранится в поле "sub" (subject)
            String userId = jsonNode.get("sub").asText();

            log.debug("✅ Extracted userId from JWT: {}", userId);
            return userId;

        } catch (Exception e) {
            log.error("❌ Failed to extract userId from JWT: {}", e.getMessage());
            throw new RuntimeException("Invalid JWT token", e);
        }
    }
}