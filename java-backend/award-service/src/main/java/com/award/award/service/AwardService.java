package com.award.award.service;

import com.award.common.dto.AwardDto;
import com.award.common.dto.UserDto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Map;

public interface AwardService {

    AwardDto createAward(AwardDto awardDto);

    AwardDto updateAward(Long id, AwardDto awardDto);

    AwardDto getAwardById(Long id);

    List<AwardDto> getAllAwards();

    Page<AwardDto> getAwardsWithPagination(Pageable pageable);

    Page<AwardDto> searchAwards(String searchTerm, Pageable pageable);

    void deleteAward(Long id);

    void cancelAward(Long id);

    void expireAward(Long id);

    AwardDto claimAward(Long awardId, String claimedBy);

    AwardDto claimAwardByCode(String claimCode, String claimedBy);

    List<AwardDto> getAwardsByUser(Long userId);

    List<AwardDto> getClaimableAwardsByUser(Long userId);

    List<AwardDto> getAwardsByCategory(String category);

    List<AwardDto> getAwardsByType(String type);

    List<AwardDto> getExpiredAwards();

    void processExpiredAwards();

    Map<String, Object> getAwardStatistics();

    List<AwardDto> getAwardsByTag(String tag);

    List<String> getAvailableCategories();

    List<AwardDto> getRecentAwards(Integer limit);

    void sendAwardNotification(AwardDto award, UserDto user);

    void sendClaimNotification(AwardDto award, UserDto user);
}