package com.dollop.app.dto.reponse;


import java.time.LocalDateTime;

import lombok.Data;

@Data
public class AuditLogResponseDTO {
    private Long id;
    private Long userId;
    private Long companyId;
    private String action;
    private String entityName;
    private Long entityId;
    private LocalDateTime timestamp;
}