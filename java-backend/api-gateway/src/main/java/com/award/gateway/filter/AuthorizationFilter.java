package com.award.gateway.filter;

import com.award.common.util.JwtUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilter;
import org.springframework.cloud.gateway.filter.factory.AbstractGatewayFilterFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.List;

@Slf4j
@Component
public class AuthorizationFilter extends AbstractGatewayFilterFactory<AuthorizationFilter.Config> {

    private final JwtUtil jwtUtil;

    @Value("${gateway.jwt.secret:mySecretKeyForJWTTokenGenerationAndValidationThatShouldBeLongEnough}")
    private String jwtSecret;

    public AuthorizationFilter(JwtUtil jwtUtil) {
        super(Config.class);
        this.jwtUtil = jwtUtil;
    }

    @Override
    public GatewayFilter apply(Config config) {
        return (exchange, chain) -> {
            String path = exchange.getRequest().getPath().toString();
            log.debug("Authorization filter for path: {}", path);

            // Skip authorization for public endpoints
            if (isPublicEndpoint(path)) {
                return chain.filter(exchange);
            }

            String authHeader = exchange.getRequest().getHeaders().getFirst(HttpHeaders.AUTHORIZATION);

            if (!StringUtils.hasText(authHeader) || !authHeader.startsWith("Bearer ")) {
                log.warn("Missing or invalid authorization header for path: {}", path);
                exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
                return exchange.getResponse().setComplete();
            }

            String token = authHeader.substring(7);

            try {
                // Temporarily set the JWT secret for validation
                // In a real scenario, this should be handled more securely
                if (!jwtUtil.validateToken(token)) {
                    log.warn("Invalid JWT token for path: {}", path);
                    exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
                    return exchange.getResponse().setComplete();
                }

                log.debug("JWT token validated successfully for path: {}", path);

            } catch (Exception e) {
                log.error("Error validating JWT token: {}", e.getMessage());
                exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
                return exchange.getResponse().setComplete();
            }

            return chain.filter(exchange);
        };
    }

    private boolean isPublicEndpoint(String path) {
        return path.matches(".*/api/auth/(login|register|refresh|health)") ||
               path.matches(".*/actuator/.*") ||
               path.matches(".*/api/.*/health");
    }

    public static class Config {
        // Configuration properties can be added here if needed
    }
}