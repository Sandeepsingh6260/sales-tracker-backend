package com.dollop.app.controller;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.dollop.app.dto.reponse.AchievementRankingDTO;
import com.dollop.app.dto.reponse.AuditLogResponseDTO;
import com.dollop.app.dto.reponse.CompanyResponseDTO;
import com.dollop.app.dto.reponse.DealStageDTO;
import com.dollop.app.dto.reponse.FunnelStageDTO;
import com.dollop.app.dto.reponse.LeadTrendDTO;
import com.dollop.app.dto.reponse.MonthlySalesDTO;
import com.dollop.app.dto.reponse.SalesByCompanyDTO;
import com.dollop.app.dto.reponse.UserPerformanceDTO;
import com.dollop.app.dto.reponse.UserResponseDTO;
import com.dollop.app.dto.request.CreateCompanyRequestDTO;
import com.dollop.app.dto.request.CreateUserRequestDTO;
import com.dollop.app.dto.request.UpdateCompanyRequestDTO;
import com.dollop.app.dto.request.UpdateProfileRequest;
import com.dollop.app.entity.Role;
import com.dollop.app.entity.User;
import com.dollop.app.repository.CompanyRepository;
import com.dollop.app.repository.DealRepository;
import com.dollop.app.repository.LeadRepository;
import com.dollop.app.repository.SaleRepository;
import com.dollop.app.repository.UserRepository;
import com.dollop.app.service.AnalyticsService;
import com.dollop.app.service.AuditLogService;
import com.dollop.app.service.CompanyService;
import com.dollop.app.service.UserManagementService;   // ✅ Use UserManagementService
import com.dollop.app.service.UserService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/super-admin")
@PreAuthorize("hasRole('SUPER_ADMIN')")
public class SuperAdminController {

    @Autowired private CompanyService companyService;
    @Autowired private AuditLogService auditLogService;
    @Autowired private SimpMessagingTemplate messagingTemplate;
    @Autowired private CompanyRepository companyRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private UserService userService;   
    @Autowired private AnalyticsService analyticsService;
    @Autowired private UserManagementService userManagementService;
    @Autowired private LeadRepository leadRepository;
    @Autowired private DealRepository dealRepository;
    @Autowired private SaleRepository saleRepository;
    
    
    
    /// =============== Grapgh Manageemnt ==============

    
    
		@GetMapping("/analytics/lead-trend")
		public List<LeadTrendDTO> getLeadTrend() { return analyticsService.getMonthlyLeadTrend(); }
		
		@GetMapping("/analytics/deal-stages")
		public List<DealStageDTO> getDealStages() { return analyticsService.getDealStageDistribution(); }
		
		@GetMapping("/analytics/monthly-sales")
		public List<MonthlySalesDTO> getMonthlySales() { return analyticsService.getMonthlySalesRevenue(); }
		
		@GetMapping("/analytics/sales-by-company")
		public List<SalesByCompanyDTO> getSalesByCompany() { return analyticsService.getSalesByCompany(); }
		
		@GetMapping("/analytics/lead-funnel")
		public List<FunnelStageDTO> getLeadFunnel() { return analyticsService.getLeadConversionFunnel(); }
		    
    
    // ==================== USER MANAGEMENT ENDPOINTS (FIXED) ====================

    @PostMapping("/users")
    public ResponseEntity<UserResponseDTO> createUser(@Valid @RequestBody CreateUserRequestDTO request) {
       
        var userEntity = userManagementService.createUser(request);
        UserResponseDTO dto = convertToUserResponseDTO(userEntity);
        return ResponseEntity.status(HttpStatus.CREATED).body(dto);
    }

    
    @GetMapping("/users")
    public ResponseEntity<Page<UserResponseDTO>> getAllUsers(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        return ResponseEntity.ok(userService.getAllUsers(pageable));
    }

    
    @GetMapping("/users/{id}")
    public ResponseEntity<UserResponseDTO> getUserById(@PathVariable Long id) {
        return ResponseEntity.ok(userService.getUserById(id));
    }

    @PutMapping("/users/{id}")
    public ResponseEntity<UserResponseDTO> updateUser(@PathVariable Long id, @Valid @RequestBody UpdateProfileRequest request) {
        userManagementService.updateUserProfile(id, request);   // returns User entity
        // fetch updated user via service
        UserResponseDTO updated = userService.getUserById(id);
        return ResponseEntity.ok(updated);
    }

