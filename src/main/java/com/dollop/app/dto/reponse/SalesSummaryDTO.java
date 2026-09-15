package com.dollop.app.dto.reponse;


import lombok.Data;
import java.time.LocalDate;

@Data
public class SalesSummaryDTO {
    private LocalDate periodStart;
    private LocalDate periodEnd;
    private Long totalDeals;
    private Double totalRevenue;
    private Long totalLeads;
    private Double conversionRate;
}