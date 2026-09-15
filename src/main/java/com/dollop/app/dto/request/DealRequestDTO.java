package com.dollop.app.dto.request;


import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;
import java.time.LocalDateTime;

@Data
public class DealRequestDTO {
    private Long leadId;               // optional – can create deal from lead
    @NotNull
    private Long assignedToId;
    private String dealStage;          // PROPOSAL, NEGOTIATION, CLOSED_WON, CLOSED_LOST
    @Positive
    private Double expectedAmount;
    private LocalDateTime closingDate;
}