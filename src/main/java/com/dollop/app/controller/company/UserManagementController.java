package com.dollop.app.controller.company;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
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
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import com.dollop.app.dto.reponse.PermissionResponseDTO;
import com.dollop.app.dto.reponse.RoleResponseDTO;
import com.dollop.app.dto.reponse.UserResponseDTO;
import com.dollop.app.dto.request.CreateUserWithRolesDTO;
import com.dollop.app.dto.request.UpdateProfileRequest;
import com.dollop.app.entity.Permission;
import com.dollop.app.entity.Role;
import com.dollop.app.entity.User;
import com.dollop.app.repository.PermissionRepository;
import com.dollop.app.repository.RoleRepository;
import com.dollop.app.security.JwtTokenProvider;
import com.dollop.app.service.RoleService;
import com.dollop.app.service.UserManagementService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;


@RestController
@RequestMapping("/api/company/users")
@PreAuthorize("hasAnyRole('COMPANY_ADMIN', 'SUPER_ADMIN') or hasAnyAuthority('USER_VIEW', 'USER_CREATE', 'USER_UPDATE', 'USER_DELETE')")
public class UserManagementController {
     
	@Autowired
	private RoleService roleService;
    @Autowired
    private UserManagementService userManagementService;
    @Autowired
    private RoleRepository roleRepository;
    @Autowired
    private JwtTokenProvider jwtTokenProvider;
    @Autowired
    private PermissionRepository permissionRepository;

    private Long getCurrentCompanyId()
    {
        HttpServletRequest request = ((ServletRequestAttributes) RequestContextHolder.getRequestAttributes()).getRequest();
        String authHeader = request.getHeader("Authorization");
        if (authHeader == null || !authHeader.startsWith("Bearer ")) 
        {
            throw new RuntimeException("Missing or invalid Authorization header");
        }
        String token = authHeader.substring(7);
        Long companyId = jwtTokenProvider.getCompanyIdFromToken(token);
        if (companyId == null)
        {
            throw new RuntimeException("Company ID not found in token");
        }
        
        System.out.println("Extracted companyId: " + companyId);

        return companyId;
    }

    // ========== Role endpoints ==========
    
    @PostMapping("/roles/permissions")
    public ResponseEntity<List<Permission>> getPermissionsByRoleIds(@RequestBody Map<String, List<Long>> payload) {
        List<Long> roleIds = payload.get("roleIds");
        List<Permission> permissions = roleService.getPermissionsByRoleIds(roleIds);
        return ResponseEntity.ok(permissions);
    }
    
    @GetMapping("/roles")
    public ResponseEntity<List<RoleResponseDTO>> getRolesForCompany() {
        try {
            Long companyId = getCurrentCompanyId();
            System.out.println("=== DIAGNOSTIC ===");
            System.out.println("Company ID: " + companyId);

            List<Role> roles = roleRepository.findByCompanyIdOrCompanyIdIsNull(companyId);
            System.out.println("Roles from DB (before filter): " + roles.size());

            roles.removeIf(role -> "SUPER_ADMIN".equals(role.getRoleName()));
            System.out.println("After removing SUPER_ADMIN: " + roles.size());

            List<RoleResponseDTO> dtos;
            if (roles.isEmpty()) {
                System.out.println("No roles found. Using fallback default roles.");
                dtos = Arrays.asList(
                    new RoleResponseDTO(100L, "COMPANY_ADMIN", "Company Administrator"),
                    new RoleResponseDTO(101L, "SALES_MANAGER", "Sales Manager"),
                    new RoleResponseDTO(102L, "SALES_EXECUTIVE", "Sales Executive"),
                    new RoleResponseDTO(103L, "VIEWER", "Read-only Viewer")
                );
            } else {
                dtos = roles.stream()
                        .map(role -> new RoleResponseDTO(role.getId(), role.getRoleName(), role.getDescription()))
                        .collect(Collectors.toList());
            }
            System.out.println("Returning " + dtos.size() + " roles");
            return ResponseEntity.ok(dtos);
        } 
        catch (Exception e)    
        {
            e.printStackTrace();
            List<RoleResponseDTO> fallback = Arrays.asList(
                new RoleResponseDTO(100L, "COMPANY_ADMIN", "Company Administrator"),
                new RoleResponseDTO(101L, "SALES_MANAGER", "Sales Manager"),
                new RoleResponseDTO(102L, "SALES_EXECUTIVE", "Sales Executive"),
                new RoleResponseDTO(103L, "VIEWER", "Read-only Viewer")
            );
            return ResponseEntity.ok(fallback);
        }
    }
  
