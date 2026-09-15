package com.dollop.app.dto.reponse;

import java.time.LocalDateTime;

import lombok.Data;

@Data
public class DealResponseDTO {
	    private Long id;
	    private Long leadId;
	    private String leadName;
	    private Long assignedToId;
	    private String assignedToName;
	    private String dealStage;
	    private Double expectedAmount;
	    private LocalDateTime closingDate;
	    private LocalDateTime createdAt;
}
