package com.award.award.client;

import com.award.common.dto.UserDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.Map;

@FeignClient(name = "user-service", fallback = UserServiceClientFallback.class)
public interface UserServiceClient {

    @GetMapping("/api/users/{id}")
    UserDto getUserById(@PathVariable("id") Long id);

    @GetMapping("/api/users/username/{username}")
    UserDto getUserByUsername(@PathVariable("username") String username);

    @PutMapping("/api/users/{id}/points")
    UserDto updateUserPoints(@PathVariable("id") Long id, @RequestBody Map<String, Integer> points);

    @GetMapping("/api/users/{id}/last-login")
    Map<String, String> updateLastLogin(@PathVariable("id") Long id);
}