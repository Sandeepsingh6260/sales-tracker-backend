package com.dollop.app.dto.request;


import java.util.Set;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class CreateUserWithRolesDTO {
    @NotBlank private String name;
    @NotBlank @Email private String email;
    private String password;
    private String phone;
    private Set<Long> roleIds;         
    private Set<Long> permissionIds; 
}