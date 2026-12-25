
package com.medicore.backend.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record AddStaffRequest(

        @NotBlank(message = "Staff email is required")
        @Email(message = "Enter a valid email address")
        String email,

        @NotBlank(message = "Staff role is required")
        @Pattern(
                regexp = "(?i)^(RECEPTIONIST|DOCTOR)$",
                message = "Role must be RECEPTIONIST or DOCTOR"
        )
        String role

) {
}
