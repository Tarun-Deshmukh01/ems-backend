package com.ems.backend.auth;

import java.util.Optional;
import java.util.UUID;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

interface TokenRepository extends JpaRepository<TokenSession, UUID> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from TokenSession t where t.refreshHash = :hash")
    Optional<TokenSession> lockByHash(String hash);
}
