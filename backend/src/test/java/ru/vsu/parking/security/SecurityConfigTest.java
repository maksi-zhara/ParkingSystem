package ru.vsu.parking.security;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

@SpringBootTest
@AutoConfigureMockMvc
class SecurityConfigTest {
    private static final boolean PROTOTYPE = false;
    private static final String LOTS = "/api/admin/parking-lots";
    @Autowired private MockMvc mockMvc;

    // MockMvc does not derive servletPath from the URI. Supply the actual
    // DispatcherServlet path so the request traverses the real boundary filter.
    @Test
    void anonymousInfrastructureAccessMatchesIteration() throws Exception {
        mockMvc.perform(get(LOTS).servletPath(LOTS))
                .andExpect(PROTOTYPE ? status().isOk() : status().isUnauthorized());
    }

    @Test
    @WithMockUser(roles = "TEACHER")
    void teacherInfrastructureAccessMatchesIteration() throws Exception {
        mockMvc.perform(get(LOTS).servletPath(LOTS))
                .andExpect(PROTOTYPE ? status().isOk() : status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "PARKING_ADMIN")
    void administratorCanReadInfrastructure() throws Exception {
        mockMvc.perform(get(LOTS).servletPath(LOTS))
                .andExpect(status().isOk()).andExpect(jsonPath("$").isArray());
    }

    @Test
    @WithMockUser(roles = "PARKING_ADMIN")
    void infrastructureStillValidatesInput() throws Exception {
        mockMvc.perform(post(LOTS).servletPath(LOTS)
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void vehicleApiIsAbsentInI1AndProtectedInI2() throws Exception {
        String path = "/api/vehicles";
        mockMvc.perform(get(path).servletPath(path))
                .andExpect(PROTOTYPE ? status().isNotFound() : status().isUnauthorized());
    }

    @Test
    void registrationIsAbsentInI1AndValidatedInI2() throws Exception {
        String path = "/api/auth/register";
        mockMvc.perform(post(path).servletPath(path)
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(PROTOTYPE ? status().isNotFound() : status().isBadRequest());
    }

    @Test
    @WithMockUser(roles = "PARKING_ADMIN")
    void laterEndpointsStayUnavailableEvenToAdministrator() throws Exception {
        for (String path : new String[]{"/api/reservations", "/api/admin/users/00000000-0000-0000-0000-000000000001/reservations"}) {
            mockMvc.perform(post(path).servletPath(path).contentType(MediaType.APPLICATION_JSON).content("{}"))
                    .andExpect(status().isNotFound());
        }
        String availability = "/api/parking/levels/00000000-0000-0000-0000-000000000001/availability";
        mockMvc.perform(get(availability).servletPath(availability)).andExpect(status().isNotFound());
    }
}
