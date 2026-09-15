package com.dollop.app.dto.reponse;

import lombok.Data;

@Data
public class SalesByCompanyDTO {
    private String name;
    private double sales;
    
    public SalesByCompanyDTO(String name, double sales) {
        this.name = name;
        this.sales = sales;
    }
}