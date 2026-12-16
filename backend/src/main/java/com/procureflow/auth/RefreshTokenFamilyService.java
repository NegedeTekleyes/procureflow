
package com.procureflow.auth;

import com.procureflow.auth.domain.RefreshToken;
import com.procureflow.auth.repository.RefreshTokenRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class RefreshTokenFamilyService {

    private final RefreshTokenRepository refreshTokenRepository;

    public RefreshTokenFamilyService(
            RefreshTokenRepository refreshTokenRepository
    ) {
        this.refreshTokenRepository = refreshTokenRepository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void revokeTokenFamily(UUID familyId) {

        List<RefreshToken> activeTokens =
                refreshTokenRepository
                        .findAllByFamilyIdAndRevokedAtIsNull(familyId);

        Instant now = Instant.now();

        for (RefreshToken token : activeTokens) {
            token.setRevokedAt(now);
        }

        refreshTokenRepository.saveAll(activeTokens);
    }
}
