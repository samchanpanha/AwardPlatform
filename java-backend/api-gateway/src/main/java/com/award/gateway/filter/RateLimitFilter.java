package com.award.gateway.filter;

import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.Refill;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilter;
import org.springframework.cloud.gateway.filter.factory.AbstractGatewayFilterFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Component
public class RateLimitFilter extends AbstractGatewayFilterFactory<RateLimitFilter.Config> {

    private final Map<String, Bucket> buckets = new ConcurrentHashMap<>();

    @Value("${gateway.rate-limiting.enabled:true}")
    private boolean rateLimitingEnabled;

    @Value("${gateway.rate-limiting.default-rate:100}")
    private int defaultRate;

    @Value("${gateway.rate-limiting.default-burst:200}")
    private int defaultBurst;

    public RateLimitFilter() {
        super(Config.class);
    }

    @Override
    public GatewayFilter apply(Config config) {
        return (exchange, chain) -> {
            if (!rateLimitingEnabled) {
                return chain.filter(exchange);
            }

            String clientIp = getClientIP(exchange.getRequest().getRemoteAddress());
            String path = exchange.getRequest().getPath().toString();

            // Create or get bucket for this client and path
            String key = clientIp + ":" + path;
            Bucket bucket = buckets.computeIfAbsent(key, this::createNewBucket);

            if (bucket.tryConsume(1)) {
                log.debug("Request allowed for client: {} on path: {}", clientIp, path);
                return chain.filter(exchange);
            } else {
                log.warn("Rate limit exceeded for client: {} on path: {}", clientIp, path);
                exchange.getResponse().setStatusCode(HttpStatus.TOO_MANY_REQUESTS);
                return exchange.getResponse().setComplete();
            }
        };
    }

    private Bucket createNewBucket(String key) {
        Bandwidth limit = Bandwidth.classic(defaultRate, Refill.intervally(defaultRate, Duration.ofMinutes(1)));
        return Bucket.builder()
                .addLimit(limit)
                .build();
    }

    private String getClientIP(org.springframework.http.server.reactive.ServerHttpRequest.RemoteAddress remoteAddress) {
        if (remoteAddress != null && remoteAddress.getAddress() != null) {
            return remoteAddress.getAddress().getHostAddress();
        }
        return "unknown";
    }

    public static class Config {
        private int rate;
        private int burst;

        public Config() {
            this.rate = 100;
            this.burst = 200;
        }

        public Config(int rate, int burst) {
            this.rate = rate;
            this.burst = burst;
        }

        public int getRate() {
            return rate;
        }

        public void setRate(int rate) {
            this.rate = rate;
        }

        public int getBurst() {
            return burst;
        }

        public void setBurst(int burst) {
            this.burst = burst;
        }
    }
}