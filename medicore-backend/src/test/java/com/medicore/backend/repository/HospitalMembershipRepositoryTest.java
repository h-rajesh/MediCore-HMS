
package com.medicore.backend.repository;

import com.medicore.backend.entity.Hospital;
import com.medicore.backend.entity.HospitalMembership;
import com.medicore.backend.entity.Role;
import com.medicore.backend.entity.User;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
class HospitalMembershipRepositoryTest {

    @Autowired
    private HospitalMembershipRepository membershipRepository;

    @Autowired
    private EntityManager entityManager;

    // Test 1: Active membership is found for the correct hospital.
    @Test
    void activeMembershipCanBeFoundForCorrectHospital() {

        User user = createUser();
        Hospital hospital = createHospital(user);

        Role adminRole = createRole("ADMIN");

        HospitalMembership membership =
                new HospitalMembership(user, hospital);

        membership.addRole(adminRole);
        membership.activate();

        entityManager.persist(membership);
        entityManager.flush();
        entityManager.clear();

        Optional<HospitalMembership> result =
                membershipRepository
                        .findByUserIdAndHospitalIdAndStatus(
                                user.getId(),
                                hospital.getId(),
                                "ACTIVE"
                        );

        assertTrue(result.isPresent());
        assertEquals("ACTIVE", result.get().getStatus());
        assertEquals(user.getId(), result.get().getUser().getId());
        assertEquals(
                hospital.getId(),
                result.get().getHospital().getId()
        );
    }

    // Test 2: Pending membership is not returned as active.
    @Test
    void pendingMembershipIsNotReturnedAsActive() {

        User user = createUser();
        Hospital hospital = createHospital(user);

        HospitalMembership membership =
                new HospitalMembership(user, hospital);

        entityManager.persist(membership);
        entityManager.flush();
        entityManager.clear();

        Optional<HospitalMembership> result =
                membershipRepository
                        .findByUserIdAndHospitalIdAndStatus(
                                user.getId(),
                                hospital.getId(),
                                "ACTIVE"
                        );

        assertFalse(result.isPresent());

        Optional<HospitalMembership> pendingResult =
                membershipRepository
                        .findByUserIdAndHospitalIdAndStatus(
                                user.getId(),
                                hospital.getId(),
                                "PENDING"
                        );

        assertTrue(pendingResult.isPresent());
        assertEquals("PENDING", pendingResult.get().getStatus());
    }

    // Test 3: Membership in Hospital A is not returned for Hospital B.
    @Test
    void membershipForAnotherHospitalIsNotReturned() {

        User user = createUser();

        Hospital hospitalA = createHospital(user);
        Hospital hospitalB = createHospital(user);

        Role adminRole = createRole("ADMIN");

        HospitalMembership membership =
                new HospitalMembership(user, hospitalA);

        membership.addRole(adminRole);
        membership.activate();

        entityManager.persist(membership);
        entityManager.flush();
        entityManager.clear();

        Optional<HospitalMembership> result =
                membershipRepository
                        .findByUserIdAndHospitalIdAndStatus(
                                user.getId(),
                                hospitalB.getId(),
                                "ACTIVE"
                        );

        assertFalse(result.isPresent());

        Optional<HospitalMembership> hospitalAResult =
                membershipRepository
                        .findByUserIdAndHospitalIdAndStatus(
                                user.getId(),
                                hospitalA.getId(),
                                "ACTIVE"
                        );

        assertTrue(hospitalAResult.isPresent());
    }

    // Test 4: One user can have different roles in different hospitals.
    @Test
    void sameUserCanHaveDifferentRolesInDifferentHospitals() {

        User user = createUser();

        Hospital hospitalA = createHospital(user);
        Hospital hospitalB = createHospital(user);

        Role adminRole = createRole("ADMIN");
        Role receptionistRole = createRole("RECEPTIONIST");

        HospitalMembership membershipA =
                new HospitalMembership(user, hospitalA);

        membershipA.addRole(adminRole);
        membershipA.activate();

        HospitalMembership membershipB =
                new HospitalMembership(user, hospitalB);

        membershipB.addRole(receptionistRole);
        membershipB.activate();

        entityManager.persist(membershipA);
        entityManager.persist(membershipB);

        entityManager.flush();
        entityManager.clear();

        Optional<HospitalMembership> resultA =
                membershipRepository
                        .findByUserIdAndHospitalIdAndStatus(
                                user.getId(),
                                hospitalA.getId(),
                                "ACTIVE"
                        );

        Optional<HospitalMembership> resultB =
                membershipRepository
                        .findByUserIdAndHospitalIdAndStatus(
                                user.getId(),
                                hospitalB.getId(),
                                "ACTIVE"
                        );

        assertTrue(resultA.isPresent());
        assertTrue(resultB.isPresent());

        assertTrue(
                resultA.get().getRoles().stream()
                        .anyMatch(role ->
                                role.getName().equals("ADMIN"))
        );

        assertTrue(
                resultB.get().getRoles().stream()
                        .anyMatch(role ->
                                role.getName().equals("RECEPTIONIST"))
        );

        assertFalse(
                resultB.get().getRoles().stream()
                        .anyMatch(role ->
                                role.getName().equals("ADMIN"))
        );
    }

    // Helper: create a test user.
    private User createUser() {

        String uniqueId = UUID.randomUUID().toString();

        User user = new User(
                "Test User",
                "test-" + uniqueId + "@medicore.local",
                "TestPassword123!"
        );

        entityManager.persist(user);
        entityManager.flush();

        return user;
    }

    // Helper: create a test hospital.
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
                applicant
        );

        entityManager.persist(hospital);
        entityManager.flush();

        return hospital;
    }

    // Helper: create and persist a hospital role.
    private Role createRole(String roleName) {

        Role role = entityManager.createQuery(
                        "SELECT r FROM Role r WHERE r.name = :name",
                        Role.class)
                .setParameter("name", roleName)
                .getResultStream()
                .findFirst()
                .orElseGet(() -> {
                    Role newRole = new Role(roleName);
                    entityManager.persist(newRole);
                    entityManager.flush();
                    return newRole;
                });

        return role;
    }
}
