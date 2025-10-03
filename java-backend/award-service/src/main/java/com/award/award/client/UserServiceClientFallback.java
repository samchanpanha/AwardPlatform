package com.award.award.client;

import com.award.common.dto.UserDto;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Map;

@Slf4j
@Component
public class UserServiceClientFallback implements UserServiceClient {

    @Override
    public UserDto getUserById(Long id) {
        log.warn("Fallback: User service is not available for getUserById({})", id);
        return createFallbackUser(id);
    }

    @Override
    public UserDto getUserByUsername(String username) {
        log.warn("Fallback: User service is not available for getUserByUsername({})", username);
        return createFallbackUser(null);
    }

    @Override
    public UserDto updateUserPoints(Long id, Map<String, Integer> points) {
        log.warn("Fallback: User service is not available for updateUserPoints({}, {})", id, points);
        return createFallbackUser(id);
    }

    @Override
    public Map<String, String> updateLastLogin(Long id) {
        log.warn("Fallback: User service is not available for updateLastLogin({})", id);
        return Map.of("message", "Service unavailable");
    }

    private UserDto createFallbackUser(Long id) {
        return UserDto.builder()
                .id(id)
                .username("unavailable")
                .email("unavailable")
                .firstName("Service")
                .lastName("Unavailable")
                .enabled(false)
                .build();
    }
}