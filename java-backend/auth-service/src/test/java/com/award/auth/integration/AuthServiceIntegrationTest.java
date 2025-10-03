package com.award.auth.integration;

import com.award.auth.dto.AuthRequest;
import com.award.auth.dto.AuthResponse;
import com.award.auth.dto.RegisterRequest;
import com.award.auth.entity.User;
import com.award.auth.repository.UserRepository;
import com.award.auth.service.AuthService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.containers.RedisContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@Testcontainers
class AuthServiceIntegrationTest {

    @Container
    static MySQLContainer<?> mysql = new MySQLContainer<>(DockerImageName.parse("mysql:8.0"))
            .withDatabaseName("award_platform_test")
            .withUsername("test")
            .withPassword("test");

    @Container
    static RedisContainer redis = new RedisContainer(DockerImageName.parse("redis:7-alpine"))
            .withExposedPorts(6379);

    @Autowired
    private AuthService authService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private TestRestTemplate restTemplate;

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", mysql::getJdbcUrl);
        registry.add("spring.datasource.username", mysql::getUsername);
        registry.add("spring.datasource.password", mysql::getPassword);
        registry.add("spring.redis.host", redis::getHost);
        registry.add("spring.redis.port", redis::getFirstMappedPort);
    }

    @Test
    void contextLoads() {
        assertNotNull(authService);
        assertNotNull(userRepository);
        assertNotNull(restTemplate);
    }

    @Test
    void registerAndLogin_ShouldWorkEndToEnd() {
        // Register a new user
        RegisterRequest registerRequest = RegisterRequest.builder()
                .username("integrationtest")
                .email("integration@test.com")
                .password("password123")
                .firstName("Integration")
                .lastName("Test")
                .build();

        AuthResponse registerResponse = authService.register(registerRequest);
        assertNotNull(registerResponse);
        assertNotNull(registerResponse.getAccessToken());
        assertEquals("integrationtest", registerResponse.getUsername());

        // Verify user was created in database
        User savedUser = userRepository.findByUsername("integrationtest").orElse(null);
        assertNotNull(savedUser);
        assertEquals("integration@test.com", savedUser.getEmail());
        assertTrue(savedUser.getEnabled());

        // Login with the registered user
        AuthRequest loginRequest = AuthRequest.builder()
                .username("integrationtest")
                .password("password123")
                .build();

        AuthResponse loginResponse = authService.login(loginRequest);
        assertNotNull(loginResponse);
        assertNotNull(loginResponse.getAccessToken());
        assertEquals("integrationtest", loginResponse.getUsername());

        // Test API endpoint
        ResponseEntity<String> healthResponse = restTemplate
                .getForEntity("/api/auth/health", String.class);

        assertEquals(HttpStatus.OK, healthResponse.getStatusCode());
    }

    @Test
    void registerDuplicateUsername_ShouldFail() {
        RegisterRequest registerRequest = RegisterRequest.builder()
                .username("duplicate")
                .email("duplicate1@test.com")
                .password("password123")
                .firstName("Duplicate")
                .lastName("Test")
                .build();

        // First registration should succeed
        AuthResponse firstResponse = authService.register(registerRequest);
        assertNotNull(firstResponse);

        // Second registration with same username should fail
        RegisterRequest duplicateRequest = RegisterRequest.builder()
                .username("duplicate")
                .email("duplicate2@test.com")
                .password("password123")
                .firstName("Duplicate")
                .lastName("Test2")
                .build();

        RuntimeException exception = assertThrows(RuntimeException.class,
            () -> authService.register(duplicateRequest));

        assertEquals("Username is already taken!", exception.getMessage());
    }

    @Test
    void registerDuplicateEmail_ShouldFail() {
        RegisterRequest registerRequest = RegisterRequest.builder()
                .username("user1")
                .email("duplicate@test.com")
                .password("password123")
                .firstName("User")
                .lastName("One")
                .build();

        // First registration should succeed
        AuthResponse firstResponse = authService.register(registerRequest);
        assertNotNull(firstResponse);

        // Second registration with same email should fail
        RegisterRequest duplicateRequest = RegisterRequest.builder()
                .username("user2")
                .email("duplicate@test.com")
                .password("password123")
                .firstName("User")
                .lastName("Two")
                .build();

        RuntimeException exception = assertThrows(RuntimeException.class,
            () -> authService.register(duplicateRequest));

        assertEquals("Email is already in use!", exception.getMessage());
    }
}