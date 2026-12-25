
package com.medicore.backend.controller;

import com.medicore.backend.dto.AddStaffRequest;
import com.medicore.backend.dto.HospitalStaffResponse;
import com.medicore.backend.service.HospitalMembershipService;

import jakarta.validation.Valid;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/hospitals")
public class HospitalStaffController {

    private final HospitalMembershipService membershipService;

    public HospitalStaffController(
            HospitalMembershipService membershipService) {
        this.membershipService = membershipService;
    }

    @PostMapping("/{hospitalId}/staff")
    public ResponseEntity<HospitalStaffResponse> addStaff(
            @PathVariable Long hospitalId,
            @Valid @RequestBody AddStaffRequest request,
            @AuthenticationPrincipal Jwt jwt) {

        Long adminUserId = getAuthenticatedUserId(jwt);

        HospitalStaffResponse response = membershipService.addStaff(
                adminUserId,
                hospitalId,
                request.email(),
                request.role()
        );

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/{hospitalId}/staff")
    public ResponseEntity<List<HospitalStaffResponse>> getStaff(
            @PathVariable Long hospitalId,
            @AuthenticationPrincipal Jwt jwt) {

        Long adminUserId = getAuthenticatedUserId(jwt);

        List<HospitalStaffResponse> staff =
                membershipService.getHospitalStaff(adminUserId, hospitalId);

        return ResponseEntity.ok(staff);
    }

    @PostMapping("/{hospitalId}/membership/accept")
    public ResponseEntity<HospitalStaffResponse> acceptMembership(
            @PathVariable Long hospitalId,
            @AuthenticationPrincipal Jwt jwt) {

        Long userId = getAuthenticatedUserId(jwt);

        HospitalStaffResponse response =
                membershipService.acceptMembership(userId, hospitalId);

        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{hospitalId}/staff/{userId}")
    public ResponseEntity<HospitalStaffResponse> revokeStaff(
            @PathVariable Long hospitalId,
            @PathVariable Long userId,
            @AuthenticationPrincipal Jwt jwt) {

        Long adminUserId = getAuthenticatedUserId(jwt);

        HospitalStaffResponse response =
                membershipService.revokeMembership(
                        adminUserId,
                        hospitalId,
                        userId
                );

        return ResponseEntity.ok(response);
    }

    private Long getAuthenticatedUserId(Jwt jwt) {

        if (jwt == null) {
            throw new AccessDeniedException(
                    "Authenticated user identity is missing"
            );
        }

        Object claim = jwt.getClaim("userId");

        if (!(claim instanceof Number number)) {
            throw new AccessDeniedException(
                    "Authenticated user identity is invalid"
            );
        }

        long userId = number.longValue();

        if (userId <= 0 || number.doubleValue() != userId) {
            throw new AccessDeniedException(
                    "Authenticated user identity is invalid"
            );
        }

        return userId;
    }
}
