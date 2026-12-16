package com.procureflow.auth.repository;

import com.procureflow.auth.domain.RefreshToken;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long> {

    Optional<RefreshToken> findByTokenHash(String tokenHash);

    List<RefreshToken> findByUserId(Long userId);

    List<RefreshToken> findByFamilyId(UUID familyId);
    List<RefreshToken> findAllByFamilyId(UUID familyId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
       SELECT token
       FROM RefreshToken token
       WHERE token.tokenHash = :tokenHash
       """)
    Optional<RefreshToken> findByTokenHashForUpdate(
            @Param("tokenHash") String tokenHash
    );
    List<RefreshToken> findAllByFamilyIdAndRevokedAtIsNull(
            UUID familyId
    );
}
