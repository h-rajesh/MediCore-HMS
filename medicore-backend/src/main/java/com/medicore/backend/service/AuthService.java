
package com.medicore.backend.service;

import com.medicore.backend.dto.LoginRequest;
import com.medicore.backend.dto.LoginResponse;
import com.medicore.backend.dto.RegisterRequest;
import com.medicore.backend.dto.RegisterResponse;
import com.medicore.backend.entity.PlatformRole;
import com.medicore.backend.entity.User;
import com.medicore.backend.repository.UserRepository;

import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService) {

        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Transactional
    public RegisterResponse registerPatient(RegisterRequest request) {

        String normalizedEmail = request.getEmail()
                .trim()
                .toLowerCase(Locale.ROOT);

        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new IllegalArgumentException(
                    "An account with this email already exists"
            );
        }

        String encodedPassword =
                passwordEncoder.encode(request.getPassword());

        User user = new User(
                request.getFullName().trim(),
                normalizedEmail,
                encodedPassword
        );

        // No global PATIENT role.
        // Hospital-specific roles will be assigned through memberships.

        User savedUser = userRepository.save(user);

        return new RegisterResponse(
                savedUser.getId(),
                savedUser.getFullName(),
                savedUser.getEmail(),
                "Registration successful"
        );
    }

    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest request) {

        String normalizedEmail = request.getEmail()
                .trim()
                .toLowerCase(Locale.ROOT);

        User user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new BadCredentialsException(
                        "Invalid email or password"
                ));

        if (!user.isActive()
                || !passwordEncoder.matches(
                        request.getPassword(),
                        user.getPassword())) {

            throw new BadCredentialsException(
                    "Invalid email or password"
            );
        }

        Set<String> platformRoles = user.getPlatformRoles()
                .stream()
                .map(PlatformRole::getName)
                .collect(Collectors.toSet());

        String token = jwtService.generateToken(
                user.getId(),
                user.getEmail(),
                platformRoles
        );

        return new LoginResponse(
                token,
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                platformRoles
        );
    }
}
