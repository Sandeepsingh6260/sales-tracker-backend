package com.dollop.app.service;

import com.dollop.app.dto.reponse.DealResponseDTO;
import com.dollop.app.dto.request.DealRequestDTO;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface DealService {
    DealResponseDTO createDeal(DealRequestDTO request);
    DealResponseDTO updateDeal(Long id, DealRequestDTO request);
    void deleteDeal(Long id);
    DealResponseDTO getDealById(Long id);
    Page<DealResponseDTO> getAllDeals(Pageable pageable);
    Page<DealResponseDTO> getDealsAssignedToMe(Pageable pageable);
    DealResponseDTO changeDealStage(Long id, String stage);
}