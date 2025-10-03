package com.award.common.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AwardDto {

    private Long id;

    @NotBlank(message = "Award name is required")
    @Size(min = 3, max = 100, message = "Award name must be between 3 and 100 characters")
    private String name;

    @Size(max = 1000, message = "Description cannot exceed 1000 characters")
    private String description;

    @NotNull(message = "Award type is required")
    private AwardType type;

    @NotNull(message = "Monetary value is required")
    private BigDecimal monetaryValue;

    private String currency;

    @NotNull(message = "Points value is required")
    private Integer pointsValue;

    private String category;

    @NotNull(message = "User ID is required")
    private Long userId;

    private String userName;

    private AwardStatus status;

    private LocalDateTime awardedAt;

    private LocalDateTime expiresAt;

    private LocalDateTime claimedAt;

    private String awardedBy;

    private String claimedBy;

    private List<String> tags;

    private String imageUrl;

    private String termsAndConditions;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    public enum AwardType {
        MONETARY, POINTS, PHYSICAL_ITEM, DIGITAL_ITEM, RECOGNITION
    }

    public enum AwardStatus {
        ACTIVE, CLAIMED, EXPIRED, CANCELLED, PENDING
    }
}