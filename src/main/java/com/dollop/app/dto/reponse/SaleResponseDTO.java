package com.dollop.app.dto.reponse;

import java.time.LocalDateTime;

import lombok.Data;

@Data
public class SaleResponseDTO {
    private Long id;
    private Long dealId;
    private String dealTitle;
    private Double saleAmount;
    private String paymentStatus;
    private String invoiceNumber;
    private LocalDateTime saleDate;
}