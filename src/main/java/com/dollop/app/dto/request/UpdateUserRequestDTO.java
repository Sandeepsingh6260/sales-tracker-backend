package com.dollop.app.dto.request;

import java.util.List;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class UpdateUserRequestDTO {
    @NotBlank(message = "Name is required")
    private String name;

    @NotBlank(message = "Email is required")
    @Email(message = "Invalid email format")
    private String email;

    private String phone;
    
    private List<Long> roleIds;
    private List<Long> permissionIds;

    @Size(min = 6, message = "Password must be at least 6 characters")
    private String password;

    private String status;    
}