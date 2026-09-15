package com.dollop.app.dto.reponse;

import lombok.Data;

@Data
public class MonthlySalesDTO {
    private String month;
    private double sales;
    
    public MonthlySalesDTO(String month, double sales) {
        this.month = month;
        this.sales = sales;
    }
}
