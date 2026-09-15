package com.dollop.app.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.dollop.app.dto.reponse.UserResponseDTO;
import com.dollop.app.dto.request.CreateUserRequestDTO;
import com.dollop.app.dto.request.CreateUserWithRolesDTO;
import com.dollop.app.dto.request.UpdateProfileRequest;
import com.dollop.app.entity.User;

public interface UserManagementService {
    UserResponseDTO createUserWithRoles(CreateUserWithRolesDTO request);
    UserResponseDTO updateUserWithRoles(Long userId, CreateUserWithRolesDTO request);
    void deleteUser(Long userId);
    UserResponseDTO toggleUserStatus(Long userId);
    Page<UserResponseDTO> getCompanyUsers(Pageable pageable);
    Page<UserResponseDTO> getAllUsersByCompany(Long companyId, Pageable pageable);
    
    User createUser(CreateUserRequestDTO request);
    User updateUserProfile(Long userId, UpdateProfileRequest request);}