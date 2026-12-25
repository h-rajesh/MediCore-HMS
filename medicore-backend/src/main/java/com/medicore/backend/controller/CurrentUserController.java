
package com.medicore.backend.controller;

import com.medicore.backend.dto.UserHospitalResponse;
import com.medicore.backend.service.HospitalMembershipService;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class CurrentUserController {

    private final HospitalMembershipService membershipService;

    public CurrentUserController(
            HospitalMembershipService membershipService) {
        this.membershipService = membershipService;
    }

    @GetMapping("/me")
    public Map<String, Object> getCurrentUser(
            @AuthenticationPrincipal Jwt jwt) {

        return Map.of(
                "userId", jwt.getClaim("userId"),
                "email", jwt.getSubject(),
                "platformRoles",
                jwt.getClaimAsStringList("platformRoles")
        );
    }

    @GetMapping("/me/hospitals")
    public List<UserHospitalResponse> getUserHospitals(
            @AuthenticationPrincipal Jwt jwt) {

        Long userId = jwt.getClaim("userId");

        return membershipService.getUserHospitals(userId);
    }
}