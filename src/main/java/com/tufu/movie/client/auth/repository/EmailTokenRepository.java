package com.tufu.movie.client.auth.repository;

import java.time.Instant;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.tufu.movie.client.auth.entity.EmailToken;

public interface EmailTokenRepository extends JpaRepository<EmailToken, Long> {

    @EntityGraph(attributePaths = "client")
    Optional<EmailToken> findByTokenHashAndPurpose(String tokenHash, EmailToken.Purpose purpose);

    /** Invalidates earlier links of the same kind when a new one is sent. */
    @Modifying
    @Query("""
            update EmailToken t set t.usedAt = :now
            where t.client.id = :clientId and t.purpose = :purpose and t.usedAt is null
            """)
    int invalidateAll(@Param("clientId") Long clientId, @Param("purpose") EmailToken.Purpose purpose,
            @Param("now") Instant now);
}
