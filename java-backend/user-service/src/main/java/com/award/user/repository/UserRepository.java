package com.award.user.repository;

import com.award.user.entity.User;
import com.award.user.entity.User.UserStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByUsername(String username);

    Optional<User> findByEmail(String email);

    Optional<User> findByEmployeeId(String employeeId);

    Boolean existsByUsername(String username);

    Boolean existsByEmail(String email);

    Boolean existsByEmployeeId(String employeeId);

    Boolean existsByUsernameAndIdNot(String username, Long id);

    Boolean existsByEmailAndIdNot(String email, Long id);

    List<User> findByStatus(UserStatus status);

    List<User> findByDepartment(String department);

    List<User> findByRolesContaining(User.UserRole role);

    @Query("SELECT u FROM User u WHERE u.totalPoints >= :minPoints")
    List<User> findByTotalPointsGreaterThanEqual(@Param("minPoints") Integer minPoints);

    @Query("SELECT u FROM User u WHERE u.lastLoginAt < :dateTime")
    List<User> findInactiveUsersSince(@Param("dateTime") LocalDateTime dateTime);

    @Query("SELECT u FROM User u WHERE " +
           "(LOWER(u.firstName) LIKE LOWER(CONCAT('%', :searchTerm, '%')) OR " +
           "LOWER(u.lastName) LIKE LOWER(CONCAT('%', :searchTerm, '%')) OR " +
           "LOWER(u.username) LIKE LOWER(CONCAT('%', :searchTerm, '%')) OR " +
           "LOWER(u.email) LIKE LOWER(CONCAT('%', :searchTerm, '%')))")
    Page<User> searchUsers(@Param("searchTerm") String searchTerm, Pageable pageable);

    @Query("SELECT COUNT(u) FROM User u WHERE u.status = :status")
    Long countByStatus(@Param("status") UserStatus status);

    @Query("SELECT SUM(u.totalPoints) FROM User u WHERE u.status = 'ACTIVE'")
    Long getTotalPointsOfActiveUsers();
}