package com.medicore.backend.service;

import com.medicore.backend.entity.Hospital;
import com.medicore.backend.entity.HospitalMembership;
import com.medicore.backend.entity.Role;
import com.medicore.backend.entity.User;

import com.medicore.backend.exception.BadRequestException;
import com.medicore.backend.exception.ConflictException;

import com.medicore.backend.repository.HospitalMembershipRepository;
import com.medicore.backend.repository.HospitalRepository;
import com.medicore.backend.repository.RoleRepository;
import com.medicore.backend.repository.UserRepository;


import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class HospitalMembershipServiceTest {

        @Mock
        private HospitalMembershipRepository membershipRepository;

        @Mock
        private HospitalRepository hospitalRepository;

        @Mock
        private UserRepository userRepository;

        @Mock
        private RoleRepository roleRepository;

        @InjectMocks
        private HospitalMembershipService membershipService;

        // --------------------------------------------------
        // SHARED HELPERS
        // --------------------------------------------------

        private void mockAdminAccess(Long adminId, Long hospitalId) {

                Role adminRole = mock(Role.class);
                when(adminRole.getName()).thenReturn("ADMIN");

                HospitalMembership adminMembership = mock(HospitalMembership.class);

                when(adminMembership.getRoles())
                                .thenReturn(Set.of(adminRole));

                when(membershipRepository.findByUserIdAndHospitalIdAndStatus(
                                adminId, hospitalId, HospitalMembership.ACTIVE))
                                .thenReturn(Optional.of(adminMembership));
        }

        private void mockActiveHospital(Long hospitalId) {

                Hospital hospital = mock(Hospital.class);
                when(hospital.getStatus()).thenReturn("ACTIVE");

                when(hospitalRepository.findById(hospitalId))
                                .thenReturn(Optional.of(hospital));
        }
        // --------------------------------------------------
        // AUTHORIZATION TESTS
        // --------------------------------------------------

        @Test
        void activeAdminCanAccessOwnHospital() {

                Role adminRole = mock(Role.class);
                when(adminRole.getName()).thenReturn("ADMIN");

                HospitalMembership membership = mock(HospitalMembership.class);
                when(membership.getRoles()).thenReturn(Set.of(adminRole));

                when(membershipRepository.findByUserIdAndHospitalIdAndStatus(
                                1L, 10L, HospitalMembership.ACTIVE))
                                .thenReturn(Optional.of(membership));

                HospitalMembership result = membershipService.requireHospitalRole(1L, 10L, "ADMIN");

                assertNotNull(result);
                assertEquals(membership, result);
        }

        @Test
        void userWithoutMembershipCannotAccessHospital() {

                when(membershipRepository.findByUserIdAndHospitalIdAndStatus(
                                1L, 10L, HospitalMembership.ACTIVE))
                                .thenReturn(Optional.empty());

                assertThrows(
                                SecurityException.class,
                                () -> membershipService.requireActiveMembership(1L, 10L));
        }

        @Test
        void membershipInAnotherHospitalDoesNotGrantAccess() {

                HospitalMembership membership = mock(HospitalMembership.class);

                when(membershipRepository.findByUserIdAndHospitalIdAndStatus(
                                1L, 10L, HospitalMembership.ACTIVE))
                                .thenReturn(Optional.of(membership));

                when(membershipRepository.findByUserIdAndHospitalIdAndStatus(
                                1L, 20L, HospitalMembership.ACTIVE))
                                .thenReturn(Optional.empty());

                assertNotNull(
                                membershipService.requireActiveMembership(1L, 10L));

                assertThrows(
                                SecurityException.class,
                                () -> membershipService.requireActiveMembership(1L, 20L));
        }

        @Test
        void pendingMembershipCannotAccessHospital() {

                when(membershipRepository.findByUserIdAndHospitalIdAndStatus(
                                1L, 10L, HospitalMembership.ACTIVE))
                                .thenReturn(Optional.empty());

                assertThrows(
                                SecurityException.class,
                                () -> membershipService.requireActiveMembership(1L, 10L));
        }

        @Test
        void receptionistCannotAccessAdminFeatures() {

                Role receptionistRole = mock(Role.class);
                when(receptionistRole.getName()).thenReturn("RECEPTIONIST");

                HospitalMembership membership = mock(HospitalMembership.class);
                when(membership.getRoles()).thenReturn(Set.of(receptionistRole));

                when(membershipRepository.findByUserIdAndHospitalIdAndStatus(
                                1L, 10L, HospitalMembership.ACTIVE))
                                .thenReturn(Optional.of(membership));

                assertThrows(
                                SecurityException.class,
                                () -> membershipService.requireHospitalRole(
                                                1L, 10L, "ADMIN"));
        }

        // --------------------------------------------------
        // ADD STAFF TESTS
        // --------------------------------------------------

        @Test
        void adminCanAddDoctorToActiveHospital() {

                mockAdminAccess(1L, 10L);
                mockActiveHospital(10L);

                User staffUser = mock(User.class);
                when(staffUser.getId()).thenReturn(2L);
                when(staffUser.isActive()).thenReturn(true);
                when(staffUser.getFullName()).thenReturn("Test Doctor");
                when(staffUser.getEmail()).thenReturn("doctor@test.com");

                when(userRepository.findByEmail("doctor@test.com"))
                                .thenReturn(Optional.of(staffUser));

                when(membershipRepository.findByUserIdAndHospitalId(2L, 10L))
                                .thenReturn(Optional.empty());

                Role doctorRole = mock(Role.class);
                when(doctorRole.getName()).thenReturn("DOCTOR");

                when(roleRepository.findByName("DOCTOR"))
                                .thenReturn(Optional.of(doctorRole));

                when(membershipRepository.save(any(HospitalMembership.class)))
                                .thenAnswer(invocation -> invocation.getArgument(0));

                var result = membershipService.addStaff(
                                1L, 10L, " Doctor@Test.com ", "doctor");

                assertNotNull(result);
                assertEquals(2L, result.userId());
                assertEquals("doctor@test.com", result.email());
                assertEquals(Set.of("DOCTOR"), result.roles());
                assertEquals(
                                HospitalMembership.PENDING,
                                result.membershipStatus());

                verify(membershipRepository).save(any(HospitalMembership.class));
        }

        @Test
        void addStaffRejectsInvalidRole() {

                mockAdminAccess(1L, 10L);
                mockActiveHospital(10L);

                assertThrows(
                                BadRequestException.class,
                                () -> membershipService.addStaff(
                                                1L, 10L, "staff@test.com", "ADMIN"));

                verify(userRepository, never()).findByEmail(any());
                verify(membershipRepository, never()).save(any());
        }

        @Test
        void adminCanReinviteRevokedStaffMember() {

                Long adminId = 1L;
                Long hospitalId = 10L;

                mockAdminAccess(adminId, hospitalId);
                mockActiveHospital(hospitalId);

                User staffUser = mock(User.class);

                when(staffUser.getId()).thenReturn(2L);
                when(staffUser.isActive()).thenReturn(true);
                when(staffUser.getFullName()).thenReturn("Test Doctor");
                when(staffUser.getEmail()).thenReturn("doctor@test.com");

                when(userRepository.findByEmail("doctor@test.com"))
                                .thenReturn(Optional.of(staffUser));

                Role oldRole = mock(Role.class);

                Hospital hospital = mock(Hospital.class);

                HospitalMembership existingMembership = new HospitalMembership(staffUser, hospital);

                existingMembership.addRole(oldRole);
                existingMembership.activate();
                existingMembership.revoke();

                when(membershipRepository.findByUserIdAndHospitalId(2L, 10L))
                                .thenReturn(Optional.of(existingMembership));

                Role newRole = mock(Role.class);
                when(newRole.getName()).thenReturn("DOCTOR");

                when(roleRepository.findByName("DOCTOR"))
                                .thenReturn(Optional.of(newRole));

                when(membershipRepository.save(any(HospitalMembership.class)))
                                .thenAnswer(invocation -> invocation.getArgument(0));

                var result = membershipService.addStaff(
                                adminId,
                                hospitalId,
                                "doctor@test.com",
                                "DOCTOR");

                assertEquals(2L, result.userId());
                assertEquals(HospitalMembership.PENDING, result.membershipStatus());
                assertEquals(Set.of("DOCTOR"), result.roles());

                assertEquals(HospitalMembership.PENDING, existingMembership.getStatus());
                assertTrue(existingMembership.getRoles().contains(newRole));
                assertFalse(existingMembership.getRoles().contains(oldRole));

                verify(membershipRepository).save(existingMembership);
        }

        @Test
        void addStaffRejectsDuplicateMembership() {

                mockAdminAccess(1L, 10L);
                mockActiveHospital(10L);

                User staffUser = mock(User.class);
                when(staffUser.getId()).thenReturn(2L);
                when(staffUser.isActive()).thenReturn(true);

                when(userRepository.findByEmail("doctor@test.com"))
                                .thenReturn(Optional.of(staffUser));

                HospitalMembership existingMembership = mock(HospitalMembership.class);

                when(existingMembership.getStatus())
                                .thenReturn(HospitalMembership.PENDING);

                when(membershipRepository.findByUserIdAndHospitalId(2L, 10L))
                                .thenReturn(Optional.of(existingMembership));

                assertThrows(
                                ConflictException.class,
                                () -> membershipService.addStaff(
                                                1L, 10L, "doctor@test.com", "DOCTOR"));

                verify(roleRepository, never()).findByName(any());
                verify(membershipRepository, never()).save(any());
        }

        // --------------------------------------------------
        // ACCEPT MEMBERSHIP TESTS
        // --------------------------------------------------

        @Test
        void activeUserCanAcceptPendingMembership() {

                User user = mock(User.class);
                when(user.isActive()).thenReturn(true);
                when(user.getId()).thenReturn(2L);
                when(user.getFullName()).thenReturn("Test Doctor");
                when(user.getEmail()).thenReturn("doctor@test.com");

                Hospital hospital = mock(Hospital.class);
                when(hospital.getStatus()).thenReturn("ACTIVE");

                Role doctorRole = mock(Role.class);
                when(doctorRole.getName()).thenReturn("DOCTOR");

                HospitalMembership membership = new HospitalMembership(user, hospital);

                membership.addRole(doctorRole);

                when(userRepository.findById(2L))
                                .thenReturn(Optional.of(user));

                when(hospitalRepository.findById(10L))
                                .thenReturn(Optional.of(hospital));

                when(membershipRepository.findByUserIdAndHospitalId(2L, 10L))
                                .thenReturn(Optional.of(membership));

                when(membershipRepository.save(any(HospitalMembership.class)))
                                .thenAnswer(invocation -> invocation.getArgument(0));

                var result = membershipService.acceptMembership(2L, 10L);

                assertEquals(2L, result.userId());
                assertEquals("Test Doctor", result.fullName());
                assertEquals(
                                HospitalMembership.ACTIVE,
                                result.membershipStatus());
                assertEquals(Set.of("DOCTOR"), result.roles());

                verify(membershipRepository).save(membership);
        }

        @Test
        void userCannotAcceptNonPendingMembership() {

                User user = mock(User.class);
                when(user.isActive()).thenReturn(true);

                Hospital hospital = mock(Hospital.class);
                when(hospital.getStatus()).thenReturn("ACTIVE");

                HospitalMembership membership = mock(HospitalMembership.class);
                when(membership.getStatus())
                                .thenReturn(HospitalMembership.ACTIVE);

                when(userRepository.findById(2L))
                                .thenReturn(Optional.of(user));

                when(hospitalRepository.findById(10L))
                                .thenReturn(Optional.of(hospital));

                when(membershipRepository.findByUserIdAndHospitalId(2L, 10L))
                                .thenReturn(Optional.of(membership));

                assertThrows(
                                ConflictException.class,
                                () -> membershipService.acceptMembership(2L, 10L));

                verify(membership, never()).activate();
                verify(membershipRepository, never()).save(any());
        }

        // --------------------------------------------------
        // LIST STAFF TESTS
        // --------------------------------------------------

        @Test
        void adminCanListHospitalStaff() {

                mockAdminAccess(1L, 10L);
                mockActiveHospital(10L);

                User staffUser = mock(User.class);
                when(staffUser.getId()).thenReturn(2L);
                when(staffUser.getFullName()).thenReturn("Test Doctor");
                when(staffUser.getEmail()).thenReturn("doctor@test.com");

                Role doctorRole = mock(Role.class);
                when(doctorRole.getName()).thenReturn("DOCTOR");

                HospitalMembership membership = mock(HospitalMembership.class);

                when(membership.getId()).thenReturn(100L);
                when(membership.getUser()).thenReturn(staffUser);
                when(membership.getRoles()).thenReturn(Set.of(doctorRole));
                when(membership.getStatus()).thenReturn(HospitalMembership.ACTIVE);

                when(membershipRepository.findAllByHospitalId(10L))
                                .thenReturn(List.of(membership));

                var result = membershipService.getHospitalStaff(1L, 10L);

                assertEquals(1, result.size());
                assertEquals(100L, result.get(0).membershipId());
                assertEquals(2L, result.get(0).userId());
                assertEquals("Test Doctor", result.get(0).fullName());
                assertEquals("doctor@test.com", result.get(0).email());
                assertEquals(Set.of("DOCTOR"), result.get(0).roles());
                assertEquals(
                                HospitalMembership.ACTIVE,
                                result.get(0).membershipStatus());
        }
        @Test
void doctorCannotListHospitalStaff() {

    Role doctorRole = mock(Role.class);
    when(doctorRole.getName()).thenReturn("DOCTOR");

    HospitalMembership doctorMembership = mock(HospitalMembership.class);
    when(doctorMembership.getRoles()).thenReturn(Set.of(doctorRole));

    when(membershipRepository.findByUserIdAndHospitalIdAndStatus(
            2L, 10L, HospitalMembership.ACTIVE))
            .thenReturn(Optional.of(doctorMembership));

    assertThrows(
            SecurityException.class,
            () -> membershipService.getHospitalStaff(2L, 10L)
    );

    verify(membershipRepository, never()).findAllByHospitalId(any());
}

        // --------------------------------------------------
        // REVOKE STAFF TESTS
        // --------------------------------------------------

        @Test
        void adminCanRevokeActiveDoctorMembership() {

                mockAdminAccess(1L, 10L);
                Hospital lockedHospital = mock(Hospital.class);

                when(lockedHospital.getStatus()).thenReturn("ACTIVE");

                when(hospitalRepository.findByIdForUpdate(10L))
                                .thenReturn(Optional.of(lockedHospital));

                User targetUser = mock(User.class);
                when(targetUser.getId()).thenReturn(2L);
                when(targetUser.getFullName()).thenReturn("Test Doctor");
                when(targetUser.getEmail()).thenReturn("doctor@test.com");

                Hospital hospital = mock(Hospital.class);

                Role doctorRole = mock(Role.class);
                when(doctorRole.getName()).thenReturn("DOCTOR");

                HospitalMembership targetMembership = new HospitalMembership(targetUser, hospital);

                targetMembership.addRole(doctorRole);
                targetMembership.activate();

                when(membershipRepository.findByUserIdAndHospitalId(2L, 10L))
                                .thenReturn(Optional.of(targetMembership));

                when(membershipRepository.save(any(HospitalMembership.class)))
                                .thenAnswer(invocation -> invocation.getArgument(0));

                var result = membershipService.revokeMembership(1L, 10L, 2L);

                assertEquals(2L, result.userId());
                assertEquals("Test Doctor", result.fullName());
                assertEquals(
                                HospitalMembership.REVOKED,
                                result.membershipStatus());

                verify(membershipRepository).save(targetMembership);
        }

        @Test
        void adminCannotRevokeOwnMembership() {

                assertThrows(
                                ConflictException.class,
                                () -> membershipService.revokeMembership(1L, 10L, 1L));

                verifyNoInteractions(
                                membershipRepository,
                                hospitalRepository);
        }
}
