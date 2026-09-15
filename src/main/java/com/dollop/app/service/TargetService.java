package com.dollop.app.service;


import com.dollop.app.dto.reponse.TargetResponseDTO;
import com.dollop.app.dto.request.TargetRequestDTO;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface TargetService {
    TargetResponseDTO createTarget(TargetRequestDTO request);
    TargetResponseDTO updateTarget(Long id, TargetRequestDTO request);
    void deleteTarget(Long id);
    TargetResponseDTO getTargetById(Long id);
    Page<TargetResponseDTO> getAllTargets(Pageable pageable);
    Page<TargetResponseDTO> getTargetsByUser(Long userId, Pageable pageable);
}