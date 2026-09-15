package com.dollop.app.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.dollop.app.dto.reponse.UserResponseDTO;
import com.dollop.app.dto.request.UpdateUserRequestDTO;

public interface UserService {
    Page<UserResponseDTO> getAllUsers(Pageable pageable);
    UserResponseDTO getUserById(Long id);
    UserResponseDTO updateUser(Long id, UpdateUserRequestDTO request);
    void deleteUser(Long id);
    UserResponseDTO toggleUserStatus(Long id);
}