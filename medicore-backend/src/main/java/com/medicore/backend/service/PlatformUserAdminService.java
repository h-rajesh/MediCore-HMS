
package com.medicore.backend.service;

import com.medicore.backend.dto.PlatformUserStatusResponse;
import com.medicore.backend.entity.PlatformRole;
import com.medicore.backend.entity.User;
import com.medicore.backend.exception.ConflictException;
import com.medicore.backend.exception.ResourceNotFoundException;
import com.medicore.backend.repository.PlatformRoleRepository;
import com.medicore.backend.repository.UserRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PlatformUserAdminService {

    private static final String SUPER_ADMIN = "SUPER_ADMIN";

    private final UserRepository userRepository;
    private final PlatformRoleRepository platformRoleRepository;

    public PlatformUserAdminService(
            UserRepository userRepository,
            PlatformRoleRepository platformRoleRepository) {

        this.userRepository = userRepository;
        this.platformRoleRepository = platformRoleRepository;
    }

    @Transactional
    public PlatformUserStatusResponse deactivateUser(
            Long currentAdminId,
            Long targetUserId) {

        // Serialize all platform account status changes.
        lockSuperAdminRole();

        User currentAdmin = requireActiveSuperAdmin(currentAdminId);

        if (currentAdmin.getId().equals(targetUserId)) {
            throw new ConflictException(
                    "You cannot deactivate your own account"
            );
        }

        User targetUser = findUser(targetUserId);

        if (!targetUser.isActive()) {
            throw new ConflictException(
                    "This account is already inactive"
            );
        }

        boolean targetIsSuperAdmin = targetUser.getPlatformRoles()
                .stream()
                .anyMatch(role -> SUPER_ADMIN.equals(role.getName()));

        if (targetIsSuperAdmin) {
            long activeAdmins =
                    userRepository.countActiveUsersWithPlatformRole(
                            SUPER_ADMIN
                    );

            if (activeAdmins <= 1) {
                throw new ConflictException(
                        "The last active SUPER_ADMIN cannot be deactivated"
                );
            }
        }

        targetUser.deactivate();
        userRepository.save(targetUser);

        return new PlatformUserStatusResponse(
                targetUser.getId(),
                targetUser.getEmail(),
                false,
                "Account deactivated successfully"
        );
    }

    @Transactional
    public PlatformUserStatusResponse activateUser(
            Long currentAdminId,
            Long targetUserId) {

        lockSuperAdminRole();

        requireActiveSuperAdmin(currentAdminId);

        User targetUser = findUser(targetUserId);

        if (targetUser.isActive()) {
            throw new ConflictException(
                    "This account is already active"
            );
        }

        targetUser.activate();
        userRepository.save(targetUser);

        return new PlatformUserStatusResponse(
                targetUser.getId(),
                targetUser.getEmail(),
                true,
                "Account activated successfully"
        );
    }

    private void lockSuperAdminRole() {

        platformRoleRepository.findByNameForUpdate(SUPER_ADMIN)
                .orElseThrow(() -> new IllegalStateException(
                        "SUPER_ADMIN platform role is not configured"
                ));
    }

    private User requireActiveSuperAdmin(Long adminId) {

        if (adminId == null) {
            throw new SecurityException(
                    "Authenticated administrator identity is missing"
            );
        }

        User admin = userRepository.findById(adminId)
                .orElseThrow(() -> new SecurityException(
                        "Authenticated administrator account is invalid"
                ));

        if (!admin.isActive()) {
            throw new SecurityException(
                    "Inactive accounts cannot perform platform administration"
            );
        }

        boolean isSuperAdmin = admin.getPlatformRoles()
                .stream()
                .anyMatch(role -> SUPER_ADMIN.equals(role.getName()));

        if (!isSuperAdmin) {
            throw new SecurityException(
                    "SUPER_ADMIN privileges are required"
            );
        }

        return admin;
    }

    private User findUser(Long userId) {

        if (userId == null) {
            throw new IllegalArgumentException(
                    "Target user ID is required"
            );
        }

        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "User account not found"
                ));
    }
}