 // ==================== UPDATE PROFILE ====================

    @PutMapping("/profile")
    public ResponseEntity<UserResponseDTO> updateProfile(@RequestBody UpdateProfileRequest request) {
        Long userId = getCurrentUserId(); 
        User updatedUser = userManagementService.updateUserProfile(userId, request);
        return ResponseEntity.ok(convertToUserResponseDTO(updatedUser));
    }

    private Long getCurrentUserId()
    {
        HttpServletRequest request = ((ServletRequestAttributes) RequestContextHolder.getRequestAttributes()).getRequest();
        String token = request.getHeader("Authorization").substring(7);
        return jwtTokenProvider.getUserIdFromToken(token);
    }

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
    
    // ========== Permissions endpoints ==========
    
    @GetMapping("/permissions")
    public ResponseEntity<List<PermissionResponseDTO>> getAllPermissions() {
        List<Permission> permissions = permissionRepository.findAll();
        List<PermissionResponseDTO> dtos = permissions.stream()
                .map(p -> new PermissionResponseDTO(p.getId(), p.getPermissionCode(), p.getDescription()))
                .collect(Collectors.toList());
        return ResponseEntity.ok(dtos);
    }

    @GetMapping("/roles/{roleId}/permissions")
    public ResponseEntity<List<PermissionResponseDTO>> getRolePermissions(@PathVariable Long roleId) {
        Role role = roleRepository.findById(roleId)
                .orElseThrow(() -> new RuntimeException("Role not found"));
        List<PermissionResponseDTO> dtos = role.getPermissions().stream()
                .map(p -> new PermissionResponseDTO(p.getId(), p.getPermissionCode(), p.getDescription()))
                .collect(Collectors.toList());
        return ResponseEntity.ok(dtos);
    }

    // ========== User CRUD ==========
    
    @PostMapping
    @PreAuthorize("hasAnyRole('COMPANY_ADMIN', 'SUPER_ADMIN') or hasAuthority('USER_CREATE')")
    public ResponseEntity<UserResponseDTO> createUser(@Valid @RequestBody CreateUserWithRolesDTO request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(userManagementService.createUserWithRoles(request));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('COMPANY_ADMIN', 'SUPER_ADMIN') or hasAuthority('USER_VIEW')")
    public ResponseEntity<Page<UserResponseDTO>> getCompanyUsers(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        PageRequest pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        return ResponseEntity.ok(userManagementService.getCompanyUsers(pageable));
    }

    @PatchMapping("/{userId}/status")
    @PreAuthorize("hasAnyRole('COMPANY_ADMIN', 'SUPER_ADMIN') or hasAuthority('USER_UPDATE')")
    public ResponseEntity<UserResponseDTO> toggleStatus(@PathVariable Long userId) {
        return ResponseEntity.ok(userManagementService.toggleUserStatus(userId));
    }

    @DeleteMapping("/{userId}")
    @PreAuthorize("hasAnyRole('COMPANY_ADMIN', 'SUPER_ADMIN') or hasAuthority('USER_DELETE')")
    public ResponseEntity<Void> deleteUser(@PathVariable Long userId) {
        userManagementService.deleteUser(userId);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/{userId}")
    @PreAuthorize("hasAnyRole('COMPANY_ADMIN', 'SUPER_ADMIN') or hasAuthority('USER_UPDATE')")
    public ResponseEntity<UserResponseDTO> updateUser(@PathVariable Long userId, @Valid @RequestBody CreateUserWithRolesDTO request) {
        return ResponseEntity.ok(userManagementService.updateUserWithRoles(userId, request));
    }
    
    // ========================= test ===============================
    
    @GetMapping("/test-roles")
    public ResponseEntity<List<RoleResponseDTO>> testRoles()
    {
        List<RoleResponseDTO> dummy = Arrays.asList(
            new RoleResponseDTO(1L, "ADMIN", "Administrator"),
            new RoleResponseDTO(2L, "USER", "Regular user")
        );
        return ResponseEntity.ok(dummy);
    }
}