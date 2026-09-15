package com.dollop.app.dto.reponse;


import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ConversionRateDTO {
    private String stage;
    private Long count;
    private Double percentage;
}