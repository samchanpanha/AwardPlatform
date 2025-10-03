package com.award.auth.service;

import com.award.auth.dto.AuthRequest;
import com.award.auth.dto.AuthResponse;
import com.award.auth.dto.RegisterRequest;
import com.award.common.dto.UserDto;

public interface AuthService {

    AuthResponse register(RegisterRequest request);

    AuthResponse login(AuthRequest request);

    AuthResponse refreshToken(String refreshToken);

    void logout(String token);

    UserDto getCurrentUser();

    UserDto getUserById(Long id);

    UserDto getUserByUsername(String username);

    boolean existsByUsername(String username);

    boolean existsByEmail(String email);
}