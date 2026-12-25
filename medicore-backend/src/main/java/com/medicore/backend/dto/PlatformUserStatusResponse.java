
package com.medicore.backend.dto;

public record PlatformUserStatusResponse(
        Long userId,
        String email,
        boolean active,
        String message
) {}
