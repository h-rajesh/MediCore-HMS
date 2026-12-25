package com.medicore.backend.dto;

import java.util.Set;

public record UserHospitalResponse(
        Long hospitalId,
        String hospitalName,
        String hospitalStatus,
        String membershipStatus,
        Set<String> roles
) {
}