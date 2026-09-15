package com.dollop.app.dto.reponse;


import lombok.Data;

@Data
public class UserProgressResponseDTO {
	 private Long userId;
	    private String userName;
	    private Long leadsCreated;
	    private Long leadsConvertedToDeals;
	    private Long dealsWon;
	    private Double totalSalesAmount;
	    private Double targetAmount;
	    private Double achievementPercentage;
}