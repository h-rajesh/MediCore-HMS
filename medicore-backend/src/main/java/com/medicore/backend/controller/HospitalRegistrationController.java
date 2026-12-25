
package com.medicore.backend.controller;

import com.medicore.backend.dto.HospitalRegistrationRequest;
import com.medicore.backend.dto.HospitalRegistrationResponse;
import com.medicore.backend.service.HospitalService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/hospitals")
public class HospitalRegistrationController {

    private final HospitalService hospitalService;

    public HospitalRegistrationController(
            HospitalService hospitalService) {
        this.hospitalService = hospitalService;
    }

    @PostMapping("/register")
    public ResponseEntity<HospitalRegistrationResponse> registerHospital(
            @Valid @RequestBody HospitalRegistrationRequest request,
            @AuthenticationPrincipal Jwt jwt) {

        if (jwt == null || jwt.getClaim("userId") == null) {
            throw new AccessDeniedException(
                    "Authenticated user identity is missing");
        }

        Long applicantUserId = jwt.getClaim("userId");

        HospitalRegistrationResponse response =
                hospitalService.registerHospital(
                        request, applicantUserId);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }
}
