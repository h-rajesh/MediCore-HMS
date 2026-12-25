
package com.medicore.backend.config;

import com.nimbusds.jose.jwk.source.ImmutableSecret;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;

import com.medicore.backend.repository.UserRepository;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import java.util.Base64;

@Configuration
public class JwtConfig {

    private static final String JWT_ISSUER = "medicore-hms";

    @Value("${app.security.jwt.secret}")
    private String jwtSecret;

    @Bean
    public SecretKey jwtSecretKey() {

        byte[] keyBytes;

        try {
            keyBytes = Base64.getDecoder().decode(jwtSecret);
        } catch (IllegalArgumentException exception) {
            throw new IllegalStateException(
                    "JWT secret must be valid Base64"
            );
        }

        if (keyBytes.length < 32) {
            throw new IllegalStateException(
                    "JWT secret must contain at least 32 bytes"
            );
        }

        return new SecretKeySpec(keyBytes, "HmacSHA256");
    }

    @Bean
    public JwtEncoder jwtEncoder(SecretKey jwtSecretKey) {

        return new NimbusJwtEncoder(
                new ImmutableSecret<>(jwtSecretKey)
        );
    }

@Bean
public JwtDecoder jwtDecoder(UserRepository userRepository, SecretKey jwtSecretKey) {

    NimbusJwtDecoder decoder = NimbusJwtDecoder
            .withSecretKey(jwtSecretKey)
            .macAlgorithm(MacAlgorithm.HS256)
            .build();

    OAuth2TokenValidator<Jwt> issuerValidator =
            JwtValidators.createDefaultWithIssuer(JWT_ISSUER);

    OAuth2TokenValidator<Jwt> accountStatusValidator = jwt -> {

        Object userIdClaim = jwt.getClaims().get("userId");

        if (!(userIdClaim instanceof Number)) {
            return OAuth2TokenValidatorResult.failure(
                    new OAuth2Error("invalid_token", "Invalid user identity", null)
            );
        }

        Long userId = ((Number) userIdClaim).longValue();

        boolean accountActive = userRepository.findById(userId)
                .map(user -> user.isActive())
                .orElse(false);

        if (!accountActive) {
            return OAuth2TokenValidatorResult.failure(
                    new OAuth2Error("invalid_token", "Account is inactive or unavailable", null)
            );
        }

        return OAuth2TokenValidatorResult.success();
    };

    decoder.setJwtValidator(jwt -> {
        OAuth2TokenValidatorResult issuerResult = issuerValidator.validate(jwt);

        if (issuerResult.hasErrors()) {
            return issuerResult;
        }

        return accountStatusValidator.validate(jwt);
    });

    return decoder;
}
}
