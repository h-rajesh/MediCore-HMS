
package com.medicore.backend.controller;

import com.medicore.backend.entity.Hospital;
import com.medicore.backend.entity.HospitalMembership;
import com.medicore.backend.entity.Role;
import com.medicore.backend.entity.User;
import com.medicore.backend.service.PlatformUserAdminService;

import jakarta.persistence.EntityManager;
import com.medicore.backend.exception.ConflictException;

import com.medicore.backend.entity.PlatformRole;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.medicore.backend.dto.PlatformUserStatusResponse;
import com.medicore.backend.repository.UserRepository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class PlatformUserAdminControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private PlatformUserAdminService platformUserAdminService;

    @Autowired
    private UserRepository userRepository;

    @Test
    void superAdminCanDeactivateUser() throws Exception {

        User admin = createSuperAdmin();
        User target = createUser();

        mockMvc.perform(patch(
                "/api/platform/users/{userId}/deactivate",
                target.getId())
                .with(jwt()
                        .jwt(token -> token
                                .subject(admin.getEmail())
                                .claim("userId", admin.getId())
                                .claim("platformRoles", List.of("SUPER_ADMIN")))
                        .authorities(new SimpleGrantedAuthority("ROLE_SUPER_ADMIN")))
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(target.getId()))
                .andExpect(jsonPath("$.active").value(false))
                .andExpect(jsonPath("$.message")
                        .value("Account deactivated successfully"));
    }

    @Test
