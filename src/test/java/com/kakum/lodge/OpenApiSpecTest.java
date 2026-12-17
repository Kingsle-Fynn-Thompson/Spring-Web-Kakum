package com.kakum.lodge;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class OpenApiSpecTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void theBookingEndpointDocumentsEveryOutcome() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/cabins/{cabinId}/bookings'].post.responses['201']").exists())
                .andExpect(jsonPath("$.paths['/api/cabins/{cabinId}/bookings'].post.responses['200']").exists())
                .andExpect(jsonPath("$.paths['/api/cabins/{cabinId}/bookings'].post.responses['400']").exists())
                .andExpect(jsonPath("$.paths['/api/cabins/{cabinId}/bookings'].post.responses['404']").exists())
                .andExpect(jsonPath("$.paths['/api/cabins/{cabinId}/bookings'].post.responses['409']").exists());
    }

    @Test
    void theAvailabilityEndpointIsDocumented() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(jsonPath("$.paths['/api/cabins/{cabinId}/availability'].get.responses['200']").exists())
                .andExpect(jsonPath("$.paths['/api/cabins/{cabinId}/availability'].get.responses['404']").exists());
    }

    @Test
    void theErrorShapeIncludesTheCodeField() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(jsonPath("$.components.schemas.ApiError.properties.code").exists());
    }

    @Test
    void theExistingEndpointsAreStillThere() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(jsonPath("$.paths['/api/bookings']").exists())
                .andExpect(jsonPath("$.paths['/api/bookings/{id}']").exists())
                .andExpect(jsonPath("$.paths['/api/cabins']").exists());
    }
}