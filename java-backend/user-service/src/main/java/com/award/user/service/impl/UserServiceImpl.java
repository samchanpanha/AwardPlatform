package com.award.user.service.impl;

import com.award.common.dto.UserDto;
import com.award.user.entity.User;
import com.award.user.entity.User.UserRole;
import com.award.user.entity.User.UserStatus;
import com.award.user.repository.UserRepository;
import com.award.user.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;

    @Override
    public UserDto createUser(UserDto userDto) {
        log.info("Creating new user: {}", userDto.getUsername());

        if (userRepository.existsByUsername(userDto.getUsername())) {
            throw new RuntimeException("Username is already taken!");
        }

        if (userRepository.existsByEmail(userDto.getEmail())) {
            throw new RuntimeException("Email is already in use!");
        }

        User user = User.builder()
                .username(userDto.getUsername())
                .email(userDto.getEmail())
                .firstName(userDto.getFirstName())
                .lastName(userDto.getLastName())
                .phoneNumber(userDto.getPhoneNumber())
                .status(UserStatus.ACTIVE)
                .roles(userDto.getRoles() != null ?
                    userDto.getRoles().stream().map(UserRole::valueOf).collect(Collectors.toList()) :
                    List.of(UserRole.USER))
                .department(userDto.getDepartment())
                .position(userDto.getPosition())
                .employeeId(userDto.getEmployeeId())
                .totalPoints(0)
                .totalAwards(0)
                .build();

        User savedUser = userRepository.save(user);
        log.info("Successfully created user: {}", savedUser.getUsername());

        return convertToDto(savedUser);
    }

    @Override
    public UserDto updateUser(Long id, UserDto userDto) {
        log.info("Updating user with id: {}", id);

        User user = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found with id: " + id));

        if (userRepository.existsByUsernameAndIdNot(userDto.getUsername(), id)) {
            throw new RuntimeException("Username is already taken!");
        }

        if (userRepository.existsByEmailAndIdNot(userDto.getEmail(), id)) {
            throw new RuntimeException("Email is already in use!");
        }

        user.setUsername(userDto.getUsername());
        user.setEmail(userDto.getEmail());
        user.setFirstName(userDto.getFirstName());
        user.setLastName(userDto.getLastName());
        user.setPhoneNumber(userDto.getPhoneNumber());
        user.setDepartment(userDto.getDepartment());
        user.setPosition(userDto.getPosition());
        user.setEmployeeId(userDto.getEmployeeId());

        if (userDto.getRoles() != null) {
            user.setRoles(userDto.getRoles().stream()
                    .map(UserRole::valueOf)
                    .collect(Collectors.toList()));
        }

        User updatedUser = userRepository.save(user);
        log.info("Successfully updated user: {}", updatedUser.getUsername());

        return convertToDto(updatedUser);
    }

    @Override
    @Transactional(readOnly = true)
    public UserDto getUserById(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found with id: " + id));
        return convertToDto(user);
    }

    @Override
    @Transactional(readOnly = true)
    public UserDto getUserByUsername(String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("User not found with username: " + username));
        return convertToDto(user);
    }

    @Override
    @Transactional(readOnly = true)
    public UserDto getUserByEmail(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found with email: " + email));
        return convertToDto(user);
    }

    @Override
    @Transactional(readOnly = true)
    public List<UserDto> getAllUsers() {
        return userRepository.findAll().stream()
                .map(this::convertToDto)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public Page<UserDto> getUsersWithPagination(Pageable pageable) {
        return userRepository.findAll(pageable).map(this::convertToDto);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<UserDto> searchUsers(String searchTerm, Pageable pageable) {
        return userRepository.searchUsers(searchTerm, pageable).map(this::convertToDto);
    }

    @Override
    public void deleteUser(Long id) {
        log.info("Deleting user with id: {}", id);

        if (!userRepository.existsById(id)) {
            throw new RuntimeException("User not found with id: " + id);
        }

        userRepository.deleteById(id);
        log.info("Successfully deleted user with id: {}", id);
    }

    @Override
    public void deactivateUser(Long id) {
        log.info("Deactivating user with id: {}", id);

        User user = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found with id: " + id));

        user.setStatus(UserStatus.INACTIVE);
        userRepository.save(user);

        log.info("Successfully deactivated user: {}", user.getUsername());
    }

    @Override
    public void activateUser(Long id) {
        log.info("Activating user with id: {}", id);

        User user = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found with id: " + id));

        user.setStatus(UserStatus.ACTIVE);
        userRepository.save(user);

        log.info("Successfully activated user: {}", user.getUsername());
    }

    @Override
    public UserDto updateUserRoles(Long id, List<String> roles) {
        log.info("Updating roles for user with id: {}", id);

        User user = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found with id: " + id));

        user.setRoles(roles.stream()
                .map(UserRole::valueOf)
                .collect(Collectors.toList()));

        User updatedUser = userRepository.save(user);
        log.info("Successfully updated roles for user: {}", updatedUser.getUsername());

        return convertToDto(updatedUser);
    }

    @Override
    public UserDto updateUserPoints(Long id, Integer points) {
        log.info("Updating points for user with id: {} to {}", id, points);

        User user = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found with id: " + id));

        user.setTotalPoints(points);
        User updatedUser = userRepository.save(user);

        log.info("Successfully updated points for user: {}", updatedUser.getUsername());

        return convertToDto(updatedUser);
    }

    @Override
    @Transactional(readOnly = true)
    public Map<String, Object> getUserStatistics() {
        Map<String, Object> stats = new HashMap<>();

        stats.put("totalUsers", userRepository.count());
        stats.put("activeUsers", userRepository.countByStatus(UserStatus.ACTIVE));
        stats.put("inactiveUsers", userRepository.countByStatus(UserStatus.INACTIVE));
        stats.put("totalPoints", userRepository.getTotalPointsOfActiveUsers());

        return stats;
    }

    @Override
    @Transactional(readOnly = true)
    public List<UserDto> getUsersByDepartment(String department) {
        return userRepository.findByDepartment(department).stream()
                .map(this::convertToDto)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<UserDto> getUsersByRole(String role) {
        return userRepository.findByRolesContaining(UserRole.valueOf(role)).stream()
                .map(this::convertToDto)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<UserDto> getTopUsersByPoints(Integer limit) {
        return userRepository.findAll().stream()
                .sorted((u1, u2) -> Integer.compare(u2.getTotalPoints(), u1.getTotalPoints()))
                .limit(limit != null ? limit : 10)
                .map(this::convertToDto)
                .collect(Collectors.toList());
    }

    @Override
    public void updateLastLogin(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found with id: " + id));

        user.setLastLoginAt(LocalDateTime.now());
        userRepository.save(user);
    }

    private UserDto convertToDto(User user) {
        return UserDto.builder()
                .id(user.getId())
                .username(user.getUsername())
                .email(user.getEmail())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .phoneNumber(user.getPhoneNumber())
                .enabled(user.getStatus() == UserStatus.ACTIVE)
                .roles(user.getRoles().stream().map(Enum::name).collect(Collectors.toSet()))
                .department(user.getDepartment())
                .position(user.getPosition())
                .employeeId(user.getEmployeeId())
                .createdAt(user.getCreatedAt())
                .updatedAt(user.getUpdatedAt())
                .createdBy(user.getCreatedBy())
                .updatedBy(user.getUpdatedBy())
                .build();
    }
}