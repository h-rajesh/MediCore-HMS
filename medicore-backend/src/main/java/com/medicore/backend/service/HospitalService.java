
package com.medicore.backend.service;

import com.medicore.backend.dto.HospitalRegistrationRequest;
import com.medicore.backend.dto.HospitalRegistrationResponse;
import com.medicore.backend.dto.HospitalReviewResponse;

import com.medicore.backend.entity.Hospital;
import com.medicore.backend.entity.HospitalMembership;
import com.medicore.backend.entity.Role;
import com.medicore.backend.entity.User;

import com.medicore.backend.repository.HospitalMembershipRepository;
import com.medicore.backend.repository.HospitalRepository;
import com.medicore.backend.repository.RoleRepository;
import com.medicore.backend.repository.UserRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class HospitalService {

    private final HospitalRepository hospitalRepository;
    private final UserRepository userRepository;
    private final HospitalMembershipRepository membershipRepository;
    private final RoleRepository roleRepository;

    public HospitalService(
            HospitalRepository hospitalRepository,
            UserRepository userRepository,
            HospitalMembershipRepository membershipRepository,
            RoleRepository roleRepository) {

        this.hospitalRepository = hospitalRepository;
        this.userRepository = userRepository;
        this.membershipRepository = membershipRepository;
        this.roleRepository = roleRepository;
    }

    @Transactional
    public HospitalRegistrationResponse registerHospital(
            HospitalRegistrationRequest request,
            Long applicantUserId) {

        String registrationNumber =
                request.getRegistrationNumber().trim().toUpperCase();

        if (hospitalRepository.existsByRegistrationNumber(
                registrationNumber)) {

            throw new IllegalArgumentException(
                    "A hospital with this registration number already exists");
        }

        User applicant = userRepository.findById(applicantUserId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Applicant account not found"));

        if (!applicant.isActive()) {
            throw new IllegalArgumentException(
                    "Inactive users cannot register hospitals");
        }

        Hospital hospital = new Hospital(
                request.getName().trim(),
                registrationNumber,
                request.getEmail().trim().toLowerCase(),
                request.getPhone() == null
                        ? null
                        : request.getPhone().trim(),
                request.getAddress().trim(),
                request.getCity().trim(),
                request.getState().trim(),
                request.getCountry().trim(),
                applicant);

        Hospital savedHospital = hospitalRepository.save(hospital);

        // Create a pending ADMIN membership for the applicant.
        Role adminRole = roleRepository.findByName("ADMIN")
                .orElseThrow(() -> new IllegalStateException(
                        "ADMIN role is not configured"));

        HospitalMembership membership =
                new HospitalMembership(applicant, savedHospital);

        membership.addRole(adminRole);

        membershipRepository.save(membership);

        return new HospitalRegistrationResponse(
                savedHospital.getId(),
                savedHospital.getName(),
                savedHospital.getRegistrationNumber(),
                savedHospital.getStatus(),
                "Hospital registration submitted successfully. Awaiting approval.");
    }

    @Transactional
    public void approveHospital(Long hospitalId) {

        Hospital hospital = hospitalRepository.findById(hospitalId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Hospital not found"));

        if (!"PENDING".equals(hospital.getStatus())) {
            throw new IllegalStateException(
                    "Only pending hospitals can be approved");
        }

        if (hospital.getApplicant() == null) {
            throw new IllegalStateException(
                    "Hospital has no registered applicant. Admin assignment cannot proceed.");
        }

        Role adminRole = roleRepository.findByName("ADMIN")
                .orElseThrow(() -> new IllegalStateException(
                        "ADMIN role is not configured"));

        HospitalMembership membership =
                membershipRepository
                        .findByUserIdAndHospitalId(
                                hospital.getApplicant().getId(),
                                hospital.getId())
                        .orElseGet(() -> new HospitalMembership(
                                hospital.getApplicant(),
                                hospital));

        if ("REJECTED".equals(membership.getStatus())) {
            throw new IllegalStateException(
                    "Rejected membership cannot be activated automatically");
        }

        membership.addRole(adminRole);

        if ("PENDING".equals(membership.getStatus())) {
            membership.activate();
        } else if (!"ACTIVE".equals(membership.getStatus())) {
            throw new IllegalStateException(
                    "Membership has an invalid status");
        }

        membershipRepository.save(membership);

        hospital.approve();
    }

    @Transactional
    public void rejectHospital(Long hospitalId) {

        Hospital hospital = hospitalRepository.findById(hospitalId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Hospital not found"));

        hospital.reject();
    }

    @Transactional(readOnly = true)
    public List<HospitalReviewResponse> getPendingHospitals() {

        return hospitalRepository.findAllByStatus("PENDING")
                .stream()
                .map(hospital -> new HospitalReviewResponse(
                        hospital.getId(),
                        hospital.getName(),
                        hospital.getRegistrationNumber(),
                        hospital.getEmail(),
                        hospital.getPhone(),
                        hospital.getAddress(),
                        hospital.getCity(),
                        hospital.getState(),
                        hospital.getCountry(),
                        hospital.getStatus()))
                .toList();
    }
}