void deactivatedSuperAdminCannotUsePreviouslyIssuedJwt() throws Exception {

    User adminA = createSuperAdmin();
    User adminB = createSuperAdmin();
    User target = createUser();

    // Admin B deactivates Admin A.
    mockMvc.perform(patch(
            "/api/platform/users/{userId}/deactivate",
            adminA.getId())
            .with(jwt()
                    .jwt(token -> token
                            .subject(adminB.getEmail())
                            .claim("userId", adminB.getId())
                            .claim("platformRoles", List.of("SUPER_ADMIN")))
                    .authorities(
                            new SimpleGrantedAuthority("ROLE_SUPER_ADMIN")))
            .contentType(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk());

    // Ensure the next request reloads the account from the database.
    entityManager.flush();
    entityManager.clear();

    // Admin A reuses the old JWT after being deactivated.
    mockMvc.perform(patch(
            "/api/platform/users/{userId}/deactivate",
            target.getId())
            .with(jwt()
                    .jwt(token -> token
                            .subject(adminA.getEmail())
                            .claim("userId", adminA.getId())
                            .claim("platformRoles", List.of("SUPER_ADMIN")))
                    .authorities(
                            new SimpleGrantedAuthority("ROLE_SUPER_ADMIN")))
            .contentType(MediaType.APPLICATION_JSON))
            .andExpect(status().isForbidden());
}

  @Test
void lastActiveSuperAdminCannotBeDeactivated() {

    User actingAdmin = createSuperAdmin();
    User targetAdmin = createSuperAdmin();

    // Leave only one active SUPER_ADMIN.
    targetAdmin.deactivate();
    entityManager.flush();

    org.junit.jupiter.api.Assertions.assertThrows(
            ConflictException.class,
            () -> platformUserAdminService.deactivateUser(
                    actingAdmin.getId(),
                    actingAdmin.getId()
            )
    );
}

    @Test
    void superAdminCanReactivateUser() throws Exception {

        User admin = createSuperAdmin();
        User target = createUser();

        target.deactivate();
        entityManager.flush();

        mockMvc.perform(patch(
                "/api/platform/users/{userId}/activate",
                target.getId())
                .with(jwt()
                        .jwt(token -> token
                                .subject(admin.getEmail())
                                .claim("userId", admin.getId())
                                .claim("platformRoles", List.of("SUPER_ADMIN")))
                        .authorities(new SimpleGrantedAuthority("ROLE_SUPER_ADMIN")))
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(target.getId()))
                .andExpect(jsonPath("$.active").value(true))
                .andExpect(jsonPath("$.message")
                        .value("Account activated successfully"));
    }

    @Test
    void hospitalAdminCannotDeactivateGlobalUser() throws Exception {

        User hospitalAdmin = createUser();
        User target = createUser();

        Hospital hospital = createHospital(hospitalAdmin);
        createHospitalMembership(hospitalAdmin, hospital, "ADMIN");

        mockMvc.perform(patch(
                "/api/platform/users/{userId}/deactivate",
                target.getId())
                .with(jwt()
                        .jwt(token -> token
                                .subject(hospitalAdmin.getEmail())
                                .claim("userId", hospitalAdmin.getId())
                                .claim("platformRoles", List.of()))
                        .authorities(List.of()))
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isForbidden());
    }

    @Test
    void regularUserCannotActivateAnotherUserThroughService() {

        User regularUser = createUser();
        User target = createUser();

        target.deactivate();
        entityManager.flush();

        org.junit.jupiter.api.Assertions.assertThrows(
                SecurityException.class,
                () -> platformUserAdminService.activateUser(
                        regularUser.getId(),
                        target.getId()));
    }

    @Test
    void superAdminCannotDeactivateOwnAccount() throws Exception {

        User admin = createSuperAdmin();

        mockMvc.perform(patch(
                "/api/platform/users/{userId}/deactivate",
                admin.getId())
                .with(jwt()
                        .jwt(token -> token
                                .subject(admin.getEmail())
                                .claim("userId", admin.getId())
                                .claim("platformRoles", List.of("SUPER_ADMIN")))
                        .authorities(new SimpleGrantedAuthority("ROLE_SUPER_ADMIN")))
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message")
                        .value("You cannot deactivate your own account"));
    }

    @Test
    void superAdminCanDeactivateAnotherWhenTwoAdminsExist() {

        User targetAdmin = createSuperAdmin();
        User actingAdmin = createSuperAdmin();

        PlatformUserStatusResponse response = platformUserAdminService.deactivateUser(
                actingAdmin.getId(),
                targetAdmin.getId());

        assertFalse(response.active());

        assertEquals(
                1L,
                userRepository.countActiveUsersWithPlatformRole("SUPER_ADMIN"));
    }

    @Test
    void regularUserCannotDeactivateAnotherUserThroughService() {

        User regularUser = createUser();
        User target = createUser();

        org.junit.jupiter.api.Assertions.assertThrows(
                SecurityException.class,
                () -> platformUserAdminService.deactivateUser(
                        regularUser.getId(),
                        target.getId()));
    }

    @Test
    void inactiveSuperAdminCannotDeactivateUsers() {

        User admin = createSuperAdmin();
        User target = createUser();

        admin.deactivate();
        entityManager.flush();

        org.junit.jupiter.api.Assertions.assertThrows(
                SecurityException.class,
                () -> platformUserAdminService.deactivateUser(
                        admin.getId(),
                        target.getId()));
    }

    @Test
    void unknownUserCannotBeDeactivated() throws Exception {

        User admin = createSuperAdmin();

        Long unknownUserId = 999999L;

        mockMvc.perform(patch(
                "/api/platform/users/{userId}/deactivate",
                unknownUserId)
                .with(jwt()
                        .jwt(token -> token
                                .subject(admin.getEmail())
                                .claim("userId", admin.getId())
                                .claim("platformRoles", List.of("SUPER_ADMIN")))
                        .authorities(new SimpleGrantedAuthority("ROLE_SUPER_ADMIN")))
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound());
    }

    private User createUser() {

        String uniqueId = UUID.randomUUID().toString();

        User user = new User(
                "Platform Test User",
                "platform-" + uniqueId + "@medicore.local",
                "TestPassword123!");

        entityManager.persist(user);
        entityManager.flush();

        return user;
    }

    private User createSuperAdmin() {

        User user = createUser();

        PlatformRole superAdminRole = entityManager.createQuery(
                "SELECT r FROM PlatformRole r WHERE r.name = :name",
                PlatformRole.class)
                .setParameter("name", "SUPER_ADMIN")
                .getSingleResult();

        user.addPlatformRole(superAdminRole);

        entityManager.flush();

        return user;
    }

    private Hospital createHospital(User applicant) {

        String uniqueId = UUID.randomUUID().toString();

        Hospital hospital = new Hospital(
                "Test Hospital " + uniqueId.substring(0, 8),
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

    private void createHospitalMembership(
            User user,
            Hospital hospital,
            String roleName) {

        Role role = entityManager.createQuery(
                "SELECT r FROM Role r WHERE r.name = :name",
                Role.class)
                .setParameter("name", roleName)
                .getSingleResult();

        HospitalMembership membership = new HospitalMembership(user, hospital);

        membership.addRole(role);
        membership.activate();

        entityManager.persist(membership);
        entityManager.flush();
    }
}
