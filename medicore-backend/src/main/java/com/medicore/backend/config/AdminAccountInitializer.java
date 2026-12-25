
package com.medicore.backend.config;

import com.medicore.backend.entity.PlatformRole;
import com.medicore.backend.entity.Role;
import com.medicore.backend.entity.User;
import com.medicore.backend.repository.PlatformRoleRepository;
import com.medicore.backend.repository.RoleRepository;
import com.medicore.backend.repository.UserRepository;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.context.annotation.Profile;
import java.util.Locale;
@Profile("!test & !mysql-test")
@Component
@Order(2)
public class AdminAccountInitializer implements ApplicationRunner {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PlatformRoleRepository platformRoleRepository;
    private final PasswordEncoder passwordEncoder;

    public AdminAccountInitializer(
            UserRepository userRepository,
            RoleRepository roleRepository,
            PlatformRoleRepository platformRoleRepository,
            PasswordEncoder passwordEncoder) {

        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.platformRoleRepository = platformRoleRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {

        String fullName = System.getenv("MEDICORE_ADMIN_NAME");
        String email = System.getenv("MEDICORE_ADMIN_EMAIL");
        String password = System.getenv("MEDICORE_ADMIN_PASSWORD");

        if (fullName == null || email == null || password == null
                || fullName.isBlank() || email.isBlank() || password.isBlank()) {
            throw new IllegalStateException(
                    "Administrator provisioning environment variables are missing"
            );
        }

        if (password.length() < 12) {
            throw new IllegalStateException(
                    "Initial administrator password must be at least 12 characters"
            );
        }

        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);

        PlatformRole superAdminRole =
                platformRoleRepository.findByName("SUPER_ADMIN")
                        .orElseThrow(() -> new IllegalStateException(
                                "Platform SUPER_ADMIN role is not configured"
                        ));

        var existingUser = userRepository.findByEmail(normalizedEmail);

        if (existingUser.isPresent()) {

            User admin = existingUser.get();

            boolean alreadyPlatformSuperAdmin =
                    admin.getPlatformRoles().stream()
                            .anyMatch(role ->
                                    role.getName().equals("SUPER_ADMIN"));

            if (alreadyPlatformSuperAdmin) {
                System.out.println(
                        "SUPER_ADMIN platform account already exists."
                );
                return;
            }

            boolean hasLegacySuperAdminRole =
                    admin.getRoles().stream()
                            .anyMatch(role ->
                                    role.getName().equals("SUPER_ADMIN"));

            if (!hasLegacySuperAdminRole) {
                throw new IllegalStateException(
                        "The configured administrator email belongs to an account "
                        + "without an existing SUPER_ADMIN assignment"
                );
            }

            // Migrate the existing, explicitly configured administrator.
            admin.addPlatformRole(superAdminRole);
            userRepository.save(admin);

            System.out.println(
                    "Existing administrator migrated to platform SUPER_ADMIN."
            );
            return;
        }

        // Create a new platform administrator only when the email is unused.
        User admin = new User(
                fullName.trim(),
                normalizedEmail,
                passwordEncoder.encode(password)
        );

        admin.addPlatformRole(superAdminRole);

        userRepository.save(admin);

        System.out.println(
                "Initial platform SUPER_ADMIN account created successfully."
        );
    }
}
