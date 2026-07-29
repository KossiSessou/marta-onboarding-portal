package com.marta.onboarding.dto.auth;

import com.marta.onboarding.domain.enums.Role;
import lombok.Builder;
import lombok.Data;

import java.util.Set;

@Data
@Builder
public class AuthResponse {

    private String accessToken;
    private String refreshToken;
    private String tokenType;
    private String email;
    private String name;
    private Role role;
    private String userId;
    private Set<String> capabilities;
}
