package com.dollop.app.service;


import com.dollop.app.dto.reponse.LeadResponseDTO;
import com.dollop.app.dto.request.LeadRequestDTO;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface LeadService {
    LeadResponseDTO createLead(LeadRequestDTO request);
    LeadResponseDTO updateLead(Long id, LeadRequestDTO request);
    void deleteLead(Long id);
    LeadResponseDTO getLeadById(Long id);
    Page<LeadResponseDTO> getAllLeads(Pageable pageable);
    Page<LeadResponseDTO> getLeadsAssignedToMe(Pageable pageable);
    LeadResponseDTO changeLeadStatus(Long id, String status);
}