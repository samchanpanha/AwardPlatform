package com.award.user.service;

import com.award.common.dto.UserDto;
import com.award.user.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Map;

public interface UserService {

    UserDto createUser(UserDto userDto);

    UserDto updateUser(Long id, UserDto userDto);

    UserDto getUserById(Long id);

    UserDto getUserByUsername(String username);

    UserDto getUserByEmail(String email);

    List<UserDto> getAllUsers();

    Page<UserDto> getUsersWithPagination(Pageable pageable);

    Page<UserDto> searchUsers(String searchTerm, Pageable pageable);

    void deleteUser(Long id);

    void deactivateUser(Long id);

    void activateUser(Long id);

    UserDto updateUserRoles(Long id, List<String> roles);

    UserDto updateUserPoints(Long id, Integer points);

    Map<String, Object> getUserStatistics();

    List<UserDto> getUsersByDepartment(String department);

    List<UserDto> getUsersByRole(String role);

    List<UserDto> getTopUsersByPoints(Integer limit);

    void updateLastLogin(Long id);
}