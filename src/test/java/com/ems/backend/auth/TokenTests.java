package com.ems.backend.auth;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class TokenTests {
    @Autowired MockMvc mvc;
    @Autowired AuthUserRepository users;
    @Autowired PasswordEncoder encoder;
    @Autowired ObjectMapper json;

    @Test
    void rotatesAndRevokesBothTokens() throws Exception {
        users.save(new AuthUser("Token User", "jwt@example.org", encoder.encode("test-pass")));
        String login = mvc.perform(post("/api/v1/auth/login").contentType("application/json")
                        .content("""
                                {"email":"jwt@example.org","password":"test-pass"}
                                """))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        var data = json.readTree(login).get("data");
        String bearer = "Bearer " + data.get("accessToken").asText();
        String body = json.createObjectNode().put("refreshToken", data.get("refreshToken").asText()).toString();
        mvc.perform(get("/api/v1/auth/me").header("Authorization", bearer))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.email").value("jwt@example.org"));
        mvc.perform(get("/api/v1/users/1").header("Authorization", bearer)).andExpect(status().isForbidden());
        String rotated = mvc.perform(post("/api/v1/auth/refresh").contentType("application/json").content(body))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        mvc.perform(post("/api/v1/auth/refresh").contentType("application/json").content(body))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/auth/me").header("Authorization", bearer)).andExpect(status().isUnauthorized());
        String next = "Bearer " + json.readTree(rotated).at("/data/accessToken").asText();
        mvc.perform(post("/api/v1/auth/logout").header("Authorization", next)).andExpect(status().isOk());
        mvc.perform(get("/api/v1/auth/me").header("Authorization", next)).andExpect(status().isUnauthorized());
    }

    @Test
    void expiredAccessTokenIsRejectedEvenBeforeDecoderClockSkew() throws Exception {
        var key = java.util.UUID.randomUUID().toString();
        var service = new TokenService(auth, sessions, new org.springframework.mock.env.MockEnvironment(),
                key, 1000, 60000);
        users.save(new AuthUser("Expiry User", "expiry@example.org", encoder.encode("test-pass")));
        var issued = service.login(new LoginRequest("expiry@example.org", "test-pass", false));
        org.junit.jupiter.api.Assertions.assertEquals("expiry@example.org", service.verify(issued.accessToken()).email());
        Thread.sleep(1100);
        org.junit.jupiter.api.Assertions.assertThrows(org.springframework.security.authentication.BadCredentialsException.class,
                () -> service.verify(issued.accessToken()));
    }

    @Autowired AuthService auth;
    @Autowired TokenRepository sessions;

    @Test
    void invalidTokenRejected() throws Exception {
        mvc.perform(get("/api/v1/auth/me").header("Authorization", "Bearer invalid"))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.success").value(false));
    }
}
