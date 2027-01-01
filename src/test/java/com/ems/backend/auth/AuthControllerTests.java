package com.ems.backend.auth;

import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ems.backend.document.EmployeeDocumentRepository;
import com.ems.backend.user.UserRole;
import com.ems.backend.user.UserStatus;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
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
    private EmployeeDocumentRepository documentRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private ObjectMapper objectMapper;

    @BeforeEach
    void clearUsers() {
        documentRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    void validationSupportsBothFieldMaps() throws Exception {
        mockMvc.perform(post("/api/auth/login").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"invalid","password":""}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.data.email").value("Please enter a valid email address."))
                .andExpect(jsonPath("$.errors.email").value("Please enter a valid email address."))
                .andExpect(jsonPath("$.data.password").value("Password is required."))
                .andExpect(jsonPath("$.path").value("/api/auth/login"))
                .andExpect(jsonPath("$.timestamp").isString());
    }

    @Test
    void unsupportedLoginFormatReturnsFriendlyError() throws Exception {
        mockMvc.perform(post("/api/auth/login").with(csrf()).contentType(MediaType.TEXT_PLAIN).content("test"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("This request format is not supported."));
    }

    @Test
    void publicSignupIsNotAvailable() throws Exception {
        mockMvc.perform(post("/api/auth/signup")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Authentication required."));
    }

    @Test
    void loginRejectsIncorrectPassword() throws Exception {
        createUser();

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
    void csrfSessionTokenAllowsLoginAndRotatesAfterwards() throws Exception {
        createUser();
        MvcResult csrf = mockMvc.perform(get("/api/auth/csrf"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.token").isNotEmpty())
                .andReturn();
        String originalSessionId = csrf.getRequest().getSession(false).getId();
        JsonNode response = objectMapper.readTree(csrf.getResponse().getContentAsString());
        MockHttpSession session = (MockHttpSession) csrf.getRequest().getSession(false);

        MvcResult login = mockMvc.perform(post("/api/auth/login")
                        .session(session)
                        .header("X-CSRF-TOKEN", response.get("data").get("token").asText())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "alex@example.com",
                                  "password": "StrongPassword1"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andReturn();
        assertNotEquals(originalSessionId, login.getRequest().getSession(false).getId());

        MvcResult refreshedToken = mockMvc.perform(get("/api/auth/csrf").session(session))
                .andExpect(status().isOk())
                .andReturn();
        String nextToken = objectMapper.readTree(refreshedToken.getResponse().getContentAsString())
                .get("data").get("token").asText();
        assertNotEquals(response.get("data").get("token").asText(), nextToken);
    }

    @Test
    void loginCreatesAuthenticatedSession() throws Exception {
        createUser();
        MvcResult login = login(false);
        assertNotNull(userRepository.findByEmail("alex@example.com").orElseThrow().getLastLoginAt());

        MockHttpSession session = (MockHttpSession) login.getRequest().getSession(false);
        mockMvc.perform(get("/api/auth/me").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.email").value("alex@example.com"))
                .andExpect(jsonPath("$.data.role").value("EMPLOYEE"));
    }

    @Test
    void rememberMeExtendsSessionAndLogoutInvalidatesIt() throws Exception {
        createUser();
        MvcResult login = login(true);
        MockHttpSession session = (MockHttpSession) login.getRequest().getSession(false);
        org.junit.jupiter.api.Assertions.assertEquals(14 * 24 * 60 * 60, session.getMaxInactiveInterval());

        mockMvc.perform(post("/api/auth/logout").session(session).with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Logged out successfully."))
                .andExpect(jsonPath("$.data").value(org.hamcrest.Matchers.nullValue()));
        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void inactiveUserCannotLogin() throws Exception {
        userRepository.save(new AuthUser(
                "Alex Morgan",
                "alex@example.com",
                passwordEncoder.encode("StrongPassword1"),
                UserRole.EMPLOYEE,
                UserStatus.INACTIVE,
                null));

        mockMvc.perform(post("/api/auth/login").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "alex@example.com",
                                  "password": "StrongPassword1"
                                }
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Invalid email or password."));
    }

    private AuthUser createUser() {
        return userRepository.save(new AuthUser(
                "Alex Morgan",
                "alex@example.com",
                passwordEncoder.encode("StrongPassword1"),
                UserRole.EMPLOYEE,
                UserStatus.ACTIVE,
                null));
    }

    private MvcResult login(boolean rememberMe) throws Exception {
        String rememberMeJson = rememberMe ? ", \"rememberMe\": true" : "";
        return mockMvc.perform(post("/api/auth/login").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "alex@example.com",
                                  "password": "StrongPassword1"%s
                                }
                                """.formatted(rememberMeJson)))
                .andExpect(status().isOk())
                .andReturn();
    }
}
