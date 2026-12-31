package com.ems.backend.dashboard;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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

import com.ems.backend.auth.AuthUserRepository;
import com.ems.backend.auth.AuthUser;
import com.ems.backend.document.EmployeeDocumentRepository;
import com.ems.backend.user.UserRole;
import com.ems.backend.user.UserStatus;

@SpringBootTest
@AutoConfigureMockMvc
class DashboardControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AuthUserRepository userRepository;

    @Autowired
    private EmployeeDocumentRepository documentRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @BeforeEach
    void clearUsers() {
        documentRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    void dashboardRequiresAnAuthenticatedSession() throws Exception {
        mockMvc.perform(get("/api/dashboard"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.path").value("/api/dashboard"));
    }

    @Test
    void dashboardReturnsSampleSummaryAndSignedInProfile() throws Exception {
        userRepository.save(new AuthUser(
                "Alex Morgan",
                "alex@example.com",
                passwordEncoder.encode("StrongPassword1"),
                UserRole.EMPLOYEE,
                UserStatus.ACTIVE,
                null));
        MvcResult login = mockMvc.perform(post("/api/auth/login").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "alex@example.com",
                                  "password": "StrongPassword1"
                                }
                                """))
                .andExpect(status().isOk())
                .andReturn();
        MockHttpSession session = (MockHttpSession) login.getRequest().getSession(false);

        mockMvc.perform(get("/api/dashboard").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.stats.length()").value(4))
                .andExpect(jsonPath("$.data.stats[0].title").value("Total employees"))
                .andExpect(jsonPath("$.data.activities.length()").value(3))
                .andExpect(jsonPath("$.data.profile.fullName").value("Alex Morgan"))
                .andExpect(jsonPath("$.data.profile.email").value("alex@example.com"));
    }
}
