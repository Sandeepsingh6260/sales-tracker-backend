package com.dollop.app.service.impl;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import com.dollop.app.dto.reponse.AuditLogResponseDTO;
import com.dollop.app.entity.AuditLog;
import com.dollop.app.repository.AuditLogRepository;
import com.dollop.app.service.AuditLogService;

@Service
public class AuditLogServiceImpl implements AuditLogService {

    @Autowired private AuditLogRepository auditLogRepository;

    @Override
    public void log(Long userId, Long companyId, String action, String entityName, Long entityId) {
        AuditLog log = new AuditLog();
        log.setUserId(userId != null ? userId : 0L);
        log.setCompanyId(companyId);
        log.setAction(action);
        log.setEntityName(entityName);
        log.setEntityId(entityId);
        auditLogRepository.save(log);
    }

    @Override
    public Page<AuditLogResponseDTO> getAllLogs(Pageable pageable) {
        return auditLogRepository.findAll(pageable).map(this::convertToDTO);
    }

    private AuditLogResponseDTO convertToDTO(AuditLog log) {
        AuditLogResponseDTO dto = new AuditLogResponseDTO();
        dto.setId(log.getId());
        dto.setUserId(log.getUserId());
        dto.setCompanyId(log.getCompanyId());
        dto.setAction(log.getAction());
        dto.setEntityName(log.getEntityName());
        dto.setEntityId(log.getEntityId());
        dto.setTimestamp(log.getTimestamp());
        return dto;
    }
}