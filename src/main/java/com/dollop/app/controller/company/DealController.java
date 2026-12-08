package com.dollop.app.controller.company;

import com.dollop.app.dto.reponse.DealResponseDTO;
import com.dollop.app.dto.request.DealRequestDTO;
import com.dollop.app.repository.DealRepository;
import com.dollop.app.repository.LeadRepository;
import com.dollop.app.service.DealService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/company/deals")
@PreAuthorize("hasAnyRole('COMPANY_ADMIN', 'SALES_MANAGER', 'SALES_EXECUTIVE')")
public class DealController {

    @Autowired
    private DealService dealService;
    @Autowired
    private DealRepository dealRepository;
    @Autowired
    private LeadRepository leadRepository;
    @Autowired
    private com.dollop.app.repository.UserRepository userRepository;
    
    
    @PostMapping
    @PreAuthorize("hasAuthority('DEAL_CREATE')")
    public ResponseEntity<DealResponseDTO> createDeal(@Valid @RequestBody DealRequestDTO request) {
        var lead = leadRepository.findById(request.getLeadId())
                .orElseThrow(() -> new RuntimeException("Lead not found"));
        
        if (!"QUALIFIED".equals(lead.getStatus())) {
            throw new RuntimeException("Only qualified leads can be converted to a deal.");
        }
        
        if (dealRepository.existsByLeadId(request.getLeadId())) {
            throw new RuntimeException("This lead has already been converted to a deal.");
        }
        
        if (lead.getAssignedTo() != null) {
            request.setAssignedToId(lead.getAssignedTo().getId());
        } else if (request.getAssignedToId() == null) {
            org.springframework.security.core.Authentication auth = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
            if (auth != null) {
                userRepository.findByEmail(auth.getName()).ifPresent(u -> request.setAssignedToId(u.getId()));
            }
        }
        
        return ResponseEntity.status(HttpStatus.CREATED).body(dealService.createDeal(request));
    }

    @GetMapping
    @PreAuthorize("hasAuthority('DEAL_VIEW')")
    public ResponseEntity<Page<DealResponseDTO>> getAllDeals(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        PageRequest pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        return ResponseEntity.ok(dealService.getAllDeals(pageable));
    }

    @GetMapping("/assigned-to-me")
    @PreAuthorize("hasAuthority('DEAL_VIEW')")
    public ResponseEntity<Page<DealResponseDTO>> getDealsAssignedToMe(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        PageRequest pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        return ResponseEntity.ok(dealService.getDealsAssignedToMe(pageable));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('DEAL_VIEW')")
    public ResponseEntity<DealResponseDTO> getDealById(@PathVariable Long id) {
        return ResponseEntity.ok(dealService.getDealById(id));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('DEAL_UPDATE')")
    public ResponseEntity<DealResponseDTO> updateDeal(@PathVariable Long id, @Valid @RequestBody DealRequestDTO request) {
        return ResponseEntity.ok(dealService.updateDeal(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('DEAL_DELETE')")
    public ResponseEntity<Void> deleteDeal(@PathVariable Long id) {
        dealService.deleteDeal(id);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/stage")
    @PreAuthorize("hasAuthority('DEAL_UPDATE')")
    public ResponseEntity<DealResponseDTO> changeDealStage(@PathVariable Long id, @RequestParam String stage) {
        
        var optionalDeal = dealRepository.findById(id);
        if (optionalDeal.isPresent()) {
            String currentStage = optionalDeal.get().getDealStage();
            if ("CLOSED_WON".equals(currentStage) || "CLOSED_LOST".equals(currentStage)) {
                throw new RuntimeException("Cannot change stage of a closed deal.");
            }
        }
        return ResponseEntity.ok(dealService.changeDealStage(id, stage));
    }
}