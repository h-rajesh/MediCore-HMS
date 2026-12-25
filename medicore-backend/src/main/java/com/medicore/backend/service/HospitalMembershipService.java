
package com.medicore.backend.service;
import com.medicore.backend.dto.UserHospitalResponse;
import com.medicore.backend.dto.HospitalStaffResponse;
import com.medicore.backend.entity.Hospital;
import com.medicore.backend.entity.HospitalMembership;
import com.medicore.backend.entity.Role;
import com.medicore.backend.entity.User;
import com.medicore.backend.exception.BadRequestException;
import com.medicore.backend.exception.ConflictException;
import com.medicore.backend.exception.ResourceNotFoundException;
import com.medicore.backend.repository.HospitalMembershipRepository;
import com.medicore.backend.repository.HospitalRepository;
import com.medicore.backend.repository.RoleRepository;
import com.medicore.backend.repository.UserRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class HospitalMembershipService {

        private static final Set<String> ALLOWED_STAFF_ROLES = Set.of("RECEPTIONIST", "DOCTOR");

        private final HospitalMembershipRepository membershipRepository;
        private final HospitalRepository hospitalRepository;
        private final UserRepository userRepository;
        private final RoleRepository roleRepository;

        public HospitalMembershipService(
                        HospitalMembershipRepository membershipRepository,
                        HospitalRepository hospitalRepository,
                        UserRepository userRepository,
                        RoleRepository roleRepository) {

                this.membershipRepository = membershipRepository;
                this.hospitalRepository = hospitalRepository;
                this.userRepository = userRepository;
                this.roleRepository = roleRepository;
        }

        // --------------------------------------------------
        // AUTHORIZATION
        // --------------------------------------------------

        @Transactional(readOnly = true)
        public HospitalMembership requireActiveMembership(
                        Long userId,
                        Long hospitalId) {

                return membershipRepository
                                .findByUserIdAndHospitalIdAndStatus(
                                                userId,
                                                hospitalId,
                                                HospitalMembership.ACTIVE)
                                .orElseThrow(() -> new SecurityException(
                                                "You do not have active access to this hospital"));
        }

        @Transactional(readOnly = true)
        public HospitalMembership requireHospitalRole(
                        Long userId,
                        Long hospitalId,
                        String requiredRole) {

                HospitalMembership membership = requireActiveMembership(userId, hospitalId);

                boolean hasRequiredRole = membership.getRoles()
                                .stream()
                                .anyMatch(role -> role.getName().equals(requiredRole));

                if (!hasRequiredRole) {
                        throw new SecurityException(
                                        "You do not have permission to perform this operation");
                }

                return membership;
        }

        // --------------------------------------------------
        // ADD STAFF
        // --------------------------------------------------

        @Transactional
        public HospitalStaffResponse addStaff(
                        Long adminUserId,
                        Long hospitalId,
                        String staffEmail,
                        String roleName) {

                requireHospitalRole(adminUserId, hospitalId, "ADMIN");

                Hospital hospital = getActiveHospital(hospitalId);

                if (staffEmail == null || staffEmail.isBlank()) {
                        throw new BadRequestException("Staff email is required");
                }

                String normalizedEmail = staffEmail.trim().toLowerCase(Locale.ROOT);

                String normalizedRole = roleName == null
                                ? ""
                                : roleName.trim().toUpperCase(Locale.ROOT);

                if (!ALLOWED_STAFF_ROLES.contains(normalizedRole)) {
                        throw new BadRequestException(
                                        "Invalid staff role. Allowed roles: " + ALLOWED_STAFF_ROLES);
                }

                User staffUser = userRepository.findByEmail(normalizedEmail)
                                .orElseThrow(() -> new ResourceNotFoundException(
                                                "No MediCore account found with this email"));

                if (!staffUser.isActive()) {
                        throw new ConflictException("This user account is inactive");
                }

                Optional<HospitalMembership> existingMembership = membershipRepository.findByUserIdAndHospitalId(
                                staffUser.getId(),
                                hospitalId);

                if (existingMembership.isPresent()) {

                        HospitalMembership membership = existingMembership.get();

                        if (!HospitalMembership.REVOKED.equals(membership.getStatus())) {
                                throw new ConflictException(
                                                "This user already has a pending or active membership");
                        }

                        Role role = roleRepository.findByName(normalizedRole)
                                        .orElseThrow(() -> new IllegalStateException(
                                                        "Hospital role is not configured: " + normalizedRole));

                        membership.reinvite(role);

                        return toStaffResponse(membershipRepository.save(membership));
                }

                Role role = roleRepository.findByName(normalizedRole)
                                .orElseThrow(() -> new IllegalStateException(
                                                "Hospital role is not configured: " + normalizedRole));

                HospitalMembership membership = new HospitalMembership(staffUser, hospital);

                membership.addRole(role);

                return toStaffResponse(membershipRepository.save(membership));
        }

        // --------------------------------------------------
        // ACCEPT MEMBERSHIP
        // --------------------------------------------------

        @Transactional
        public HospitalStaffResponse acceptMembership(
                        Long userId,
                        Long hospitalId) {

                User user = userRepository.findById(userId)
                                .orElseThrow(() -> new ResourceNotFoundException(
                                                "User not found"));

                if (!user.isActive()) {
                        throw new SecurityException(
                                        "Inactive accounts cannot accept memberships");
                }

                getActiveHospital(hospitalId);

                HospitalMembership membership = membershipRepository
                                .findByUserIdAndHospitalId(userId, hospitalId)
                                .orElseThrow(() -> new ResourceNotFoundException(
                                                "Membership invitation not found"));

                if (!HospitalMembership.PENDING.equals(
                                membership.getStatus())) {

                        throw new ConflictException(
                                        "Only pending memberships can be accepted");
                }

                membership.activate();

                return toStaffResponse(membershipRepository.save(membership));
        }

        // --------------------------------------------------
        // LIST HOSPITAL STAFF
        // --------------------------------------------------

        @Transactional(readOnly = true)
        public List<HospitalStaffResponse> getHospitalStaff(
                        Long adminUserId,
                        Long hospitalId) {

                requireHospitalRole(adminUserId, hospitalId, "ADMIN");

                getActiveHospital(hospitalId);

                return membershipRepository.findAllByHospitalId(hospitalId)
                                .stream()
                                .map(this::toStaffResponse)
                                .toList();
        }

        // --------------------------------------------------
        // REVOKE STAFF MEMBERSHIP
        // --------------------------------------------------

        @Transactional
        public HospitalStaffResponse revokeMembership(
                        Long adminUserId,
                        Long hospitalId,
                        Long targetUserId) {

                if (adminUserId.equals(targetUserId)) {
                        throw new ConflictException(
                                        "Administrators cannot revoke their own membership");
                }

                // Lock the hospital row to serialize administrator revocations.
                Hospital hospital = hospitalRepository.findByIdForUpdate(hospitalId)
                                .orElseThrow(() -> new ResourceNotFoundException(
                                                "Hospital not found"));

                if (!"ACTIVE".equals(hospital.getStatus())) {
                        throw new ConflictException("Hospital is not active");
                }

                requireHospitalRole(adminUserId, hospitalId, "ADMIN");

                HospitalMembership targetMembership = membershipRepository
                                .findByUserIdAndHospitalId(targetUserId, hospitalId)
                                .orElseThrow(() -> new ResourceNotFoundException(
                                                "Hospital membership not found"));

                if (!HospitalMembership.ACTIVE.equals(targetMembership.getStatus())) {
                        throw new ConflictException(
                                        "Only active memberships can be revoked");
                }

                boolean targetIsAdmin = targetMembership.getRoles()
                                .stream()
                                .anyMatch(role -> role.getName().equals("ADMIN"));

                if (targetIsAdmin) {
                        long activeAdminCount = membershipRepository.countActiveAdminsByHospitalId(hospitalId);

                        if (activeAdminCount <= 1) {
                                throw new ConflictException(
                                                "Cannot revoke the last active hospital administrator");
                        }
                }

                targetMembership.revoke();

                return toStaffResponse(
                                membershipRepository.save(targetMembership));
        }
        // --------------------------------------------------
// GET USER HOSPITALS
// --------------------------------------------------

@Transactional(readOnly = true)
public List<UserHospitalResponse> getUserHospitals(Long userId) {

    return membershipRepository.findAllByUserId(userId)
            .stream()
            .map(membership -> new UserHospitalResponse(
                    membership.getHospital().getId(),
                    membership.getHospital().getName(),
                    membership.getHospital().getStatus(),
                    membership.getStatus(),
                    membership.getRoles()
                            .stream()
                            .map(Role::getName)
                            .collect(Collectors.toUnmodifiableSet())
            ))
            .toList();
}

        // --------------------------------------------------
        // PRIVATE HELPERS
        // --------------------------------------------------

        private Hospital getActiveHospital(Long hospitalId) {

                Hospital hospital = hospitalRepository.findById(hospitalId)
                                .orElseThrow(() -> new ResourceNotFoundException(
                                                "Hospital not found"));

                if (!"ACTIVE".equals(hospital.getStatus())) {
                        throw new ConflictException(
                                        "Hospital is not active");
                }

                return hospital;
        }

        private HospitalStaffResponse toStaffResponse(
                        HospitalMembership membership) {

                return new HospitalStaffResponse(
                                membership.getId(),
                                membership.getUser().getId(),
                                membership.getUser().getFullName(),
                                membership.getUser().getEmail(),
                                membership.getRoles()
                                                .stream()
                                                .map(Role::getName)
                                                .collect(Collectors.toUnmodifiableSet()),
                                membership.getStatus(),
                                membership.getCreatedAt());
        }
}
