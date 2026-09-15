package com.dollop.app.controller.company;

import java.time.LocalDate;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.dollop.app.dto.reponse.SaleResponseDTO;
import com.dollop.app.dto.request.SaleRequestDTO;
import com.dollop.app.repository.DealRepository;
import com.dollop.app.repository.SaleRepository;
import com.dollop.app.service.SaleService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/company/sales")
@PreAuthorize("hasAnyRole('COMPANY_ADMIN', 'SALES_MANAGER', 'SALES_EXECUTIVE')")
public class SaleController {

    @Autowired private SaleService saleService;
    @Autowired private SaleRepository saleRepository;   // ✅ Inject repository

    @Autowired private DealRepository dealRepository;   // ✅ inject
    @PostMapping
    @PreAuthorize("hasAuthority('SALE_CREATE')")
    public ResponseEntity<SaleResponseDTO> createSale(@Valid @RequestBody SaleRequestDTO request) {
        // 1. Check if sale already exists for this deal
        if (saleRepository.existsByDealId(request.getDealId())) {
            throw new RuntimeException("Sale already recorded for this deal.");
        }
        // 2. Fetch the deal
        var deal = dealRepository.findById(request.getDealId())
                .orElseThrow(() -> new RuntimeException("Deal not found"));
        // 3. Only allow sale if deal stage is CLOSED_WON
        if (!"CLOSED_WON".equals(deal.getDealStage())) {
            throw new RuntimeException("Sale can only be created for deals with stage CLOSED_WON.");
        }
        // 4. Sale date must not be in the past
        if (request.getSaleDate().isBefore(LocalDate.now())) {
            throw new RuntimeException("Sale date cannot be in the past.");
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(saleService.createSale(request));
    }



    @GetMapping
    @PreAuthorize("hasAuthority('SALE_VIEW')")
    public ResponseEntity<Page<SaleResponseDTO>> getAllSales(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        PageRequest pageable = PageRequest.of(page, size, Sort.by("saleDate").descending());
        return ResponseEntity.ok(saleService.getAllSales(pageable));
    }

    @GetMapping("/assigned-to-me")
    @PreAuthorize("hasAuthority('SALE_VIEW')")
    public ResponseEntity<Page<SaleResponseDTO>> getSalesAssignedToMe(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        PageRequest pageable = PageRequest.of(page, size, Sort.by("saleDate").descending());
        return ResponseEntity.ok(saleService.getSalesAssignedToMe(pageable));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('SALE_VIEW')")
    public ResponseEntity<SaleResponseDTO> getSaleById(@PathVariable Long id) {
        return ResponseEntity.ok(saleService.getSaleById(id));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('SALE_UPDATE')")
    public ResponseEntity<SaleResponseDTO> updateSale(@PathVariable Long id, @Valid @RequestBody SaleRequestDTO request) {
        return ResponseEntity.ok(saleService.updateSale(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('SALE_DELETE')")
    public ResponseEntity<Void> deleteSale(@PathVariable Long id) {
        saleService.deleteSale(id);
        return ResponseEntity.noContent().build();
    }
}