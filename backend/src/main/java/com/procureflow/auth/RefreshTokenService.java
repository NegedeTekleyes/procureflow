
package com.procureflow.auth;

import com.procureflow.auth.domain.RefreshToken;
import com.procureflow.auth.repository.RefreshTokenRepository;
import com.procureflow.common.config.RefreshProperties;
import com.procureflow.common.exception.RefreshTokenReplayException;
import com.procureflow.org.domain.User;

import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Optional;
import java.util.UUID;

@Service
public class RefreshTokenService {

    private final RefreshTokenRepository refreshTokenRepository;
    private final RefreshProperties refreshProperties;
    private final RefreshTokenFamilyService familyService;
    private final TransactionTemplate transactionTemplate;

    public RefreshTokenService(
            RefreshTokenRepository refreshTokenRepository,
            RefreshProperties refreshProperties,
            RefreshTokenFamilyService familyService,
            PlatformTransactionManager transactionManager
    ) {
        this.refreshTokenRepository = refreshTokenRepository;
        this.refreshProperties = refreshProperties;
        this.familyService = familyService;

        this.transactionTemplate =
                new TransactionTemplate(transactionManager);

        this.transactionTemplate.setPropagationBehavior(
                TransactionDefinition.PROPAGATION_REQUIRES_NEW
        );
    }

    @Transactional
    public String createRefreshToken(User user) {

        String rawToken = UUID.randomUUID().toString();

        RefreshToken refreshToken = new RefreshToken();

        refreshToken.setUser(user);
        refreshToken.setTokenHash(hashToken(rawToken));
        refreshToken.setFamilyId(UUID.randomUUID());
        refreshToken.setExpiresAt(
                Instant.now().plusSeconds(
                        refreshProperties.ttlDays() * 24L * 60L * 60L
                )
        );
        refreshToken.setRevokedAt(null);

        refreshTokenRepository.save(refreshToken);

        return rawToken;
    }

    private String hashToken(String token) {

        try {
            MessageDigest digest =
                    MessageDigest.getInstance("SHA-256");

            byte[] hashedBytes = digest.digest(
                    token.getBytes(StandardCharsets.UTF_8)
            );

            return HexFormat.of().formatHex(hashedBytes);

        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(
                    "SHA-256 algorithm is unavailable",
                    exception
            );
        }
    }

    @Transactional(readOnly = true)
    public Optional<RefreshToken> findByRawToken(String rawToken) {

        String tokenHash = hashToken(rawToken);

        return refreshTokenRepository.findByTokenHash(tokenHash);
    }

    @Transactional(readOnly = true)
    public RefreshToken validateRefreshToken(String rawToken) {

        RefreshToken token = findByRawToken(rawToken)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Invalid refresh token"
                ));

        if (token.getRevokedAt() != null) {
            throw new IllegalArgumentException(
                    "Refresh token has been revoked"
            );
        }

        if (!token.getExpiresAt().isAfter(Instant.now())) {
            throw new IllegalArgumentException(
                    "Refresh token has expired"
            );
        }

        return token;
    }

