package com.dollop.app.service.impl;

import com.dollop.app.dto.reponse.TargetResponseDTO;
import com.dollop.app.dto.request.TargetRequestDTO;
import com.dollop.app.entity.Company;
import com.dollop.app.entity.Target;
import com.dollop.app.entity.User;
import com.dollop.app.repository.CompanyRepository;
import com.dollop.app.repository.TargetRepository;
import com.dollop.app.repository.UserRepository;
import com.dollop.app.security.JwtTokenProvider;
import com.dollop.app.service.TargetService;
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
public class TargetServiceImpl implements TargetService {

    @Autowired private TargetRepository targetRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private CompanyRepository companyRepository;
    @Autowired private JwtTokenProvider jwtTokenProvider;

    private Long getCurrentCompanyId() {
        HttpServletRequest request = ((ServletRequestAttributes) RequestContextHolder.getRequestAttributes()).getRequest();
        String token = request.getHeader("Authorization").substring(7);
        return jwtTokenProvider.getCompanyIdFromToken(token);
    }

    @Override
    public TargetResponseDTO createTarget(TargetRequestDTO request) {
        Long companyId = getCurrentCompanyId();
        Company company = companyRepository.findById(companyId)
                .orElseThrow(() -> new RuntimeException("Company not found"));
        User user = userRepository.findById(request.getUserId())
                .orElseThrow(() -> new RuntimeException("User not found"));
        if (!user.getCompany().getId().equals(companyId)) {
            throw new RuntimeException("User does not belong to your company");
        }
        // Check if target already exists for same user/month/year
        if (targetRepository.findByUserIdAndTargetMonthAndTargetYear(request.getUserId(), request.getTargetMonth(), request.getTargetYear()).isPresent()) {
            throw new RuntimeException("Target already exists for this user and month/year");
        }
        Target target = new Target();
        target.setCompany(company);
        target.setUser(user);
        target.setTargetMonth(request.getTargetMonth());
        target.setTargetYear(request.getTargetYear());
        target.setTargetAmount(request.getTargetAmount());
        target = targetRepository.save(target);
        return convertToDTO(target);
    }

    @Override
    public TargetResponseDTO updateTarget(Long id, TargetRequestDTO request) {
        Target target = targetRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Target not found"));
        if (!target.getCompany().getId().equals(getCurrentCompanyId())) {
            throw new RuntimeException("Access denied");
        }
        target.setTargetAmount(request.getTargetAmount());
        target = targetRepository.save(target);
        return convertToDTO(target);
    }

    @Override
    public void deleteTarget(Long id) {
        Target target = targetRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Target not found"));
        if (!target.getCompany().getId().equals(getCurrentCompanyId())) {
            throw new RuntimeException("Access denied");
        }
        targetRepository.delete(target);
    }

    @Override
    public TargetResponseDTO getTargetById(Long id) {
        Target target = targetRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Target not found"));
        if (!target.getCompany().getId().equals(getCurrentCompanyId())) {
            throw new RuntimeException("Access denied");
        }
        return convertToDTO(target);
    }

    @Override
    public Page<TargetResponseDTO> getAllTargets(Pageable pageable) {
        return targetRepository.findByCompanyId(getCurrentCompanyId(), pageable)
                .map(this::convertToDTO);
    }

    @Override
    public Page<TargetResponseDTO> getTargetsByUser(Long userId, Pageable pageable) {
        Long companyId = getCurrentCompanyId();
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));
        if (!user.getCompany().getId().equals(companyId)) {
            throw new RuntimeException("Access denied");
        }
        return targetRepository.findByUserId(userId, pageable)
                .map(this::convertToDTO);
    }

    private TargetResponseDTO convertToDTO(Target target) {
        TargetResponseDTO dto = new TargetResponseDTO();
        dto.setId(target.getId());
        dto.setUserId(target.getUser().getId());
        dto.setUserName(target.getUser().getName());
        dto.setTargetMonth(target.getTargetMonth());
        dto.setTargetYear(target.getTargetYear());
        dto.setTargetAmount(target.getTargetAmount());
        dto.setCreatedAt(target.getCreatedAt());
        return dto;
    }
}