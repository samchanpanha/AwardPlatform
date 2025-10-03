package com.award.award.service.impl;

import com.award.award.client.UserServiceClient;
import com.award.award.entity.Award;
import com.award.award.entity.Award.AwardStatus;
import com.award.award.entity.Award.AwardType;
import com.award.award.repository.AwardRepository;
import com.award.award.service.AwardService;
import com.award.common.dto.AwardDto;
import com.award.common.dto.UserDto;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Scheduled;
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
public class AwardServiceImpl implements AwardService {

    private final AwardRepository awardRepository;
    private final UserServiceClient userServiceClient;
    private final JavaMailSender mailSender;

    @Value("${spring.mail.username:noreply@awardplatform.com}")
    private String fromEmail;

    @Value("${award.expiration.default-validity-days:30}")
    private Integer defaultValidityDays;

    @Override
    public AwardDto createAward(AwardDto awardDto) {
        log.info("Creating new award: {}", awardDto.getName());

        // Validate user exists
        try {
            UserDto user = userServiceClient.getUserById(awardDto.getUserId());
            awardDto.setUserName(user.getFirstName() + " " + user.getLastName());
        } catch (Exception e) {
            log.error("User not found: {}", awardDto.getUserId());
            throw new RuntimeException("User not found: " + awardDto.getUserId());
        }

        Award award = Award.builder()
                .name(awardDto.getName())
                .description(awardDto.getDescription())
                .type(AwardType.valueOf(awardDto.getType().name()))
                .monetaryValue(awardDto.getMonetaryValue())
                .currency(awardDto.getCurrency())
                .pointsValue(awardDto.getPointsValue())
                .category(awardDto.getCategory())
                .userId(awardDto.getUserId())
                .userName(awardDto.getUserName())
                .status(AwardStatus.ACTIVE)
                .awardedAt(LocalDateTime.now())
                .expiresAt(awardDto.getExpiresAt() != null ?
                    awardDto.getExpiresAt() :
                    LocalDateTime.now().plusDays(defaultValidityDays))
                .awardedBy(awardDto.getAwardedBy())
                .tags(awardDto.getTags())
                .imageUrl(awardDto.getImageUrl())
                .termsAndConditions(awardDto.getTermsAndConditions())
                .maxClaims(awardDto.getMaxClaims())
                .build();

        Award savedAward = awardRepository.save(award);
        log.info("Successfully created award: {}", savedAward.getName());

        // Send notification
        try {
            UserDto user = userServiceClient.getUserById(savedAward.getUserId());
            sendAwardNotification(convertToDto(savedAward), user);
        } catch (Exception e) {
            log.warn("Failed to send award notification: {}", e.getMessage());
        }

        return convertToDto(savedAward);
    }

    @Override
    public AwardDto updateAward(Long id, AwardDto awardDto) {
        log.info("Updating award with id: {}", id);

        Award award = awardRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Award not found with id: " + id));

        award.setName(awardDto.getName());
        award.setDescription(awardDto.getDescription());
        award.setType(AwardType.valueOf(awardDto.getType().name()));
        award.setMonetaryValue(awardDto.getMonetaryValue());
        award.setCurrency(awardDto.getCurrency());
        award.setPointsValue(awardDto.getPointsValue());
        award.setCategory(awardDto.getCategory());
        award.setExpiresAt(awardDto.getExpiresAt());
        award.setTags(awardDto.getTags());
        award.setImageUrl(awardDto.getImageUrl());
        award.setTermsAndConditions(awardDto.getTermsAndConditions());
        award.setMaxClaims(awardDto.getMaxClaims());

        Award updatedAward = awardRepository.save(award);
        log.info("Successfully updated award: {}", updatedAward.getName());

        return convertToDto(updatedAward);
    }

