package com.dollop.app.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class UpdateCompanyRequestDTO {
    @NotBlank
    private String name;
    private String subscriptionPlan;
    private String status;
}