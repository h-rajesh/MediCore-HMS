
package com.medicore.backend.dto;

import java.util.Set;

public class LoginResponse {

    private String accessToken;
    private String tokenType;
    private Long userId;
    private String fullName;
    private String email;
    private Set<String> platformRoles;

    public LoginResponse(
            String accessToken,
            Long userId,
            String fullName,
            String email,
            Set<String> platformRoles) {

        this.accessToken = accessToken;
        this.tokenType = "Bearer";
        this.userId = userId;
        this.fullName = fullName;
        this.email = email;
        this.platformRoles = platformRoles;
    }

    public String getAccessToken() {
        return accessToken;
    }

    public String getTokenType() {
        return tokenType;
    }

    public Long getUserId() {
        return userId;
    }

    public String getFullName() {
        return fullName;
    }

    public String getEmail() {
        return email;
    }

    public Set<String> getPlatformRoles() {
        return platformRoles;
    }
}