    @Override
    @Transactional(readOnly = true)
    public AwardDto getAwardById(Long id) {
        Award award = awardRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Award not found with id: " + id));
        return convertToDto(award);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AwardDto> getAllAwards() {
        return awardRepository.findAll().stream()
                .map(this::convertToDto)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public Page<AwardDto> getAwardsWithPagination(Pageable pageable) {
        return awardRepository.findAll(pageable).map(this::convertToDto);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<AwardDto> searchAwards(String searchTerm, Pageable pageable) {
        return awardRepository.searchAwards(searchTerm, pageable).map(this::convertToDto);
    }

    @Override
    public void deleteAward(Long id) {
        log.info("Deleting award with id: {}", id);

        if (!awardRepository.existsById(id)) {
            throw new RuntimeException("Award not found with id: " + id);
        }

        awardRepository.deleteById(id);
        log.info("Successfully deleted award with id: {}", id);
    }

    @Override
    public void cancelAward(Long id) {
        log.info("Cancelling award with id: {}", id);

        Award award = awardRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Award not found with id: " + id));

        award.setStatus(AwardStatus.CANCELLED);
        awardRepository.save(award);

        log.info("Successfully cancelled award: {}", award.getName());
    }

    @Override
    public void expireAward(Long id) {
        log.info("Expiring award with id: {}", id);

        Award award = awardRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Award not found with id: " + id));

        award.setStatus(AwardStatus.EXPIRED);
        awardRepository.save(award);

        log.info("Successfully expired award: {}", award.getName());
    }

    @Override
    public AwardDto claimAward(Long awardId, String claimedBy) {
        log.info("Claiming award with id: {} by user: {}", awardId, claimedBy);

        Award award = awardRepository.findById(awardId)
                .orElseThrow(() -> new RuntimeException("Award not found with id: " + awardId));

        if (!award.isClaimable()) {
            throw new RuntimeException("Award is not claimable");
        }

        award.claim(claimedBy);
        Award claimedAward = awardRepository.save(award);

        // Update user points if it's a points award
        if (award.getType() == AwardType.POINTS && award.getPointsValue() != null) {
            try {
                Map<String, Integer> pointsUpdate = new HashMap<>();
                pointsUpdate.put("points", award.getPointsValue());

                UserDto updatedUser = userServiceClient.updateUserPoints(award.getUserId(), pointsUpdate);
                log.info("Updated user points for user: {}", updatedUser.getUsername());
            } catch (Exception e) {
                log.error("Failed to update user points: {}", e.getMessage());
            }
        }

        // Send claim notification
        try {
            UserDto user = userServiceClient.getUserById(award.getUserId());
            sendClaimNotification(convertToDto(claimedAward), user);
        } catch (Exception e) {
            log.warn("Failed to send claim notification: {}", e.getMessage());
        }

        log.info("Successfully claimed award: {}", claimedAward.getName());
        return convertToDto(claimedAward);
    }

    @Override
    public AwardDto claimAwardByCode(String claimCode, String claimedBy) {
        log.info("Claiming award with code: {} by user: {}", claimCode, claimedBy);

        Award award = awardRepository.findByClaimCode(claimCode)
                .orElseThrow(() -> new RuntimeException("Award not found with claim code: " + claimCode));

        return claimAward(award.getId(), claimedBy);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AwardDto> getAwardsByUser(Long userId) {
        return awardRepository.findByUserId(userId).stream()
                .map(this::convertToDto)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<AwardDto> getClaimableAwardsByUser(Long userId) {
        return awardRepository.findClaimableAwardsByUserId(userId, LocalDateTime.now()).stream()
                .map(this::convertToDto)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<AwardDto> getAwardsByCategory(String category) {
        return awardRepository.findByCategory(category).stream()
                .map(this::convertToDto)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<AwardDto> getAwardsByType(String type) {
        return awardRepository.findByType(AwardType.valueOf(type)).stream()
                .map(this::convertToDto)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<AwardDto> getExpiredAwards() {
        return awardRepository.findExpiredAwards(LocalDateTime.now()).stream()
                .map(this::convertToDto)
                .collect(Collectors.toList());
    }

    @Override
    @Scheduled(fixedRateString = "${award.expiration.check-interval:300000}")
    public void processExpiredAwards() {
        log.info("Processing expired awards");

        List<Award> expiredAwards = awardRepository.findExpiredAwards(LocalDateTime.now());

        for (Award award : expiredAwards) {
            award.setStatus(AwardStatus.EXPIRED);
            awardRepository.save(award);
            log.info("Expired award: {}", award.getName());
        }

        if (!expiredAwards.isEmpty()) {
            log.info("Processed {} expired awards", expiredAwards.size());
        }
    }

    @Override
    @Transactional(readOnly = true)
    public Map<String, Object> getAwardStatistics() {
        Map<String, Object> stats = new HashMap<>();

        stats.put("totalAwards", awardRepository.count());
        stats.put("activeAwards", awardRepository.countByStatus(AwardStatus.ACTIVE));
        stats.put("claimedAwards", awardRepository.countByStatus(AwardStatus.CLAIMED));
        stats.put("expiredAwards", awardRepository.countByStatus(AwardStatus.EXPIRED));
        stats.put("cancelledAwards", awardRepository.countByStatus(AwardStatus.CANCELLED));

        return stats;
    }

    @Override
    @Transactional(readOnly = true)
    public List<AwardDto> getAwardsByTag(String tag) {
        return awardRepository.findByTag(tag).stream()
                .map(this::convertToDto)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<String> getAvailableCategories() {
        return awardRepository.findDistinctCategories();
    }

    @Override
    @Transactional(readOnly = true)
    public List<AwardDto> getRecentAwards(Integer limit) {
        return awardRepository.findAll().stream()
                .sorted((a1, a2) -> a2.getAwardedAt().compareTo(a1.getAwardedAt()))
                .limit(limit != null ? limit : 10)
                .map(this::convertToDto)
                .collect(Collectors.toList());
    }

    @Override
    public void sendAwardNotification(AwardDto award, UserDto user) {
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(fromEmail);
            message.setTo(user.getEmail());
            message.setSubject("Congratulations! You've received an award");
            message.setText(String.format(
                "Dear %s,\n\nCongratulations! You've been awarded: %s\n\n" +
                "Award Details:\n" +
                "Type: %s\n" +
                "Value: %s %s\n" +
                "Points: %d\n" +
                "Category: %s\n\n" +
                "Please log in to your account to claim your award.\n\n" +
                "Best regards,\nAward Platform Team",
                user.getFirstName(),
                award.getName(),
                award.getType(),
                award.getMonetaryValue() != null ? award.getMonetaryValue() : "N/A",
                award.getCurrency() != null ? award.getCurrency() : "",
                award.getPointsValue() != null ? award.getPointsValue() : 0,
                award.getCategory()
            ));

            mailSender.send(message);
            log.info("Award notification sent to: {}", user.getEmail());
        } catch (Exception e) {
            log.error("Failed to send award notification: {}", e.getMessage());
        }
    }

    @Override
    public void sendClaimNotification(AwardDto award, UserDto user) {
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(fromEmail);
            message.setTo(user.getEmail());
            message.setSubject("Award Claimed Successfully");
            message.setText(String.format(
                "Dear %s,\n\nYour award has been successfully claimed!\n\n" +
                "Award Details:\n" +
                "Name: %s\n" +
                "Type: %s\n" +
                "Value: %s %s\n" +
                "Points: %d\n" +
                "Claimed At: %s\n\n" +
                "Thank you for using our platform!\n\n" +
                "Best regards,\nAward Platform Team",
                user.getFirstName(),
                award.getName(),
                award.getType(),
                award.getMonetaryValue() != null ? award.getMonetaryValue() : "N/A",
                award.getCurrency() != null ? award.getCurrency() : "",
                award.getPointsValue() != null ? award.getPointsValue() : 0,
                award.getClaimedAt()
            ));

            mailSender.send(message);
            log.info("Claim notification sent to: {}", user.getEmail());
        } catch (Exception e) {
            log.error("Failed to send claim notification: {}", e.getMessage());
        }
    }

    private AwardDto convertToDto(Award award) {
        return AwardDto.builder()
                .id(award.getId())
                .name(award.getName())
                .description(award.getDescription())
                .type(com.award.common.dto.AwardDto.AwardType.valueOf(award.getType().name()))
                .monetaryValue(award.getMonetaryValue())
                .currency(award.getCurrency())
                .pointsValue(award.getPointsValue())
                .category(award.getCategory())
                .userId(award.getUserId())
                .userName(award.getUserName())
                .status(com.award.common.dto.AwardDto.AwardStatus.valueOf(award.getStatus().name()))
                .awardedAt(award.getAwardedAt())
                .expiresAt(award.getExpiresAt())
                .claimedAt(award.getClaimedAt())
                .awardedBy(award.getAwardedBy())
                .claimedBy(award.getClaimedBy())
                .tags(award.getTags())
                .imageUrl(award.getImageUrl())
                .termsAndConditions(award.getTermsAndConditions())
                .createdAt(award.getCreatedAt())
                .updatedAt(award.getUpdatedAt())
                .build();
    }
}