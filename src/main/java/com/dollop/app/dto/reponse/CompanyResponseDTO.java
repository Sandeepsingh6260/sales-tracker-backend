package com.dollop.app.dto.reponse;


import java.time.LocalDateTime;

import lombok.Data;

@Data
public class CompanyResponseDTO {
    private Long id;
    private String name;
    private String subscriptionPlan;
    private String status;
    private LocalDateTime createdAt;
}