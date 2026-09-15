package com.dollop.app.dto.reponse;

import lombok.Data;

@Data
public class FunnelStageDTO {
    private String stage;
    private long count;
    
    public FunnelStageDTO(String stage, long count) {
        this.stage = stage;
        this.count = count;
    }
}