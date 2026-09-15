package com.dollop.app.dto.reponse;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class LeadResponseDTO {
	private Long id;
    private String name;
    private String email;
    private String phone;
    private String source;
    private String status;
    private Long assignedToId;
    private String assignedToName;
    private Boolean hasDeal; 
    private LocalDateTime createdAt;
}