    @DeleteMapping("/users/{id}")
    public ResponseEntity<Void> deleteUser(@PathVariable Long id) {
        userManagementService.deleteUser(id);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/users/{id}/status")
    public ResponseEntity<UserResponseDTO> toggleUserStatus(@PathVariable Long id) {
        return ResponseEntity.ok(userManagementService.toggleUserStatus(id));
    }

    
    // ==================== COMPANY MANAGEMENT ENDPOINTS (unchanged) ====================

    
    @PostMapping("/companies")
    public ResponseEntity<CompanyResponseDTO> createCompany(@Valid @RequestBody CreateCompanyRequestDTO request) {
        CompanyResponseDTO company = companyService.createCompany(request);
        messagingTemplate.convertAndSend("/topic/companies", company);
        return ResponseEntity.status(HttpStatus.CREATED).body(company);
    }

    
    @GetMapping("/companies")
    public ResponseEntity<Page<CompanyResponseDTO>> getAllCompanies(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        return ResponseEntity.ok(companyService.getAllCompanies(pageable));
    }

    
    @PostMapping("/companies/{companyId}/admin")
    public ResponseEntity<UserResponseDTO> createCompanyAdmin(
            @PathVariable Long companyId,
            @Valid @RequestBody CreateUserRequestDTO request) {
        UserResponseDTO admin = companyService.createCompanyAdmin(companyId, request);
        messagingTemplate.convertAndSend("/topic/company/" + companyId + "/admin", admin);
        return ResponseEntity.status(HttpStatus.CREATED).body(admin);
    }

    
    @PutMapping("/companies/{id}")
    public ResponseEntity<CompanyResponseDTO> updateCompany(@PathVariable Long id, @Valid @RequestBody UpdateCompanyRequestDTO request) {
        return ResponseEntity.ok(companyService.updateCompany(id, request));
    }

    
    @DeleteMapping("/companies/{id}")
    public ResponseEntity<Void> deleteCompany(@PathVariable Long id) {
        companyService.deleteCompany(id);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/companies/{id}/status")
    public ResponseEntity<CompanyResponseDTO> toggleCompanyStatus(@PathVariable Long id) {
        return ResponseEntity.ok(companyService.toggleStatus(id));
    }

    // ==================== AUDIT & STATS ENDPOINTS ====================

    @GetMapping("/audit-logs")
    public ResponseEntity<Page<AuditLogResponseDTO>> getAllAuditLogs(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("timestamp").descending());
        return ResponseEntity.ok(auditLogService.getAllLogs(pageable));
    }

    @GetMapping("/stats")
    public ResponseEntity<Map<String, Object>> getStats() {
        Map<String, Object> stats = new HashMap<>();
        stats.put("totalCompanies", companyRepository.count());
        stats.put("totalUsers", userRepository.count()); // or countExcludingSuperAdmin if needed
        stats.put("activeSubscriptions", companyRepository.countByStatus("ACTIVE"));
        
        // ✅ Add global aggregates
        stats.put("totalLeads", leadRepository.count());
        stats.put("totalDeals", dealRepository.count());
        stats.put("totalSales", saleRepository.sumAllSaleAmount());
        
        return ResponseEntity.ok(stats);
    }

    // ==================== HELPER ====================
    private UserResponseDTO convertToUserResponseDTO(User user) {
        UserResponseDTO dto = new UserResponseDTO();
        dto.setId(user.getId());
        dto.setName(user.getName());
        dto.setEmail(user.getEmail());
        dto.setPhone(user.getPhone());
        dto.setStatus(user.getStatus());
        if (user.getCompany() != null) {
            dto.setCompanyId(user.getCompany().getId());
            dto.setCompanyName(user.getCompany().getName());
        }
        dto.setCreatedAt(user.getCreatedAt());
        dto.setRoles(user.getRoles().stream().map(Role::getRoleName).collect(Collectors.toList()));
        return dto;
    }
    
    @GetMapping("/user-performance")
    public ResponseEntity<List<UserPerformanceDTO>> getUserPerformance(
            @RequestParam(required = false) LocalDate startDate,
            @RequestParam(required = false) LocalDate endDate) {
        LocalDate start = startDate != null ? startDate : LocalDate.of(2020, 1, 1);
        LocalDate end = endDate != null ? endDate : LocalDate.now();
        return ResponseEntity.ok(analyticsService.getUserPerformanceForPeriod(start, end));
    }

    @GetMapping("/achievement-ranking")
    public ResponseEntity<List<AchievementRankingDTO>> getAchievementRanking(
            @RequestParam(required = false) LocalDate startDate,
            @RequestParam(required = false) LocalDate endDate) {
        LocalDate start = startDate != null ? startDate : LocalDate.of(2020, 1, 1);
        LocalDate end = endDate != null ? endDate : LocalDate.now();
        return ResponseEntity.ok(analyticsService.getAchievementRankingForPeriod(start, end));
    }
}