
package com.medicore.backend.config;

import com.medicore.backend.entity.Role;
import com.medicore.backend.entity.PlatformRole;
import com.medicore.backend.repository.RoleRepository;
import com.medicore.backend.repository.PlatformRoleRepository;

import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;

@Configuration
public class RoleDataInitializer {

    @Bean
    @Order(1)
    ApplicationRunner initializeRoles(
            RoleRepository roleRepository,
            PlatformRoleRepository platformRoleRepository) {

        return args -> {

            // Hospital-level roles
            String[] hospitalRoles = {
                "ADMIN",
                "RECEPTIONIST",
                "DOCTOR",
                "PATIENT"
            };

            for (String roleName : hospitalRoles) {
                if (!roleRepository.existsByName(roleName)) {
                    roleRepository.save(new Role(roleName));
                    System.out.println("Created hospital role: " + roleName);
                }
            }

            // Platform-level roles
            String[] platformRoles = {
                "SUPER_ADMIN"
            };

            for (String roleName : platformRoles) {
                if (!platformRoleRepository.existsByName(roleName)) {
                    platformRoleRepository.save(new PlatformRole(roleName));
                    System.out.println("Created platform role: " + roleName);
                }
            }
        };
    }
}
