package com.dollop.app.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.dollop.app.dto.reponse.AuditLogResponseDTO;

public interface AuditLogService {
    void log(Long userId, Long companyId, String action, String entityName, Long entityId);
    Page<AuditLogResponseDTO> getAllLogs(Pageable pageable);
}