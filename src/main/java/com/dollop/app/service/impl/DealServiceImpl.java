package com.dollop.app.service.impl;

import com.dollop.app.dto.reponse.DealResponseDTO;
import com.dollop.app.dto.request.DealRequestDTO;
import com.dollop.app.entity.Deal;
import com.dollop.app.entity.Lead;
import com.dollop.app.entity.User;
import com.dollop.app.repository.DealRepository;
import com.dollop.app.repository.LeadRepository;
import com.dollop.app.repository.UserRepository;
import com.dollop.app.security.JwtTokenProvider;
import com.dollop.app.service.DealService;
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
public class DealServiceImpl implements DealService {

    @Autowired private DealRepository dealRepository;
    @Autowired private LeadRepository leadRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private JwtTokenProvider jwtTokenProvider;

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
    public DealResponseDTO createDeal(DealRequestDTO request) {
        Long companyId = getCurrentCompanyId();
        Deal deal = new Deal();
        deal.setCompany(userRepository.findById(getCurrentUserId()).get().getCompany());

        if (request.getLeadId() != null) {
            Lead lead = leadRepository.findById(request.getLeadId())
                    .orElseThrow(() -> new RuntimeException("Lead not found"));
            if (!lead.getCompany().getId().equals(companyId)) {
                throw new RuntimeException("Access denied: lead does not belong to your company");
            }
            deal.setLead(lead);
        }

        User assignedTo = userRepository.findById(request.getAssignedToId())
                .orElseThrow(() -> new RuntimeException("Assigned user not found"));
        if (!assignedTo.getCompany().getId().equals(companyId)) {
            throw new RuntimeException("Assigned user does not belong to your company");
        }
        deal.setAssignedTo(assignedTo);
        deal.setDealStage(request.getDealStage() != null ? request.getDealStage() : "PROPOSAL");
        deal.setExpectedAmount(request.getExpectedAmount());
        deal.setClosingDate(request.getClosingDate());

        deal = dealRepository.save(deal);
        return convertToDTO(deal);
    }

    @Override
    public DealResponseDTO updateDeal(Long id, DealRequestDTO request) {
        Deal deal = dealRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Deal not found"));
        if (!deal.getCompany().getId().equals(getCurrentCompanyId())) {
            throw new RuntimeException("Access denied");
        }
        if (request.getLeadId() != null) {
            Lead lead = leadRepository.findById(request.getLeadId())
                    .orElseThrow(() -> new RuntimeException("Lead not found"));
            if (!lead.getCompany().getId().equals(deal.getCompany().getId())) {
                throw new RuntimeException("Lead does not belong to the same company");
            }
            deal.setLead(lead);
        }
        if (request.getAssignedToId() != null) {
            User assignedTo = userRepository.findById(request.getAssignedToId())
                    .orElseThrow(() -> new RuntimeException("User not found"));
            if (!assignedTo.getCompany().getId().equals(deal.getCompany().getId())) {
                throw new RuntimeException("User does not belong to your company");
            }
            deal.setAssignedTo(assignedTo);
        }
        if (request.getExpectedAmount() != null) deal.setExpectedAmount(request.getExpectedAmount());
        if (request.getClosingDate() != null) deal.setClosingDate(request.getClosingDate());
        if (request.getDealStage() != null) deal.setDealStage(request.getDealStage());

        deal = dealRepository.save(deal);
        return convertToDTO(deal);
    }

    @Override
    public void deleteDeal(Long id) {
        Deal deal = dealRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Deal not found"));
        if (!deal.getCompany().getId().equals(getCurrentCompanyId())) {
            throw new RuntimeException("Access denied");
        }
        dealRepository.delete(deal);
    }

    @Override
    public DealResponseDTO getDealById(Long id) {
        Deal deal = dealRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Deal not found"));
        if (!deal.getCompany().getId().equals(getCurrentCompanyId())) {
            throw new RuntimeException("Access denied");
        }
        return convertToDTO(deal);
    }

    @Override
    public Page<DealResponseDTO> getAllDeals(Pageable pageable) {
        return dealRepository.findByCompanyId(getCurrentCompanyId(), pageable)
                .map(this::convertToDTO);
    }

    @Override
    public Page<DealResponseDTO> getDealsAssignedToMe(Pageable pageable) {
        return dealRepository.findByAssignedToId(getCurrentUserId(), pageable)
                .map(this::convertToDTO);
    }

    @Override
    public DealResponseDTO changeDealStage(Long id, String stage) {
        Deal deal = dealRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Deal not found"));
        if (!deal.getCompany().getId().equals(getCurrentCompanyId())) {
            throw new RuntimeException("Access denied");
        }
        deal.setDealStage(stage);
        deal = dealRepository.save(deal);
        return convertToDTO(deal);
    }

    private DealResponseDTO convertToDTO(Deal deal) {
        DealResponseDTO dto = new DealResponseDTO();
        dto.setId(deal.getId());
        dto.setLeadId(deal.getLead() != null ? deal.getLead().getId() : null);
        dto.setLeadName(deal.getLead() != null ? deal.getLead().getName() : null);
        dto.setAssignedToId(deal.getAssignedTo() != null ? deal.getAssignedTo().getId() : null);
        dto.setAssignedToName(deal.getAssignedTo() != null ? deal.getAssignedTo().getName() : null);
        dto.setDealStage(deal.getDealStage());
        dto.setExpectedAmount(deal.getExpectedAmount());
        dto.setClosingDate(deal.getClosingDate());
        dto.setCreatedAt(deal.getCreatedAt());
        return dto;
    }
}