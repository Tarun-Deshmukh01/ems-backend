package com.ems.backend.auth;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import static org.junit.jupiter.api.Assertions.assertNotEquals;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
class AuthControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AuthUserRepository userRepository;

    @Autowired
    private ObjectMapper objectMapper;

    @BeforeEach
    void clearUsers() {
        userRepository.deleteAll();
    }

    @Test
    void signupCreatesAccountAndAuthenticatedSession() throws Exception {
        MvcResult signup = mockMvc.perform(post("/api/auth/signup")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fullName": "Alex Morgan",
                                  "email": "Alex@Example.com",
                                  "password": "StrongPassword1",
                                  "termsAccepted": true
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.fullName").value("Alex Morgan"))
                .andExpect(jsonPath("$.email").value("alex@example.com"))
                .andReturn();

        AuthUser savedUser = userRepository.findByEmail("alex@example.com").orElseThrow();
        assertNotEquals("StrongPassword1", savedUser.getPasswordHash());

        MockHttpSession session = (MockHttpSession) signup.getRequest().getSession(false);
        mockMvc.perform(get("/api/auth/me").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("alex@example.com"));
    }

    @Test
    void signupRejectsDuplicateEmail() throws Exception {
        String signup = """
                {
                  "fullName": "Alex Morgan",
                  "email": "alex@example.com",
                  "password": "StrongPassword1",
                  "termsAccepted": true
                }
                """;

        mockMvc.perform(post("/api/auth/signup").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(signup))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/auth/signup").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(signup))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.fieldErrors.email").exists());
    }

    @Test
    void loginRejectsIncorrectPassword() throws Exception {
        mockMvc.perform(post("/api/auth/signup").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fullName": "Alex Morgan",
                                  "email": "alex@example.com",
                                  "password": "StrongPassword1",
                                  "termsAccepted": true
                                }
                                """))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/auth/login").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "alex@example.com",
                                  "password": "incorrect"
                                }
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Invalid email or password."));
    }

    @Test
    void csrfSessionTokenAllowsSignup() throws Exception {
        MvcResult csrf = mockMvc.perform(get("/api/auth/csrf"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andReturn();
        String originalSessionId = csrf.getRequest().getSession(false).getId();
        JsonNode response = objectMapper.readTree(csrf.getResponse().getContentAsString());
        MockHttpSession session = (MockHttpSession) csrf.getRequest().getSession(false);

        mockMvc.perform(post("/api/auth/signup")
                        .session(session)
                        .header("X-CSRF-TOKEN", response.get("token").asText())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fullName": "Alex Morgan",
                                  "email": "alex@example.com",
                                  "password": "StrongPassword1",
                                  "termsAccepted": true
                                }
                                """))
                .andExpect(status().isCreated());
        assertNotEquals(
                originalSessionId,
                csrf.getRequest().getSession(false).getId());

        MvcResult refreshedToken = mockMvc.perform(get("/api/auth/csrf").session(session))
                .andExpect(status().isOk())
                .andReturn();
        String nextToken = objectMapper.readTree(refreshedToken.getResponse().getContentAsString())
                .get("token").asText();
        assertNotEquals(response.get("token").asText(), nextToken);
    }

    @Test
    void loginCreatesAuthenticatedSession() throws Exception {
        mockMvc.perform(post("/api/auth/signup").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fullName": "Alex Morgan",
                                  "email": "alex@example.com",
                                  "password": "StrongPassword1",
                                  "termsAccepted": true
                                }
                                """))
                .andExpect(status().isCreated());

        MvcResult login = mockMvc.perform(post("/api/auth/login").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "ALEX@example.com",
                                  "password": "StrongPassword1",
                                  "rememberMe": true
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Alex Morgan"))
                .andReturn();

        MockHttpSession session = (MockHttpSession) login.getRequest().getSession(false);
        org.junit.jupiter.api.Assertions.assertEquals(
                14 * 24 * 60 * 60,
                session.getMaxInactiveInterval());
        mockMvc.perform(get("/api/auth/me").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("alex@example.com"));
    }

    @Test
    void logoutInvalidatesAuthenticatedSession() throws Exception {
        MvcResult signup = mockMvc.perform(post("/api/auth/signup").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fullName": "Alex Morgan",
                                  "email": "alex@example.com",
                                  "password": "StrongPassword1",
                                  "termsAccepted": true
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        MockHttpSession session = (MockHttpSession) signup.getRequest().getSession(false);

        mockMvc.perform(post("/api/auth/logout").session(session).with(csrf()))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized());
    }
}
