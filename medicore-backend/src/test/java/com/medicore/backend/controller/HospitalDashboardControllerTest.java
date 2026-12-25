
package com.medicore.backend.controller;

import com.medicore.backend.dto.HospitalDashboardResponse;
import com.medicore.backend.service.HospitalDashboardService;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class HospitalDashboardControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private HospitalDashboardService dashboardService;

    @Test
    void adminCanAccessOwnHospitalDashboard() throws Exception {

        when(dashboardService.getDashboard(4L, 4L))
                .thenReturn(new HospitalDashboardResponse(
                        4L,
                        "Tenant Isolation Hospital",
                        "ACTIVE",
                        1L,
                        1L,
                        0L
                ));

        mockMvc.perform(
                get("/api/hospitals/4/dashboard")
                        .with(jwt().jwt(token -> token
                                .subject("test-user")
                                .claim("userId", 4L)
                                .claim("platformRoles", List.of())
                        ))
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hospitalId").value(4))
                .andExpect(jsonPath("$.hospitalName")
                        .value("Tenant Isolation Hospital"))
                .andExpect(jsonPath("$.hospitalStatus").value("ACTIVE"));
    }
}