//    public String rotateRefreshToken(String rawToken) {
//
//        RotationResult result = transactionTemplate.execute(status -> {
//
//            RefreshToken oldToken =
//                    refreshTokenRepository
//                            .findByTokenHashForUpdate(hashToken(rawToken))
//                            .orElseThrow(() ->
//                                    new IllegalArgumentException(
//                                            "Invalid refresh token"
//                                    )
//                            );
//
//            // Detect replay. Do not revoke the family
//            // while holding this transaction's row lock.
//            if (oldToken.getRevokedAt() != null) {
//                return new RotationResult(
//                        null,
//                        oldToken.getFamilyId()
//                );
//            }
//
//            Instant now = Instant.now();
//
//            if (!oldToken.getExpiresAt().isAfter(now)) {
//                throw new IllegalArgumentException(
//                        "Refresh token has expired"
//                );
//            }
//
//            // Revoke the old token.
//            oldToken.setRevokedAt(now);
//            refreshTokenRepository.save(oldToken);
//
//            // Generate replacement token.
//            String newRawToken = UUID.randomUUID().toString();
//
//            RefreshToken newToken = new RefreshToken();
//
//            newToken.setUser(oldToken.getUser());
//            newToken.setTokenHash(hashToken(newRawToken));
//            newToken.setFamilyId(oldToken.getFamilyId());
//            newToken.setExpiresAt(
//                    now.plusSeconds(
//                            refreshProperties.ttlDays()
//                                    * 24L * 60L * 60L
//                    )
//            );
//            newToken.setRevokedAt(null);
//
//            refreshTokenRepository.save(newToken);
//
//            return new RotationResult(newRawToken, null);
//        });
//
//        if (result == null) {
//            throw new IllegalStateException(
//                    "Refresh token rotation returned no result"
//            );
//        }
//
//        // The rotation transaction has completed.
//        // Its database lock has been released.
//        if (result.replayFamilyId() != null) {
//
//            familyService.revokeTokenFamily(
//                    result.replayFamilyId()
//            );
//
//            throw new RefreshTokenReplayException();
//        }
//
//        return result.newRawToken();
//    }
//
//    private record RotationResult(
//            String newRawToken,
//            UUID replayFamilyId
//    ) {}


    public RotatedRefreshToken rotateRefreshToken(String rawToken) {

        RotationResult result = transactionTemplate.execute(status -> {

            RefreshToken oldToken =
                    refreshTokenRepository
                            .findByTokenHashForUpdate(hashToken(rawToken))
                            .orElseThrow(() ->
                                    new IllegalArgumentException(
                                            "Invalid refresh token"
                                    )
                            );

            // Detect reuse of an already revoked token.
            if (oldToken.getRevokedAt() != null) {
                return new RotationResult(
                        null,
                        oldToken.getFamilyId(),
                        null
                );
            }

            Instant now = Instant.now();

            if (!oldToken.getExpiresAt().isAfter(now)) {
                throw new IllegalArgumentException(
                        "Refresh token has expired"
                );
            }

            Long userId = oldToken.getUser().getId();

            // Revoke the old token.
            oldToken.setRevokedAt(now);
            refreshTokenRepository.save(oldToken);

            // Create a replacement token in the same family.
            String newRawToken = UUID.randomUUID().toString();

            RefreshToken newToken = new RefreshToken();

            newToken.setUser(oldToken.getUser());
            newToken.setTokenHash(hashToken(newRawToken));
            newToken.setFamilyId(oldToken.getFamilyId());
            newToken.setExpiresAt(
                    now.plusSeconds(
                            refreshProperties.ttlDays()
                                    * 24L * 60L * 60L
                    )
            );
            newToken.setRevokedAt(null);

            refreshTokenRepository.save(newToken);

            return new RotationResult(
                    newRawToken,
                    null,
                    userId
            );
        });

        if (result == null) {
            throw new IllegalStateException(
                    "Refresh token rotation returned no result"
            );
        }

        // Revoke the entire family if an old token was reused.
        if (result.replayFamilyId() != null) {

            familyService.revokeTokenFamily(
                    result.replayFamilyId()
            );

            throw new RefreshTokenReplayException();
        }

        return new RotatedRefreshToken(
                result.newRawToken(),
                result.userId()
        );
    }

    public record RotatedRefreshToken(
            String rawToken,
            Long userId
    ) {}

    private record RotationResult(
            String newRawToken,
            UUID replayFamilyId,
            Long userId
    ) {}

    @Transactional
    public void revokeRefreshToken(String rawToken) {

        if (rawToken == null || rawToken.isBlank()) {
            return;
        }

        String tokenHash = hashToken(rawToken);

        refreshTokenRepository.findByTokenHashForUpdate(tokenHash)
                .ifPresent(token -> {

                    if (token.getRevokedAt() == null) {
                        token.setRevokedAt(Instant.now());
                        refreshTokenRepository.save(token);
                    }
                });
    }
}
