package com.dollop.app.service.impl;

import com.dollop.app.dto.reponse.UserResponseDTO;
import com.dollop.app.dto.request.CreateUserRequestDTO;
import com.dollop.app.dto.request.CreateUserWithRolesDTO;
import com.dollop.app.dto.request.UpdateProfileRequest;
import com.dollop.app.entity.Company;
import com.dollop.app.entity.Permission;
import com.dollop.app.entity.Role;
import com.dollop.app.entity.User;
import com.dollop.app.repository.CompanyRepository;
import com.dollop.app.repository.PermissionRepository;
import com.dollop.app.repository.RoleRepository;
import com.dollop.app.repository.UserRepository;
import com.dollop.app.security.JwtTokenProvider;
import com.dollop.app.service.UserManagementService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import jakarta.servlet.http.HttpServletRequest;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Transactional
public class UserManagementServiceImpl implements UserManagementService {

    @Autowired private UserRepository userRepository;
    @Autowired private CompanyRepository companyRepository;
    @Autowired private RoleRepository roleRepository;
    @Autowired private PermissionRepository permissionRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private JwtTokenProvider jwtTokenProvider;

    
    private boolean isSuperAdmin() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null && auth.getAuthorities().stream()
                .anyMatch(granted -> granted.getAuthority().equals("ROLE_SUPER_ADMIN"));
    }

    // ==================== COMPANY-LEVEL USER MANAGEMENT ====================

    @Override
    public UserResponseDTO createUserWithRoles(CreateUserWithRolesDTO request) {
        Long companyId = getCurrentCompanyId();
        Company company = companyRepository.findById(companyId)
                .orElseThrow(() -> new RuntimeException("Company not found"));
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new RuntimeException("Email already exists");
        }
        if (request.getPassword() == null || request.getPassword().trim().length() < 6) {
            throw new RuntimeException("Initial password is required and must be at least 6 characters");
        }
        User user = new User();
        user.setCompany(company);
        user.setName(request.getName());
        user.setEmail(request.getEmail());
        user.setPassword(passwordEncoder.encode(request.getPassword().trim()));
        user.setPhone(request.getPhone());
        user.setStatus("ACTIVE");

        Set<Role> roles = new HashSet<>(roleRepository.findAllById(request.getRoleIds()));
        for (Role role : roles) {
            if (role.getCompanyId() != null && !role.getCompanyId().equals(companyId)) {
                throw new RuntimeException("Invalid role for this company");
            }
        }
        user.setRoles(roles);

        Set<Permission> allPerms = new HashSet<>();
        if (request.getPermissionIds() != null && !request.getPermissionIds().isEmpty()) {
            allPerms.addAll(permissionRepository.findAllById(request.getPermissionIds()));
        } else {
            allPerms.addAll(roles.stream()
                    .flatMap(role -> role.getPermissions().stream())
                    .collect(Collectors.toSet()));
        }
        user.setPermissions(allPerms);

        user = userRepository.save(user);
        return convertToDTO(user);
    }

    @Override
    public UserResponseDTO updateUserWithRoles(Long userId, CreateUserWithRolesDTO request) {
        Long companyId = null;
        if (!isSuperAdmin()) {
            companyId = getCurrentCompanyId();
        }
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));
        if (!isSuperAdmin() && !user.getCompany().getId().equals(companyId)) {
            throw new RuntimeException("Access denied: user does not belong to your company");
        }

        user.setName(request.getName());
        user.setEmail(request.getEmail());
        user.setPhone(request.getPhone());
        if (request.getPassword() != null && !request.getPassword().trim().isEmpty()) {
            if (request.getPassword().trim().length() < 6) {
                throw new RuntimeException("Password must be at least 6 characters");
            }
            user.setPassword(passwordEncoder.encode(request.getPassword().trim()));
        }

        Set<Role> roles = new HashSet<>(roleRepository.findAllById(request.getRoleIds()));
        if (!isSuperAdmin()) {
            for (Role role : roles) {
                if (role.getCompanyId() != null && !role.getCompanyId().equals(companyId)) {
                    throw new RuntimeException("Invalid role for this company");
                }
            }
        }
        if (user.getRoles() == null) {
            user.setRoles(new HashSet<>());
        } else {
            user.getRoles().clear();
        }
        user.getRoles().addAll(roles);

        Set<Permission> allPerms = new HashSet<>();
        if (request.getPermissionIds() != null) {
            allPerms.addAll(permissionRepository.findAllById(request.getPermissionIds()));
        } else {
            allPerms.addAll(roles.stream()
                    .flatMap(role -> role.getPermissions().stream())
                    .collect(Collectors.toSet()));
        }
        if (user.getPermissions() == null) {
            user.setPermissions(new HashSet<>());
        } else {
            user.getPermissions().clear();
        }
        user.getPermissions().addAll(allPerms);

        user = userRepository.save(user);
        return convertToDTO(user);
    }

    @Override
    public void deleteUser(Long userId) {
        if (!isSuperAdmin()) {
            Long companyId = getCurrentCompanyId();
            User user = userRepository.findById(userId)
                    .orElseThrow(() -> new RuntimeException("User not found"));
            if (!user.getCompany().getId().equals(companyId)) {
                throw new RuntimeException("Access denied");
            }
            userRepository.delete(user);
        } else {
            User user = userRepository.findById(userId)
                    .orElseThrow(() -> new RuntimeException("User not found"));
            userRepository.delete(user);
        }
    }

    @Override
    public UserResponseDTO toggleUserStatus(Long userId) {
        if (!isSuperAdmin()) {
            Long companyId = getCurrentCompanyId();
            User user = userRepository.findById(userId)
                    .orElseThrow(() -> new RuntimeException("User not found"));
            if (!user.getCompany().getId().equals(companyId)) {
                throw new RuntimeException("Access denied");
            }
            String newStatus = "ACTIVE".equals(user.getStatus()) ? "INACTIVE" : "ACTIVE";
            user.setStatus(newStatus);
            user = userRepository.save(user);
            return convertToDTO(user);
        } else {
            User user = userRepository.findById(userId)
                    .orElseThrow(() -> new RuntimeException("User not found"));
            String newStatus = "ACTIVE".equals(user.getStatus()) ? "INACTIVE" : "ACTIVE";
            user.setStatus(newStatus);
            user = userRepository.save(user);
            return convertToDTO(user);
        }
    }

    @Override
    public Page<UserResponseDTO> getCompanyUsers(Pageable pageable) {
        Long companyId = getCurrentCompanyId();
        return userRepository.findByCompanyId(companyId, pageable)
                .map(this::convertToDTO);
    }

    @Override
    public Page<UserResponseDTO> getAllUsersByCompany(Long companyId, Pageable pageable) {
        Long currentCompanyId = getCurrentCompanyId();
        if (!currentCompanyId.equals(companyId)) {
            throw new RuntimeException("Access denied: you can only view users of your own company");
        }
        return userRepository.findByCompanyId(companyId, pageable)
                .map(this::convertToDTO);
    }

    // ==================== METHODS FOR SUPER ADMIN ====================

    @Override
    public User createUser(CreateUserRequestDTO request) {
        User user = new User();
        user.setName(request.getName());
        user.setEmail(request.getEmail());
        user.setPhone(request.getPhone());
        user.setStatus("ACTIVE");
        if (request.getPassword() != null && !request.getPassword().isEmpty()) {
            user.setPassword(passwordEncoder.encode(request.getPassword()));
        }
        if (request.getRoleIds() != null && !request.getRoleIds().isEmpty()) {
            List<Role> roles = roleRepository.findAllById(request.getRoleIds());
            user.setRoles(new HashSet<>(roles));
            Set<Permission> perms = roles.stream()
                    .flatMap(r -> r.getPermissions().stream())
                    .collect(Collectors.toSet());
            user.setPermissions(perms);
        }
        if (request.getPermissionIds() != null && !request.getPermissionIds().isEmpty()) {
            List<Permission> directPerms = permissionRepository.findAllById(request.getPermissionIds());
            Set<Permission> currentPerms = user.getPermissions() == null ? new HashSet<>() : user.getPermissions();
            currentPerms.addAll(directPerms);
            user.setPermissions(currentPerms);
        }
        return userRepository.save(user);
    }

    @Override
    @Transactional
    public User updateUserProfile(Long userId, UpdateProfileRequest request) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new RuntimeException("User not found"));
        
        if (request.getName() != null && !request.getName().isEmpty()) {
            user.setName(request.getName());
        }
        
        if (request.getEmail() != null && !request.getEmail().equals(user.getEmail())) {
            if (userRepository.existsByEmail(request.getEmail())) {
                throw new RuntimeException("Email already exists");
            }
            user.setEmail(request.getEmail());
        }
        
        if (request.getNewPassword() != null && !request.getNewPassword().isEmpty()) {
            if (request.getCurrentPassword() == null || 
                !passwordEncoder.matches(request.getCurrentPassword(), user.getPassword())) {
                throw new RuntimeException("Current password is incorrect");
            }
            user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        }
        
        return userRepository.save(user);
    }

    // ==================== HELPER ====================
    private Long getCurrentCompanyId() {
        HttpServletRequest request = ((ServletRequestAttributes) RequestContextHolder.getRequestAttributes()).getRequest();
        String token = request.getHeader("Authorization").substring(7);
        return jwtTokenProvider.getCompanyIdFromToken(token);
    }

    private UserResponseDTO convertToDTO(User user) {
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
        if (user.getRoles() != null) {
            dto.setRoles(user.getRoles().stream().map(Role::getRoleName).collect(Collectors.toList()));
        }
        if (user.getPermissions() != null) {
            dto.setPermissions(user.getPermissions().stream().map(Permission::getPermissionCode).collect(Collectors.toList()));
        }
        return dto;
    }
}