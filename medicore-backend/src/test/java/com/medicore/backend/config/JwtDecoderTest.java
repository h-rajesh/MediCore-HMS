
package com.medicore.backend.config;

import com.medicore.backend.entity.User;
import com.medicore.backend.repository.UserRepository;
import com.nimbusds.jose.jwk.source.ImmutableSecret;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

import javax.crypto.spec.SecretKeySpec;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class JwtDecoderTest {

    @Autowired
    private JwtDecoder jwtDecoder;

    @Autowired
    private JwtEncoder jwtEncoder;

    @Autowired
    private UserRepository userRepository;

    private User testUser;

    @BeforeEach
    void setUp() {
        userRepository.deleteAll();

        testUser = userRepository.save(
                new User(
                        "JWT Test User",
                        "test@medicore.com",
                        "encoded-test-password"
                )
        );
    }

    private String createToken(
            String issuer,
            Instant issuedAt,
            Instant expiresAt,
            Long userId) {

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(issuer)
                .subject("test@medicore.com")
                .issuedAt(issuedAt)
                .expiresAt(expiresAt)
                .id("test-token-id")
                .claim("userId", userId)
                .claim("platformRoles", Set.of())
                .build();

        JwsHeader header = JwsHeader
                .with(MacAlgorithm.HS256)
                .build();

        return jwtEncoder.encode(
                JwtEncoderParameters.from(header, claims)
        ).getTokenValue();
    }

    @Test
    void validTokenIsAccepted() {

        Instant now = Instant.now();

        String token = createToken(
                "medicore-hms",
                now,
                now.plusSeconds(300),
                testUser.getId()
        );

        var decoded = jwtDecoder.decode(token);

        assertEquals("medicore-hms", decoded.getClaims().get("iss"));
        assertEquals("test@medicore.com", decoded.getSubject());
        assertEquals(
                testUser.getId(),
                ((Number) decoded.getClaims().get("userId")).longValue()
        );
    }

    @Test
    void expiredTokenIsRejected() {

        Instant now = Instant.now();

        String token = createToken(
                "medicore-hms",
                now.minusSeconds(300),
                now.minusSeconds(60),
                testUser.getId()
        );

        assertThrows(
                JwtException.class,
                () -> jwtDecoder.decode(token)
        );
    }

    @Test
    void wrongIssuerIsRejected() {

        Instant now = Instant.now();

        String token = createToken(
                "another-application",
                now,
                now.plusSeconds(300),
                testUser.getId()
        );

        assertThrows(
                JwtException.class,
                () -> jwtDecoder.decode(token)
        );
    }

    @Test
    void incorrectlySignedTokenIsRejected() {

        Instant now = Instant.now();

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("medicore-hms")
                .subject("test@medicore.com")
                .issuedAt(now)
                .expiresAt(now.plusSeconds(300))
                .id("wrong-signature-token")
                .claim("userId", testUser.getId())
                .claim("platformRoles", Set.of())
                .build();

        byte[] wrongKeyBytes =
                "this-is-a-different-test-secret-key-123456"
                        .getBytes(StandardCharsets.UTF_8);

        var wrongSecret = new SecretKeySpec(
                wrongKeyBytes,
                "HmacSHA256"
        );

        JwtEncoder wrongEncoder = new NimbusJwtEncoder(
                new ImmutableSecret<>(wrongSecret)
        );

        String token = wrongEncoder.encode(
                JwtEncoderParameters.from(
                        JwsHeader.with(MacAlgorithm.HS256).build(),
                        claims
                )
        ).getTokenValue();

        assertThrows(
                JwtException.class,
                () -> jwtDecoder.decode(token)
        );
    }

    @Test
    void inactiveUserTokenIsRejected() {

        testUser.deactivate();
        userRepository.save(testUser);

        Instant now = Instant.now();

        String token = createToken(
                "medicore-hms",
                now,
                now.plusSeconds(300),
                testUser.getId()
        );

        assertThrows(
                JwtException.class,
                () -> jwtDecoder.decode(token)
        );
    }

    @Test
    void deletedUserTokenIsRejected() {

        Long userId = testUser.getId();
        userRepository.delete(testUser);

        Instant now = Instant.now();

        String token = createToken(
                "medicore-hms",
                now,
                now.plusSeconds(300),
                userId
        );

        assertThrows(
                JwtException.class,
                () -> jwtDecoder.decode(token)
        );
    }
}
