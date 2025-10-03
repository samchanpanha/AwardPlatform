package com.award.award.repository;

import com.award.award.entity.Award;
import com.award.award.entity.Award.AwardStatus;
import com.award.award.entity.Award.AwardType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface AwardRepository extends JpaRepository<Award, Long> {

    List<Award> findByUserId(Long userId);

    List<Award> findByUserIdAndStatus(Long userId, AwardStatus status);

    List<Award> findByStatus(AwardStatus status);

    List<Award> findByType(AwardType type);

    List<Award> findByCategory(String category);

    List<Award> findByAwardedBy(String awardedBy);

    List<Award> findByClaimedBy(String claimedBy);

    @Query("SELECT a FROM Award a WHERE a.userId = :userId AND a.status = 'ACTIVE' AND (a.expiresAt IS NULL OR a.expiresAt > :now)")
    List<Award> findClaimableAwardsByUserId(@Param("userId") Long userId, @Param("now") LocalDateTime now);

    @Query("SELECT a FROM Award a WHERE a.status = 'ACTIVE' AND (a.expiresAt IS NULL OR a.expiresAt > :now)")
    List<Award> findClaimableAwards(@Param("now") LocalDateTime now);

    @Query("SELECT a FROM Award a WHERE a.expiresAt < :now AND a.status = 'ACTIVE'")
    List<Award> findExpiredAwards(@Param("now") LocalDateTime now);

    @Query("SELECT a FROM Award a WHERE a.claimCode = :claimCode")
    Optional<Award> findByClaimCode(@Param("claimCode") String claimCode);

    @Query("SELECT a FROM Award a WHERE " +
           "(LOWER(a.name) LIKE LOWER(CONCAT('%', :searchTerm, '%')) OR " +
           "LOWER(a.description) LIKE LOWER(CONCAT('%', :searchTerm, '%')) OR " +
           "LOWER(a.category) LIKE LOWER(CONCAT('%', :searchTerm, '%')))")
    Page<Award> searchAwards(@Param("searchTerm") String searchTerm, Pageable pageable);

    @Query("SELECT a FROM Award a WHERE a.userId = :userId AND a.type = :type")
    List<Award> findByUserIdAndType(@Param("userId") Long userId, @Param("type") AwardType type);

    @Query("SELECT COUNT(a) FROM Award a WHERE a.status = :status")
    Long countByStatus(@Param("status") AwardStatus status);

    @Query("SELECT COUNT(a) FROM Award a WHERE a.userId = :userId")
    Long countByUserId(@Param("userId") Long userId);

    @Query("SELECT COUNT(a) FROM Award a WHERE a.userId = :userId AND a.status = :status")
    Long countByUserIdAndStatus(@Param("userId") Long userId, @Param("status") AwardStatus status);

    @Query("SELECT SUM(a.pointsValue) FROM Award a WHERE a.userId = :userId AND a.status = 'CLAIMED'")
    Long getTotalPointsEarnedByUser(@Param("userId") Long userId);

    @Query("SELECT SUM(a.monetaryValue) FROM Award a WHERE a.userId = :userId AND a.status = 'CLAIMED' AND a.type = 'MONETARY'")
    BigDecimal getTotalMonetaryValueEarnedByUser(@Param("userId") Long userId);

    @Query("SELECT a FROM Award a WHERE a.tags LIKE %:tag%")
    List<Award> findByTag(@Param("tag") String tag);

    @Query("SELECT DISTINCT a.category FROM Award a ORDER BY a.category")
    List<String> findDistinctCategories();

    @Query("SELECT a FROM Award a WHERE a.awardedAt BETWEEN :startDate AND :endDate")
    List<Award> findAwardsBetweenDates(@Param("startDate") LocalDateTime startDate,
                                      @Param("endDate") LocalDateTime endDate);

    @Query("SELECT a FROM Award a WHERE a.userId IN :userIds AND a.status = :status")
    List<Award> findByUserIdsAndStatus(@Param("userIds") List<Long> userIds, @Param("status") AwardStatus status);
}