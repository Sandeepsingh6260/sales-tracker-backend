package com.dollop.app.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class LeadRequestDTO {
	  @NotBlank private String name;
	    private String email;
	    private String phone;
	    private String source;
	    private Long assignedToId;
}