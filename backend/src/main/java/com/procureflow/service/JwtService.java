package com.procureflow.service;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import com.procureflow.common.config.JwtProperties;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.time.Instant;

@Service
public class JwtService {

    private final JwtProperties jwtProperties;
    private final JwtEncoder jwtEncoder;

    public JwtService(JwtProperties jwtProperties) {
        this.jwtProperties = jwtProperties;

        SecretKey secretKey = new SecretKeySpec(
                jwtProperties.secret().getBytes(java.nio.charset.StandardCharsets.UTF_8),
                "HmacSHA256"
        );

        this.jwtEncoder = new NimbusJwtEncoder(
                new ImmutableSecret<>(secretKey)
        );
    }

    public String generateAccessToken(
            Long userId,
            String role,
            Long departmentId
    ) {
        Instant now = Instant.now();

        Instant expiresAt = now.plusSeconds(
                jwtProperties.accessTtlMinutes() * 60
        );

        JwtClaimsSet.Builder claimsBuilder = JwtClaimsSet.builder()
                .issuer(jwtProperties.issuer())
                .subject(userId.toString())
                .issuedAt(now)
                .expiresAt(expiresAt)
                .claim("role", role);

        // Only add departmentId when the user belongs to a department.
        if (departmentId != null) {
            claimsBuilder.claim("departmentId", departmentId);
        }

        JwtClaimsSet claims = claimsBuilder.build();

        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256)
                .build();

        return jwtEncoder.encode(
                JwtEncoderParameters.from(header, claims)
        ).getTokenValue();
    }
}
