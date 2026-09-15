package com.dollop.app.dto.reponse;

import java.time.LocalDateTime;

import lombok.Data;

@Data
public class TargetResponseDTO {
    private Long id;
    private Long userId;
    private String userName;
    private Integer targetMonth;
    private Integer targetYear;
    private Double targetAmount;
    private LocalDateTime createdAt;
}
