
package com.medicore.backend.service;

import com.medicore.backend.entity.Hospital;
import com.medicore.backend.entity.HospitalMembership;
import com.medicore.backend.entity.Role;
import com.medicore.backend.entity.User;
import com.medicore.backend.exception.ConflictException;
import com.medicore.backend.repository.HospitalMembershipRepository;
import com.medicore.backend.repository.HospitalRepository;
import com.medicore.backend.repository.RoleRepository;
import com.medicore.backend.repository.UserRepository;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("mysql-test")
class HospitalMembershipConcurrencyTest {

    @Autowired
    private HospitalMembershipService membershipService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private HospitalRepository hospitalRepository;

    @Autowired
    private HospitalMembershipRepository membershipRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Test
    void concurrentRevocationCannotRemoveLastHospitalAdmin()
            throws Exception {

        TransactionTemplate transactionTemplate =
                new TransactionTemplate(transactionManager);

        Long[] ids = transactionTemplate.execute(status -> {

            Role adminRole = roleRepository.findByName("ADMIN")
                    .orElseThrow();

            String uniqueId = UUID.randomUUID().toString();

            User adminA = userRepository.saveAndFlush(
                    new User(
                            "Hospital Admin A",
                            "admin-a-" + uniqueId + "@medicore.local",
                            "TestPassword123!"
                    )
            );

            User adminB = userRepository.saveAndFlush(
                    new User(
                            "Hospital Admin B",
                            "admin-b-" + uniqueId + "@medicore.local",
                            "TestPassword123!"
                    )
            );

            Hospital hospital = new Hospital(
                    "Concurrency Test Hospital",
                    "TEST-" + uniqueId,
                    "hospital-" + uniqueId + "@medicore.local",
                    "9999999999",
                    "Test Address",
                    "Hyderabad",
                    "Telangana",
                    "India",
                    adminA
            );

            hospital.approve();

            hospital = hospitalRepository.saveAndFlush(hospital);

            HospitalMembership membershipA =
                    new HospitalMembership(adminA, hospital);

            membershipA.addRole(adminRole);
            membershipA.activate();

            membershipRepository.saveAndFlush(membershipA);

            HospitalMembership membershipB =
                    new HospitalMembership(adminB, hospital);

            membershipB.addRole(adminRole);
            membershipB.activate();

            membershipRepository.saveAndFlush(membershipB);

            return new Long[] {
                    adminA.getId(),
                    adminB.getId(),
                    hospital.getId()
            };
        });

        assertNotNull(ids);

        Long adminAId = ids[0];
        Long adminBId = ids[1];
        Long hospitalId = ids[2];

        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);

        ExecutorService executor = Executors.newFixedThreadPool(2);

        try {
            Future<Boolean> firstAttempt = executor.submit(() -> {

                ready.countDown();
                start.await();

                try {
                    membershipService.revokeMembership(
                            adminAId,
                            hospitalId,
                            adminBId
                    );
                    return true;

                } catch (ConflictException | SecurityException exception) {
                    return false;
                }
            });

            Future<Boolean> secondAttempt = executor.submit(() -> {

                ready.countDown();
                start.await();

                try {
                    membershipService.revokeMembership(
                            adminBId,
                            hospitalId,
                            adminAId
                    );
                    return true;

                } catch (ConflictException | SecurityException exception) {
                    return false;
                }
            });

            assertTrue(
                    ready.await(10, TimeUnit.SECONDS),
                    "Both workers must be ready"
            );

            start.countDown();

            boolean firstSucceeded =
                    firstAttempt.get(30, TimeUnit.SECONDS);

            boolean secondSucceeded =
                    secondAttempt.get(30, TimeUnit.SECONDS);

            assertNotEquals(
                    firstSucceeded,
                    secondSucceeded,
                    "Exactly one administrator revocation should succeed"
            );

            long activeAdmins =
                    membershipRepository.countActiveAdminsByHospitalId(
                            hospitalId
                    );

            assertEquals(
                    1L,
                    activeAdmins,
                    "The hospital must retain exactly one active administrator"
            );

        } finally {
            executor.shutdownNow();
        }
    }
}
