package ru.skillbox.socialnetwork.account.config;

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
                // Передаём чистый токен как параметр запроса ?token=...
                ResponseEntity<Boolean> validationResponse = authClient.validateToken(token);

                if (validationResponse.getStatusCode().is2xxSuccessful() && Boolean.TRUE.equals(validationResponse.getBody())) {
                    // Токен валиден, получаем userId
                    ResponseEntity<Long> idResponse = authClient.getUserId(token);
                    String userIdStr = idResponse.getBody().toString();

                    log.info("✅ Token validated by mc-authentication. User ID: {}", userIdStr);

                    var authentication = new UsernamePasswordAuthenticationToken(
                            userIdStr, null, Collections.emptyList()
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

    private String extractToken(HttpServletRequest request) {
        String bearer = request.getHeader("Authorization");
        if (bearer != null && bearer.startsWith("Bearer ")) {
            return bearer.substring(7);
        }
        return null;
    }
}