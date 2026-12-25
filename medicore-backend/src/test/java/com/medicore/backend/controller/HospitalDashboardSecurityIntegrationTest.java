
package com.medicore.backend.controller;

import com.medicore.backend.entity.Hospital;
import com.medicore.backend.entity.HospitalMembership;
import com.medicore.backend.entity.Role;
import com.medicore.backend.entity.User;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class HospitalDashboardSecurityIntegrationTest {

        @Autowired
        private MockMvc mockMvc;

        @Autowired
        private EntityManager entityManager;

        // 1. An active ADMIN can access their own hospital dashboard.
        @Test
        void activeAdminCanAccessOwnHospitalDashboard() throws Exception {

                User admin = createUser();
                Hospital hospital = createHospital(admin);

                createMembership(admin, hospital, "ADMIN", true);

                mockMvc.perform(get("/api/hospitals/{hospitalId}/dashboard",
                                hospital.getId())
                                .with(jwt().jwt(token -> token
                                                .subject(admin.getEmail())
                                                .claim("userId", admin.getId())
                                                .claim("platformRoles", List.of()))))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.hospitalId")
                                                .value(hospital.getId()))
                                .andExpect(jsonPath("$.hospitalName")
                                                .value(hospital.getName()))
                                .andExpect(jsonPath("$.hospitalStatus")
                                                .value("ACTIVE"))
                                .andExpect(jsonPath("$.totalMembers").value(1))
                                .andExpect(jsonPath("$.activeMembers").value(1))
                                .andExpect(jsonPath("$.pendingMembers").value(0));
        }

        // 2. A user without membership cannot access another hospital.
        @Test
        void userCannotAccessHospitalWithoutMembership() throws Exception {

                User user = createUser();
                User hospitalOwner = createUser();

                Hospital hospital = createHospital(hospitalOwner);

                mockMvc.perform(get("/api/hospitals/{hospitalId}/dashboard",
                                hospital.getId())
                                .with(jwt().jwt(token -> token
                                                .subject(user.getEmail())
                                                .claim("userId", user.getId())
                                                .claim("platformRoles", List.of()))))
                                .andExpect(status().isForbidden());
        }

        // 3. A PENDING membership cannot access the dashboard.
        @Test
        void pendingMemberCannotAccessDashboard() throws Exception {

                User user = createUser();
                Hospital hospital = createHospital(user);

                createMembership(user, hospital, "ADMIN", false);

                mockMvc.perform(get("/api/hospitals/{hospitalId}/dashboard",
                                hospital.getId())
                                .with(jwt().jwt(token -> token
                                                .subject(user.getEmail())
                                                .claim("userId", user.getId())
                                                .claim("platformRoles", List.of()))))
                                .andExpect(status().isForbidden());
        }

        // 4. An active RECEPTIONIST cannot access ADMIN-only dashboard.
        @Test
        void receptionistCannotAccessAdminDashboard() throws Exception {

                User receptionist = createUser();
                Hospital hospital = createHospital(receptionist);

                createMembership(
                                receptionist,
                                hospital,
                                "RECEPTIONIST",
                                true);

                mockMvc.perform(get("/api/hospitals/{hospitalId}/dashboard",
                                hospital.getId())
                                .with(jwt().jwt(token -> token
                                                .subject(receptionist.getEmail())
                                                .claim("userId", receptionist.getId())
                                                .claim("platformRoles", List.of()))))
                                .andExpect(status().isForbidden());
        }

        // 5. Hospital-specific roles must not leak between hospitals.
        @Test
        void hospitalRolesAreIsolatedBetweenTenants() throws Exception {

                User user = createUser();

                Hospital hospitalA = createHospital(user);
                Hospital hospitalB = createHospital(user);

                createMembership(user, hospitalA, "ADMIN", true);
                createMembership(user, hospitalB, "RECEPTIONIST", true);

                // ADMIN in Hospital A: allowed.
                mockMvc.perform(get("/api/hospitals/{hospitalId}/dashboard",
                                hospitalA.getId())
                                .with(jwt().jwt(token -> token
                                                .subject(user.getEmail())
                                                .claim("userId", user.getId())
                                                .claim("platformRoles", List.of()))))
                                .andExpect(status().isOk());

                // RECEPTIONIST in Hospital B: denied.
                mockMvc.perform(get("/api/hospitals/{hospitalId}/dashboard",
                                hospitalB.getId())
                                .with(jwt().jwt(token -> token
                                                .subject(user.getEmail())
                                                .claim("userId", user.getId())
                                                .claim("platformRoles", List.of()))))
                                .andExpect(status().isForbidden());
        }

        // 6. An active ADMIN can add a doctor to their hospital.
        @Test
        void adminCanAddDoctorThroughApi() throws Exception {

                User admin = createUser();
                User doctor = createUser();
                Hospital hospital = createHospital(admin);

                createMembership(admin, hospital, "ADMIN", true);

                mockMvc.perform(post("/api/hospitals/{hospitalId}/staff",
                                hospital.getId())
                                .with(jwt().jwt(token -> token
                                                .subject(admin.getEmail())
                                                .claim("userId", admin.getId())
                                                .claim("platformRoles", List.of())))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                                {
                                                  "email": "%s",
                                                  "role": "DOCTOR"
                                                }
                                                """.formatted(doctor.getEmail())))
                                .andExpect(status().isCreated())
                                .andExpect(jsonPath("$.userId").value(doctor.getId()))
                                .andExpect(jsonPath("$.email").value(doctor.getEmail()))
                                .andExpect(jsonPath("$.membershipStatus").value("PENDING"));
        }

        // 7. An active ADMIN can view their hospital staff.
        @Test
        void adminCanViewHospitalStaffThroughApi() throws Exception {

                User admin = createUser();
                User doctor = createUser();

                Hospital hospital = createHospital(admin);

                createMembership(admin, hospital, "ADMIN", true);
                createMembership(doctor, hospital, "DOCTOR", true);

                mockMvc.perform(get("/api/hospitals/{hospitalId}/staff",
                                hospital.getId())
                                .with(jwt().jwt(token -> token
                                                .subject(admin.getEmail())
                                                .claim("userId", admin.getId())
                                                .claim("platformRoles", List.of()))))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$").isArray())
                                .andExpect(jsonPath("$.length()").value(2));
        }

        // 8. An invited user can accept their own pending membership.
        @Test
        void invitedUserCanAcceptMembershipThroughApi() throws Exception {

                User admin = createUser();
                User doctor = createUser();

                Hospital hospital = createHospital(admin);

                createMembership(admin, hospital, "ADMIN", true);
                createMembership(doctor, hospital, "DOCTOR", false);

                mockMvc.perform(post(
                                "/api/hospitals/{hospitalId}/membership/accept",
                                hospital.getId())
                                .with(jwt().jwt(token -> token
                                                .subject(doctor.getEmail())
                                                .claim("userId", doctor.getId())
                                                .claim("platformRoles", List.of()))))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.userId").value(doctor.getId()))
                                .andExpect(jsonPath("$.membershipStatus").value("ACTIVE"));
        }

        // 9. An ADMIN can revoke an active staff membership.
        @Test
        void adminCanRevokeStaffThroughApi() throws Exception {

                User admin = createUser();
                User doctor = createUser();

                Hospital hospital = createHospital(admin);

                createMembership(admin, hospital, "ADMIN", true);
                createMembership(doctor, hospital, "DOCTOR", true);

                mockMvc.perform(delete(
                                "/api/hospitals/{hospitalId}/staff/{userId}",
                                hospital.getId(),
                                doctor.getId())
                                .with(jwt().jwt(token -> token
                                                .subject(admin.getEmail())
                                                .claim("userId", admin.getId())
                                                .claim("platformRoles", List.of()))))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.userId").value(doctor.getId()))
                                .andExpect(jsonPath("$.membershipStatus").value("REVOKED"));
        }

        // 10. Unauthenticated users cannot view staff.
        @Test
        void unauthenticatedUserCannotViewHospitalStaff() throws Exception {

                User admin = createUser();
                Hospital hospital = createHospital(admin);

                createMembership(admin, hospital, "ADMIN", true);

                mockMvc.perform(get("/api/hospitals/{hospitalId}/staff",
                                hospital.getId()))
                                .andExpect(status().isUnauthorized());
        }

        // 11. A receptionist cannot manage hospital staff.
        @Test
        void receptionistCannotManageHospitalStaff() throws Exception {

                User receptionist = createUser();
                Hospital hospital = createHospital(receptionist);

                createMembership(
                                receptionist,
                                hospital,
                                "RECEPTIONIST",
                                true);

                mockMvc.perform(get("/api/hospitals/{hospitalId}/staff",
                                hospital.getId())
                                .with(jwt().jwt(token -> token
                                                .subject(receptionist.getEmail())
                                                .claim("userId", receptionist.getId())
                                                .claim("platformRoles", List.of()))))
                                .andExpect(status().isForbidden());
        }

        @Test
        void invalidJwtCannotAccessHospitalStaff() throws Exception {

                mockMvc.perform(
                                get("/api/hospitals/1/staff")
                                                .header(
                                                                org.springframework.http.HttpHeaders.AUTHORIZATION,
                                                                "Bearer invalid.jwt.token"))
                                .andExpect(status().isUnauthorized());
        }

        // Helper: create a test user.
        private User createUser() {

                String uniqueId = UUID.randomUUID().toString();

                User user = new User(
                                "Integration Test User",
                                "test-" + uniqueId + "@medicore.local",
                                "TestPassword123!");

                entityManager.persist(user);
                entityManager.flush();

                return user;
        }

        // Helper: create an active hospital.
        private Hospital createHospital(User applicant) {

                String uniqueId = UUID.randomUUID().toString();

                Hospital hospital = new Hospital(
                                "Integration Hospital " + uniqueId.substring(0, 8),
                                "REG-" + uniqueId,
                                "hospital-" + uniqueId + "@medicore.local",
                                "9000000000",
                                "Test Address",
                                "Hyderabad",
                                "Telangana",
                                "India",
                                applicant);

                hospital.approve();

                entityManager.persist(hospital);
                entityManager.flush();

                return hospital;
        }

        // Helper: create a hospital-specific membership.
        private void createMembership(
                        User user,
                        Hospital hospital,
                        String roleName,
                        boolean activate) {

                Role role = entityManager.createQuery(
                                "SELECT r FROM Role r WHERE r.name = :name",
                                Role.class)
                                .setParameter("name", roleName)
                                .getSingleResult();

                HospitalMembership membership = new HospitalMembership(user, hospital);

                membership.addRole(role);

                if (activate) {
                        membership.activate();
                }

                entityManager.persist(membership);
                entityManager.flush();
        }
}
