
package com.medicore.backend.service;

import com.medicore.backend.entity.PlatformRole;
import com.medicore.backend.entity.User;
import com.medicore.backend.exception.ConflictException;
import com.medicore.backend.repository.PlatformRoleRepository;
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
class PlatformUserAdminConcurrencyTest {

    @Autowired
    private PlatformUserAdminService platformUserAdminService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PlatformRoleRepository platformRoleRepository;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Test
    void concurrentDeactivationCannotRemoveLastSuperAdmin()
            throws Exception {

        TransactionTemplate transactionTemplate = new TransactionTemplate(transactionManager);

        // Create two active SUPER_ADMIN accounts.
        Long[] adminIds = transactionTemplate.execute(status -> {

            PlatformRole superAdminRole = platformRoleRepository.findByName("SUPER_ADMIN")
                    .orElseThrow();

            User adminA = createSuperAdmin(superAdminRole);
            User adminB = createSuperAdmin(superAdminRole);

            return new Long[] { adminA.getId(), adminB.getId() };
        });

        assertNotNull(adminIds);

        Long adminAId = adminIds[0];
        Long adminBId = adminIds[1];

        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);

        ExecutorService executor = Executors.newFixedThreadPool(2);

        try {
            Future<Boolean> firstAttempt = executor.submit(() -> {
                ready.countDown();
                start.await();

                try {
                    platformUserAdminService.deactivateUser(
                            adminAId,
                            adminBId);
                    return true;
                } catch (ConflictException | SecurityException exception) {
                    return false;
                }
            });

            Future<Boolean> secondAttempt = executor.submit(() -> {
                ready.countDown();
                start.await();

                try {
                    platformUserAdminService.deactivateUser(
                            adminBId,
                            adminAId);
                    return true;
                } catch (ConflictException | SecurityException exception) {
                    return false;
                }
            });

            assertTrue(
                    ready.await(10, TimeUnit.SECONDS),
                    "Both workers must be ready");

            // Release both workers together.
            start.countDown();

            boolean firstSucceeded = firstAttempt.get(30, TimeUnit.SECONDS);

            boolean secondSucceeded = secondAttempt.get(30, TimeUnit.SECONDS);

            // Exactly one operation must succeed.
            assertNotEquals(
                    firstSucceeded,
                    secondSucceeded,
                    "Exactly one deactivation should succeed");

            // One active SUPER_ADMIN must remain.
            long activeAdmins = userRepository.countActiveUsersWithPlatformRole(
                    "SUPER_ADMIN");

            assertEquals(
                    1L,
                    activeAdmins,
                    "The platform must retain one active SUPER_ADMIN");

        } finally {
            executor.shutdownNow();
        }
    }

    private User createSuperAdmin(PlatformRole role) {

        String uniqueId = UUID.randomUUID().toString();

        User user = new User(
                "Concurrency Admin",
                "admin-" + uniqueId + "@medicore.local",
                "TestPassword123!");

        user.addPlatformRole(role);

        return userRepository.saveAndFlush(user);
    }
}
