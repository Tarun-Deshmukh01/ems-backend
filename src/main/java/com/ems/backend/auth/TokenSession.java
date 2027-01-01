package com.ems.backend.auth;

import java.time.Instant;
import java.util.UUID;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;

@Entity
class TokenSession {
    @Id UUID id;
    Long userId;
    long credentialVersion;
    String refreshHash;
    String accessId;
    Instant expiresAt;

    protected TokenSession() {}

    TokenSession(UUID id, Long userId, Instant expiresAt) {
        this.id = id;
        this.userId = userId;
        this.expiresAt = expiresAt;
    }
}
