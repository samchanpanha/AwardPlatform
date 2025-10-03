package com.award.gateway.filter;

import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.UUID;

@Slf4j
@Component
public class GlobalFilter implements GlobalFilter, Ordered {

    private static final String CORRELATION_ID = "X-Correlation-ID";
    private static final String START_TIME = "startTime";

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String correlationId = exchange.getRequest().getHeaders().getFirst(CORRELATION_ID);

        if (correlationId == null || correlationId.trim().isEmpty()) {
            correlationId = UUID.randomUUID().toString();
            log.debug("Generated new correlation ID: {}", correlationId);
        } else {
            log.debug("Using existing correlation ID: {}", correlationId);
        }

        // Add correlation ID to request headers
        ServerWebExchange modifiedExchange = exchange.mutate()
                .request(exchange.getRequest().mutate()
                        .header(CORRELATION_ID, correlationId)
                        .build())
                .build();

        // Add start time for performance monitoring
        modifiedExchange.getAttributes().put(START_TIME, System.currentTimeMillis());

        String finalCorrelationId = correlationId;
        String path = exchange.getRequest().getPath().toString();
        String method = exchange.getRequest().getMethod().toString();

        log.info("Incoming request: {} {} with correlation ID: {}", method, path, finalCorrelationId);

        return chain.filter(modifiedExchange)
                .then(Mono.fromRunnable(() -> {
                    Long startTime = (Long) modifiedExchange.getAttributes().get(START_TIME);
                    Long executionTime = System.currentTimeMillis() - startTime;

                    HttpStatus statusCode = (HttpStatus) modifiedExchange.getResponse().getStatusCode();

                    log.info("Completed request: {} {} with correlation ID: {} - Status: {} - Execution time: {}ms",
                            method, path, finalCorrelationId, statusCode, executionTime);

                    // Add correlation ID to response headers
                    modifiedExchange.getResponse().getHeaders().add(CORRELATION_ID, finalCorrelationId);
                }));
    }

    @Override
    public int getOrder() {
        return -1; // Execute before other filters
    }
}