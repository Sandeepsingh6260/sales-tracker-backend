package com.dollop.app.dto.reponse;


import java.util.List;
import java.util.Set;

import lombok.Data;

@Data
public class LoginResponseDTO {
    private String accessToken;
    private String refreshToken;
    private String tokenType = "Bearer";
    private Long userId;
    private Long companyId;
    private String email;
    private List<String> roles;
    private Set<String> permissions;
}