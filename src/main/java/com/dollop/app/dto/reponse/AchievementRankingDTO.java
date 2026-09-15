package com.dollop.app.dto.reponse;

import lombok.Data;

@Data
public class AchievementRankingDTO {
    private Integer rank;
    private Long userId;
    private String userName;
    private String companyName;
    private Double targetAmount;
    private Double achievedAmount;
    private Double achievementPercentage;
}