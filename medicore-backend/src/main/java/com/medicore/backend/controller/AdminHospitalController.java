
package com.medicore.backend.controller;

import com.medicore.backend.service.HospitalService;

import com.medicore.backend.dto.HospitalReviewResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/hospitals")
@PreAuthorize("hasRole('SUPER_ADMIN')")
public class AdminHospitalController {

    private final HospitalService hospitalService;

    public AdminHospitalController(HospitalService hospitalService) {
        this.hospitalService = hospitalService;
    }

    @PutMapping("/{hospitalId}/approve")
    public ResponseEntity<Map<String, String>> approveHospital(
            @PathVariable Long hospitalId) {

        hospitalService.approveHospital(hospitalId);

        return ResponseEntity.ok(
                Map.of("message", "Hospital approved successfully")
        );
    }

    @GetMapping("/pending")
public List<HospitalReviewResponse> getPendingHospitals() {
    return hospitalService.getPendingHospitals();
}

    @PutMapping("/{hospitalId}/reject")
    public ResponseEntity<Map<String, String>> rejectHospital(
            @PathVariable Long hospitalId) {

        hospitalService.rejectHospital(hospitalId);

        return ResponseEntity.ok(
                Map.of("message", "Hospital rejected successfully")
        );
    }
    
}
