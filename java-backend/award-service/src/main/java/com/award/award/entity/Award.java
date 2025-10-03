package com.award.award.entity;

import com.award.common.entity.BaseEntity;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "awards")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Award extends BaseEntity {

    @Column(nullable = false)
    private String name;

    @Column(length = 1000)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "award_type", nullable = false)
    private AwardType type;

    @Column(name = "monetary_value", precision = 15, scale = 2)
    private BigDecimal monetaryValue;

    @Column(nullable = false)
    private String currency;

    @Column(name = "points_value", nullable = false)
    private Integer pointsValue;

    @Column(nullable = false)
    private String category;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "user_name")
    private String userName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AwardStatus status;

    @Column(name = "awarded_at", nullable = false)
    private LocalDateTime awardedAt;

    @Column(name = "expires_at")
    private LocalDateTime expiresAt;

    @Column(name = "claimed_at")
    private LocalDateTime claimedAt;

    @Column(name = "awarded_by")
    private String awardedBy;

    @Column(name = "claimed_by")
    private String claimedBy;

    @ElementCollection
    @CollectionTable(name = "award_tags", joinColumns = @JoinColumn(name = "award_id"))
    @Column(name = "tag")
    @Builder.Default
    private List<String> tags = new ArrayList<>();

    @Column(name = "image_url")
    private String imageUrl;

    @Column(name = "terms_and_conditions", length = 2000)
    private String termsAndConditions;

    @Column(name = "claim_code")
    private String claimCode;

    @Column(name = "max_claims")
    private Integer maxClaims;

    @Column(name = "current_claims")
    @Builder.Default
    private Integer currentClaims = 0;

    @PrePersist
    protected void onCreate() {
        if (status == null) status = AwardStatus.ACTIVE;
        if (awardedAt == null) awardedAt = LocalDateTime.now();
        if (currentClaims == null) currentClaims = 0;
        if (claimCode == null) claimCode = generateClaimCode();
    }

    private String generateClaimCode() {
        return "AWARD-" + System.currentTimeMillis() + "-" + (int)(Math.random() * 1000);
    }

    public boolean isExpired() {
        return expiresAt != null && LocalDateTime.now().isAfter(expiresAt);
    }

    public boolean isClaimable() {
        return status == AwardStatus.ACTIVE
                && !isExpired()
                && (maxClaims == null || currentClaims < maxClaims);
    }

    public void claim(String claimedByUser) {
        this.status = AwardStatus.CLAIMED;
        this.claimedAt = LocalDateTime.now();
        this.claimedBy = claimedByUser;
        this.currentClaims++;
    }

    public enum AwardType {
        MONETARY, POINTS, PHYSICAL_ITEM, DIGITAL_ITEM, RECOGNITION, CERTIFICATE
    }

    public enum AwardStatus {
        ACTIVE, CLAIMED, EXPIRED, CANCELLED, PENDING
    }
}