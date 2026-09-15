package com.dollop.app.dto.reponse;

import lombok.Data;

@Data
public class UserPerformanceDTO {
    private Long userId;
    private String userName;
    private String companyName;
    private Long leadsCreated;
    private Long dealsWon;
    private Double totalSalesAmount;
    private Double achievementPercentage;
}