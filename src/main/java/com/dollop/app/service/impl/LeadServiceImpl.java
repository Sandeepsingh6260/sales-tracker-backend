package com.dollop.app.service.impl;

import com.dollop.app.dto.reponse.LeadResponseDTO;
import com.dollop.app.dto.request.LeadRequestDTO;
import com.dollop.app.entity.Lead;
import com.dollop.app.repository.DealRepository;   // ✅ ADD IMPORT
import com.dollop.app.repository.LeadRepository;
import com.dollop.app.repository.UserRepository;
import com.dollop.app.security.JwtTokenProvider;
import com.dollop.app.service.LeadService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import jakarta.servlet.http.HttpServletRequest;

@Service
@Transactional
public class LeadServiceImpl implements LeadService {

    @Autowired private LeadRepository leadRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private JwtTokenProvider jwtTokenProvider;
    @Autowired private DealRepository dealRepository;   // ✅ ADDED

    private Long getCurrentCompanyId() {
        HttpServletRequest request = ((ServletRequestAttributes) RequestContextHolder.getRequestAttributes()).getRequest();
        String token = request.getHeader("Authorization").substring(7);
        return jwtTokenProvider.getCompanyIdFromToken(token);
    }

    private Long getCurrentUserId() {
        HttpServletRequest request = ((ServletRequestAttributes) RequestContextHolder.getRequestAttributes()).getRequest();
        String token = request.getHeader("Authorization").substring(7);
        return jwtTokenProvider.getUserIdFromToken(token);
    }

    @Override
    public LeadResponseDTO createLead(LeadRequestDTO request) {
        Lead lead = new Lead();
        lead.setCompany(userRepository.findById(getCurrentUserId()).get().getCompany());
        lead.setAssignedTo(request.getAssignedToId() != null ? userRepository.findById(request.getAssignedToId()).orElse(null) : null);
        lead.setName(request.getName());
        lead.setEmail(request.getEmail());
        lead.setPhone(request.getPhone());
        lead.setSource(request.getSource());
        lead.setStatus("NEW");
        lead = leadRepository.save(lead);
        return convertToDTO(lead);
    }

    @Override
    public LeadResponseDTO updateLead(Long id, LeadRequestDTO request) {
        Lead lead = leadRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Lead not found"));
        if (!lead.getCompany().getId().equals(getCurrentCompanyId())) {
            throw new RuntimeException("Access denied");
        }
        lead.setName(request.getName());
        lead.setEmail(request.getEmail());
        lead.setPhone(request.getPhone());
        lead.setSource(request.getSource());
        if (request.getAssignedToId() != null) {
            lead.setAssignedTo(userRepository.findById(request.getAssignedToId()).orElse(null));
        }
        lead = leadRepository.save(lead);
        return convertToDTO(lead);
    }

    @Override
    public void deleteLead(Long id) {
        Lead lead = leadRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Lead not found"));
        if (!lead.getCompany().getId().equals(getCurrentCompanyId())) {
            throw new RuntimeException("Access denied");
        }
        leadRepository.delete(lead);
    }

    @Override
    public LeadResponseDTO getLeadById(Long id) {
        Lead lead = leadRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Lead not found"));
        if (!lead.getCompany().getId().equals(getCurrentCompanyId())) {
            throw new RuntimeException("Access denied");
        }
        return convertToDTO(lead);
    }

    @Override
    public Page<LeadResponseDTO> getAllLeads(Pageable pageable) {
        return leadRepository.findByCompanyId(getCurrentCompanyId(), pageable)
                .map(this::convertToDTO);
    }

    @Override
    public Page<LeadResponseDTO> getLeadsAssignedToMe(Pageable pageable) {
        return leadRepository.findByAssignedToId(getCurrentUserId(), pageable)
                .map(this::convertToDTO);
    }

    @Override
    public LeadResponseDTO changeLeadStatus(Long id, String status) {
        Lead lead = leadRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Lead not found"));
        if (!lead.getCompany().getId().equals(getCurrentCompanyId())) {
            throw new RuntimeException("Access denied");
        }
        lead.setStatus(status);
        lead = leadRepository.save(lead);
        return convertToDTO(lead);
    }

    private LeadResponseDTO convertToDTO(Lead lead) {
        LeadResponseDTO dto = new LeadResponseDTO();
        dto.setId(lead.getId());
        dto.setName(lead.getName());
        dto.setEmail(lead.getEmail());
        dto.setPhone(lead.getPhone());
        dto.setSource(lead.getSource());
        dto.setStatus(lead.getStatus());
        dto.setAssignedToId(lead.getAssignedTo() != null ? lead.getAssignedTo().getId() : null);
        dto.setAssignedToName(lead.getAssignedTo() != null ? lead.getAssignedTo().getName() : null);
        dto.setHasDeal(dealRepository.existsByLeadId(lead.getId()));
        dto.setCreatedAt(lead.getCreatedAt());
        return dto;
    }
}