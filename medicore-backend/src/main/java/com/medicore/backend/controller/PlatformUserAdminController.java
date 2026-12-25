
package com.medicore.backend.controller;

import com.medicore.backend.dto.PlatformUserStatusResponse;
import com.medicore.backend.service.PlatformUserAdminService;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/platform/users")
@PreAuthorize("hasRole('SUPER_ADMIN')")
public class PlatformUserAdminController {

    private final PlatformUserAdminService platformUserAdminService;

    public PlatformUserAdminController(
            PlatformUserAdminService platformUserAdminService) {
        this.platformUserAdminService = platformUserAdminService;
    }

    @PatchMapping("/{userId}/deactivate")
    public ResponseEntity<PlatformUserStatusResponse> deactivateUser(
            @PathVariable Long userId,
            @AuthenticationPrincipal Jwt jwt) {

        Long currentAdminId = getAuthenticatedUserId(jwt);

        return ResponseEntity.ok(
                platformUserAdminService.deactivateUser(
                        currentAdminId,
                        userId
                )
        );
    }

    @PatchMapping("/{userId}/activate")
    public ResponseEntity<PlatformUserStatusResponse> activateUser(
            @PathVariable Long userId,
            @AuthenticationPrincipal Jwt jwt) {

        Long currentAdminId = getAuthenticatedUserId(jwt);

        return ResponseEntity.ok(
                platformUserAdminService.activateUser(
                        currentAdminId,
                        userId
                )
        );
    }

   private Long getAuthenticatedUserId(Jwt jwt) {

    if (jwt == null) {
        throw new org.springframework.security.authentication
                .AuthenticationCredentialsNotFoundException(
                        "Authenticated user identity is missing"
                );
    }

    Object userIdClaim = jwt.getClaims().get("userId");

    if (!(userIdClaim instanceof Number number)) {
        throw new org.springframework.security.authentication
                .AuthenticationCredentialsNotFoundException(
                        "Invalid authenticated user identity"
                );
    }

    long userId = number.longValue();

    if (userId <= 0 || number.doubleValue() != userId) {
        throw new org.springframework.security.authentication
                .AuthenticationCredentialsNotFoundException(
                        "Invalid authenticated user identity"
                );
    }

    return userId;
}
}
