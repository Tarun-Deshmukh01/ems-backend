package com.ems.backend.auth;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.UUID;

import javax.crypto.spec.SecretKeySpec;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TokenService {
    private final AuthService auth;
    private final TokenRepository sessions;
    private final JwtEncoder encoder;
    private final JwtDecoder decoder;
    private final long accessMillis;
    private final long refreshMillis;
    private final SecureRandom random = new SecureRandom();

    TokenService(AuthService auth, TokenRepository sessions, org.springframework.core.env.Environment env,
            @Value("${JWT_SECRET:}") String secret,
            @Value("${JWT_ACCESS_EXPIRATION:900000}") long accessMillis,
            @Value("${JWT_REFRESH_EXPIRATION:604800000}") long refreshMillis) {
        this.auth = auth;
        this.sessions = sessions;
        this.accessMillis = accessMillis;
        this.refreshMillis = refreshMillis;
        byte[] bytes = secret.getBytes(StandardCharsets.UTF_8);
        if (secret.isBlank()) {
            if (env.matchesProfiles("prod")) throw new IllegalStateException("JWT_SECRET is required.");
            bytes = new byte[32];
            random.nextBytes(bytes);
        }
        if (bytes.length < 32 || accessMillis < 1000 || refreshMillis < accessMillis) {
            throw new IllegalArgumentException("Invalid JWT configuration.");
        }
        var key = new SecretKeySpec(bytes, "HmacSHA256");
        encoder = new NimbusJwtEncoder(new ImmutableSecret<>(key));
        decoder = NimbusJwtDecoder.withSecretKey(key).build();
    }

    @Transactional
    public Tokens login(LoginRequest request) {
        var user = auth.authenticate(request);
        var session = new TokenSession(UUID.randomUUID(), user.id(), Instant.now().plusMillis(refreshMillis));
        session.credentialVersion = user.credentialVersion();
        return issue(session, user);
    }

    @Transactional
    public Tokens refresh(String token) {
        var session = sessions.lockByHash(hash(token)).orElseThrow(TokenService::invalid);
        return issue(session, current(session));
    }

    private Tokens issue(TokenSession session, AuthenticatedUser user) {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String refresh = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        session.refreshHash = hash(refresh);
        session.accessId = UUID.randomUUID().toString();
        sessions.save(session);
        Instant now = Instant.now();
        Instant end = now.plusMillis(accessMillis);
        if (end.isAfter(session.expiresAt)) end = session.expiresAt;
        var claims = JwtClaimsSet.builder().subject(user.id().toString()).issuedAt(now)
                .expiresAt(end).id(session.accessId).claim("sid", session.id.toString()).build();
        var header = JwsHeader.with(MacAlgorithm.HS256).build();
        String jwt = encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
        return new Tokens(jwt, refresh, "Bearer", end.getEpochSecond() - now.getEpochSecond(),
                AuthController.AuthResponse.from(user));
    }

    @Transactional(readOnly = true)
    public AuthenticatedUser verify(String raw) {
        try {
            Jwt jwt = decoder.decode(raw);
            if (jwt.getExpiresAt() == null || !jwt.getExpiresAt().isAfter(Instant.now())
                    || jwt.getClaimAsString("sid") == null) throw invalid();
            var session = sessions.findById(UUID.fromString(jwt.getClaimAsString("sid")))
                    .orElseThrow(TokenService::invalid);
            if (!session.accessId.equals(jwt.getId()) || !session.userId.toString().equals(jwt.getSubject())) {
                throw invalid();
            }
            return current(session);
        } catch (JwtException | IllegalArgumentException ex) {
            throw invalid();
        }
    }

    private AuthenticatedUser current(TokenSession session) {
        if (!session.expiresAt.isAfter(Instant.now())) throw invalid();
        var user = auth.current(session.userId);
        if (session.credentialVersion != user.credentialVersion()) throw invalid();
        return user;
    }

    @Transactional
    public void logout(String raw) {
        verify(raw);
        sessions.deleteById(UUID.fromString(decoder.decode(raw).getClaimAsString("sid")));
    }

    private static BadCredentialsException invalid() {
        return new BadCredentialsException("Invalid or expired session.");
    }

    private static String hash(String token) {
        try {
            return Base64.getEncoder().encodeToString(MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
    }

    public record Tokens(String accessToken, String refreshToken, String tokenType, long expiresIn,
                         AuthController.AuthResponse user) {}
}
