package com.dollop.app.controller.company;

import com.dollop.app.dto.reponse.TargetResponseDTO;
import com.dollop.app.dto.request.TargetRequestDTO;
import com.dollop.app.service.TargetService;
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
@RequestMapping("/api/company/targets")
@PreAuthorize("hasAnyRole('COMPANY_ADMIN', 'SALES_MANAGER')")
public class TargetController {

    @Autowired private TargetService targetService;

    @PostMapping
    @PreAuthorize("hasAuthority('TARGET_CREATE')")
    public ResponseEntity<TargetResponseDTO> createTarget(@Valid @RequestBody TargetRequestDTO request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(targetService.createTarget(request));
    }

    @GetMapping
    @PreAuthorize("hasAuthority('TARGET_VIEW')")
    public ResponseEntity<Page<TargetResponseDTO>> getAllTargets(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        PageRequest pageable = PageRequest.of(page, size, Sort.by("targetYear", "targetMonth").descending());
        return ResponseEntity.ok(targetService.getAllTargets(pageable));
    }

    @GetMapping("/user/{userId}")
    @PreAuthorize("hasAuthority('TARGET_VIEW')")
    public ResponseEntity<Page<TargetResponseDTO>> getTargetsByUser(
            @PathVariable Long userId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        PageRequest pageable = PageRequest.of(page, size, Sort.by("targetYear", "targetMonth").descending());
        return ResponseEntity.ok(targetService.getTargetsByUser(userId, pageable));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('TARGET_VIEW')")
    public ResponseEntity<TargetResponseDTO> getTargetById(@PathVariable Long id) {
        return ResponseEntity.ok(targetService.getTargetById(id));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('TARGET_UPDATE')")
    public ResponseEntity<TargetResponseDTO> updateTarget(@PathVariable Long id, @Valid @RequestBody TargetRequestDTO request) {
        return ResponseEntity.ok(targetService.updateTarget(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('TARGET_DELETE')")
    public ResponseEntity<Void> deleteTarget(@PathVariable Long id) {
        targetService.deleteTarget(id);
        return ResponseEntity.noContent().build();
    }
}