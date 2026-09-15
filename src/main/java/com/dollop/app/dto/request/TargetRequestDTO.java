package com.dollop.app.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

@Data
public class TargetRequestDTO {
    @NotNull
    private Long userId;

    @NotNull @Min(1) @Max(12)
    private Integer targetMonth;

    @NotNull
    private Integer targetYear;

    @NotNull @Positive
    private Double targetAmount;
}