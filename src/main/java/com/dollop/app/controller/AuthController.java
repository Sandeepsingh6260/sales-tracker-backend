package com.dollop.app.controller;

import com.dollop.app.dto.reponse.LoginResponseDTO;
import com.dollop.app.dto.request.LoginRequestDTO;
import com.dollop.app.dto.request.OtpVerificationRequestDTO;
import com.dollop.app.entity.User;
import com.dollop.app.repository.UserRepository;
import com.dollop.app.security.JwtTokenProvider;
import com.dollop.app.service.OtpService;
import jakarta.transaction.Transactional;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    @Autowired
    private AuthenticationManager authenticationManager;
    @Autowired 
    private JwtTokenProvider tokenProvider;
    @Autowired 
    private UserRepository userRepository;
    @Autowired 
    private OtpService otpService;
    @Autowired
    private com.dollop.app.repository.PermissionRepository permissionRepository;

    private java.util.Set<String> resolveUserPermissions(User user) {
        java.util.Set<String> perms = new java.util.HashSet<>();
        boolean isSuperAdmin = user.getRoles() != null && user.getRoles().stream()
                .anyMatch(role -> "SUPER_ADMIN".equals(role.getRoleName()));
        boolean isCompanyAdmin = user.getRoles() != null && user.getRoles().stream()
                .anyMatch(role -> "COMPANY_ADMIN".equals(role.getRoleName()));

        if (isSuperAdmin) {
            permissionRepository.findAll().forEach(p -> perms.add(p.getPermissionCode()));
            return perms;
        }

        if (isCompanyAdmin) {
            permissionRepository.findAll().stream()
                    .filter(p -> !p.getPermissionCode().equals("AUDIT_VIEW"))
                    .forEach(p -> perms.add(p.getPermissionCode()));
            return perms;
        }

        if (user.getPermissions() != null && !user.getPermissions().isEmpty()) {
            user.getPermissions().forEach(p -> perms.add(p.getPermissionCode()));
        } else if (user.getRoles() != null) {
            user.getRoles().forEach(r -> {
                if (r.getPermissions() != null) {
                    r.getPermissions().forEach(p -> perms.add(p.getPermissionCode()));
                }
            });
        }
        return perms;
    }

    @Transactional
    @PostMapping("/login")
    public ResponseEntity<?> login(@Valid @RequestBody LoginRequestDTO request) {
        try {
                authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.getEmail(), request.getPassword())
            );
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", "Invalid email or password"));
        }

        User user = userRepository.findByEmailWithCompanyAndRoles(request.getEmail())
                .orElseGet(() -> userRepository.findByEmail(request.getEmail()).orElseThrow());

        String userStatus = user.getStatus() != null ? user.getStatus() : "ACTIVE";
        if (!"ACTIVE".equalsIgnoreCase(userStatus)) {
            return ResponseEntity.badRequest().body(Map.of("error", "Your account is inactive. Contact admin."));
        }
        if (user.getCompany() != null && !"ACTIVE".equalsIgnoreCase(user.getCompany().getStatus())) {
            return ResponseEntity.badRequest().body(Map.of("error", "Your company is inactive. Contact super admin."));
        }

        boolean isSuperAdmin = user.getRoles().stream()
                .anyMatch(role -> "SUPER_ADMIN".equals(role.getRoleName()));

        if (isSuperAdmin) 
        {
            String accessToken = tokenProvider.generateAccessToken(user);
            String refreshToken = tokenProvider.generateRefreshToken(user);
            LoginResponseDTO response = new LoginResponseDTO();
            response.setAccessToken(accessToken);
            response.setRefreshToken(refreshToken);
            response.setUserId(user.getId());
            response.setCompanyId(user.getCompany() != null ? user.getCompany().getId() : null);
            response.setEmail(user.getEmail());
            response.setRoles(user.getRoles().stream().map(r -> r.getRoleName()).toList());
            response.setPermissions(resolveUserPermissions(user));
            return ResponseEntity.ok(response);
        }

        String generatedOtp = otpService.generateAndSendOtp(request.getEmail());
        Map<String, Object> response = new HashMap<>();
        response.put("requiresOtp", true);
        response.put("email", request.getEmail());
        response.put("message", "OTP sent to your email");
        response.put("debugOtp", generatedOtp);
        return ResponseEntity.ok(response);
    }

    
    @Transactional
    @PostMapping("/verify-otp")
    public ResponseEntity<?> verifyOtp(@Valid @RequestBody OtpVerificationRequestDTO request) 
    {
        if (!otpService.verifyOtp(request.getEmail(), request.getOtp())) {
            return ResponseEntity.badRequest().body(Map.of("error", "Invalid or expired OTP"));
        }
        
        User user = userRepository.findByEmailWithCompanyAndRoles(request.getEmail())
                .orElseGet(() -> userRepository.findByEmail(request.getEmail()).orElseThrow());
        String accessToken = tokenProvider.generateAccessToken(user);
        String refreshToken = tokenProvider.generateRefreshToken(user);
        LoginResponseDTO response = new LoginResponseDTO();
        response.setAccessToken(accessToken);
        response.setRefreshToken(refreshToken);
        response.setUserId(user.getId());
        response.setCompanyId(user.getCompany() != null ? user.getCompany().getId() : null);
        response.setEmail(user.getEmail());
        response.setRoles(user.getRoles().stream().map(r -> r.getRoleName()).toList());
        response.setPermissions(resolveUserPermissions(user));
        return ResponseEntity.ok(response);
    }
}