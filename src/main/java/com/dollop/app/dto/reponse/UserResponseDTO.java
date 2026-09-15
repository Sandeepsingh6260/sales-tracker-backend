package com.dollop.app.dto.reponse;


import java.time.LocalDateTime;
import java.util.List;

import lombok.Data;

@Data
public class UserResponseDTO {
    private Long id;
    private String name;
    private String email;
    private String phone;
    private String status;
    private Long companyId;
    private String companyName;
    private LocalDateTime createdAt;
    private List<String> roles;
    private List<String> permissions;
}