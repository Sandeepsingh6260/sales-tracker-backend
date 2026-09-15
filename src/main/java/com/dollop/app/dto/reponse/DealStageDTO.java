package com.dollop.app.dto.reponse;

import lombok.Data;

@Data
public class DealStageDTO {
    private String name;
    private long value;
    
    public DealStageDTO(String name, long value) {
        this.name = name;
        this.value = value;
    }
}