package com.dollop.app.service.impl;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.dollop.app.dto.reponse.CompanyResponseDTO;
import com.dollop.app.dto.reponse.UserResponseDTO;
import com.dollop.app.dto.request.CreateCompanyRequestDTO;
import com.dollop.app.dto.request.CreateUserRequestDTO;
import com.dollop.app.dto.request.UpdateCompanyRequestDTO;
import com.dollop.app.entity.Company;
import com.dollop.app.entity.Permission;
import com.dollop.app.entity.Role;
import com.dollop.app.entity.User;
import com.dollop.app.repository.CompanyRepository;
import com.dollop.app.repository.PermissionRepository;
import com.dollop.app.repository.RoleRepository;
import com.dollop.app.repository.UserRepository;
import com.dollop.app.service.AuditLogService;
import com.dollop.app.service.CompanyService;

@Service
@Transactional
public class CompanyServiceImpl implements CompanyService {

    @Autowired private CompanyRepository companyRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private RoleRepository roleRepository;
    @Autowired private PermissionRepository permissionRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private AuditLogService auditLogService;

    private Long getCurrentUserId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof org.springframework.security.core.userdetails.User) {
            String email = auth.getName();
            return userRepository.findByEmail(email)
                    .map(User::getId)
                    .orElse(0L);
        }
        return 0L;
    }

    @Override
    public CompanyResponseDTO createCompany(CreateCompanyRequestDTO request) {
        if (companyRepository.existsByName(request.getName())) {
            throw new RuntimeException("Company name already exists");
        }
        Company company = new Company();
        company.setName(request.getName());
        if (request.getSubscriptionPlan() != null) company.setSubscriptionPlan(request.getSubscriptionPlan());
        company = companyRepository.save(company);
        createDefaultRolesForCompany(company.getId());
        auditLogService.log(getCurrentUserId(), company.getId(), "CREATE_COMPANY", "Company", company.getId());
        return convertToCompanyDTO(company);
    }

    private void createDefaultRolesForCompany(Long companyId) {
        String[] defaultRoleNames = {"COMPANY_ADMIN", "SALES_MANAGER", "SALES_EXECUTIVE", "VIEWER"};
        for (String roleName : defaultRoleNames) {
            if (!roleRepository.existsByCompanyIdAndRoleName(companyId, roleName)) {
                Role role = new Role();
                role.setCompanyId(companyId);
                role.setRoleName(roleName);
                role.setDescription(roleName.replace("_", " ") + " role");
                role = roleRepository.save(role);
                
                Set<Permission> permissions = new HashSet<>();
                switch (roleName) {
                    case "COMPANY_ADMIN":
                        permissions = new HashSet<>(permissionRepository.findAll());
                        break;
                    case "SALES_MANAGER":
                        permissions = permissionRepository.findAll().stream()
                            .filter(p -> p.getPermissionCode().startsWith("LEAD_") ||
                                         p.getPermissionCode().startsWith("DEAL_") ||
                                         p.getPermissionCode().startsWith("SALE_") ||
                                         p.getPermissionCode().startsWith("TARGET_") ||
                                         p.getPermissionCode().equals("REPORT_VIEW") ||
                                         p.getPermissionCode().equals("USER_VIEW"))
                            .collect(Collectors.toSet());
                        break;
                    case "SALES_EXECUTIVE":
                        permissions = permissionRepository.findAll().stream()
                            .filter(p -> (p.getPermissionCode().startsWith("LEAD_") && !p.getPermissionCode().equals("LEAD_DELETE")) ||
                                         (p.getPermissionCode().startsWith("DEAL_") && !p.getPermissionCode().equals("DEAL_DELETE")) ||
                                         (p.getPermissionCode().startsWith("SALE_") && !p.getPermissionCode().equals("SALE_DELETE")) ||
                                         (p.getPermissionCode().startsWith("TARGET_") && !p.getPermissionCode().equals("TARGET_DELETE")) ||
                                         p.getPermissionCode().equals("REPORT_VIEW"))
                            .collect(Collectors.toSet());
                        break;
                    case "VIEWER":
                        permissions = permissionRepository.findAll().stream()
                            .filter(p -> p.getPermissionCode().equals("LEAD_VIEW") ||
                                         p.getPermissionCode().equals("DEAL_VIEW") ||
                                         p.getPermissionCode().equals("SALE_VIEW") ||
                                         p.getPermissionCode().equals("REPORT_VIEW"))
                            .collect(Collectors.toSet());
                        break;
                }
                role.setPermissions(permissions);
                roleRepository.save(role);
            }
        }
    }

    @Override
    public UserResponseDTO createCompanyAdmin(Long companyId, CreateUserRequestDTO request) {
        Company company = companyRepository.findById(companyId)
                .orElseThrow(() -> new RuntimeException("Company not found"));
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new RuntimeException("Email already registered");
        }
        User admin = new User();
        admin.setCompany(company);
        admin.setName(request.getName());
        admin.setEmail(request.getEmail());
        admin.setPassword(passwordEncoder.encode(request.getPassword()));
        admin.setPhone(request.getPhone());
        admin.setStatus("ACTIVE");

        Role adminRole = roleRepository.findByCompanyIdAndRoleName(companyId, "COMPANY_ADMIN")
                .orElseThrow(() -> new RuntimeException("COMPANY_ADMIN role not found"));
        admin.setRoles(new HashSet<>(Collections.singletonList(adminRole)));

        // ✅ FIX: Create a NEW HashSet (copy) of the role's permissions
        admin.setPermissions(new HashSet<>(adminRole.getPermissions()));

        admin = userRepository.save(admin);
        auditLogService.log(getCurrentUserId(), companyId, "CREATE_USER", "User", admin.getId());
        return convertToUserDTO(admin);
    }
    @Override
    public Page<CompanyResponseDTO> getAllCompanies(Pageable pageable) {
        return companyRepository.findAll(pageable).map(this::convertToCompanyDTO);
    }

    @Override
    public CompanyResponseDTO updateCompany(Long id, UpdateCompanyRequestDTO request) {
        Company company = companyRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Company not found"));
        company.setName(request.getName());
        if (request.getSubscriptionPlan() != null) company.setSubscriptionPlan(request.getSubscriptionPlan());
        if (request.getStatus() != null) company.setStatus(request.getStatus());
        company = companyRepository.save(company);
        auditLogService.log(getCurrentUserId(), company.getId(), "UPDATE_COMPANY", "Company", company.getId());
        return convertToCompanyDTO(company);
    }

    @Override
    public void deleteCompany(Long id) {
        Company company = companyRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Company not found"));
        companyRepository.delete(company);
        auditLogService.log(getCurrentUserId(), id, "DELETE_COMPANY", "Company", id);
    }

    @Override
    public CompanyResponseDTO toggleStatus(Long id) {
        Company company = companyRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Company not found"));
        String newStatus = "ACTIVE".equals(company.getStatus()) ? "INACTIVE" : "ACTIVE";
        company.setStatus(newStatus);
        company = companyRepository.save(company);
        auditLogService.log(getCurrentUserId(), id, "TOGGLE_STATUS", "Company", id);
        return convertToCompanyDTO(company);
    }

    private CompanyResponseDTO convertToCompanyDTO(Company company) {
        CompanyResponseDTO dto = new CompanyResponseDTO();
        dto.setId(company.getId());
        dto.setName(company.getName());
        dto.setSubscriptionPlan(company.getSubscriptionPlan());
        dto.setStatus(company.getStatus());
        dto.setCreatedAt(company.getCreatedAt());
        return dto;
    }

    private UserResponseDTO convertToUserDTO(User user) {
        UserResponseDTO dto = new UserResponseDTO();
        dto.setId(user.getId());
        dto.setName(user.getName());
        dto.setEmail(user.getEmail());
        dto.setPhone(user.getPhone());
        dto.setStatus(user.getStatus());
        dto.setCreatedAt(user.getCreatedAt());
        dto.setCompanyId(user.getCompany().getId());
        dto.setCompanyName(user.getCompany().getName());
        // Don't forget to include roles if needed
        if (user.getRoles() != null) {
            dto.setRoles(user.getRoles().stream().map(Role::getRoleName).collect(Collectors.toList()));
        }
        return dto;
    }
}