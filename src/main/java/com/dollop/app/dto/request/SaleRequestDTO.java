package com.dollop.app.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;
import java.time.LocalDate;

@Data
public class SaleRequestDTO {
    @NotNull
    private Long dealId;

    @NotNull @Positive
    private Double saleAmount;

    private String paymentStatus;  // PENDING, PAID

    private String invoiceNumber;

    @NotNull
    private LocalDate saleDate;   // ✅ added: required, must be present
}