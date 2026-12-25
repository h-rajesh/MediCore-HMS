
package com.medicore.backend.dto;

import java.time.LocalDateTime;
import java.util.Set;

public record HospitalStaffResponse(
        Long membershipId,
        Long userId,
        String fullName,
        String email,
        Set<String> roles,
        String membershipStatus,
        LocalDateTime createdAt
) {
}
