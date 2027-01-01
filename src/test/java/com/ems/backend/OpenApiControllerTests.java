package com.ems.backend;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class OpenApiControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void openApiDocumentIsPublicAndDescribesCsrfHeader() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("EMS Backend API"))
                .andExpect(jsonPath("$.paths['/api/v1/users'].post.security[0].csrfToken").exists())
                .andExpect(jsonPath("$.paths['/api/v1/employees/{employeeId}/documents'].post").exists())
                .andExpect(jsonPath("$.paths['/api/v1/documents/{id}/download'].get").exists())
                .andExpect(jsonPath("$.paths['/api/v1/documents/{id}/verification'].patch.security[0].csrfToken")
                        .exists())
                .andExpect(jsonPath("$.paths['/api/v1/attendance/check-in'].post.security[0].bearer").exists())
                .andExpect(jsonPath("$.paths['/api/v1/payroll/{id}/approve'].post").exists())
                .andExpect(jsonPath("$.paths['/api/v1/leaves/{id}/review'].put").exists())
                .andExpect(jsonPath("$.paths['/api/v1/notifications'].get").exists())
                .andExpect(jsonPath("$.components.securitySchemes.csrfToken.name").value("X-CSRF-TOKEN"));
    }

    @Test
    void swaggerUiIsPublic() throws Exception {
        mockMvc.perform(get("/swagger-ui/index.html"))
                .andExpect(status().isOk());
    }
}
