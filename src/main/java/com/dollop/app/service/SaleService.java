package com.dollop.app.service;

import com.dollop.app.dto.reponse.SaleResponseDTO;
import com.dollop.app.dto.request.SaleRequestDTO;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface SaleService {
    SaleResponseDTO createSale(SaleRequestDTO request);
    SaleResponseDTO updateSale(Long id, SaleRequestDTO request);
    void deleteSale(Long id);
    SaleResponseDTO getSaleById(Long id);
    Page<SaleResponseDTO> getAllSales(Pageable pageable);
    Page<SaleResponseDTO> getSalesAssignedToMe(Pageable pageable);
}