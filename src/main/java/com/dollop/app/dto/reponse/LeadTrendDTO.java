package com.dollop.app.dto.reponse;

import lombok.Data;

@Data
public class LeadTrendDTO {
    private String month;
    private long leads;
    
    public LeadTrendDTO(String month, long leads) {
        this.month = month;
        this.leads = leads;
    }
}