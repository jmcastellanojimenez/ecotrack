package com.lite.ecotrack.tracking.api;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lite.ecotrack.tracking.api.dto.CreateActivityRequest;
import com.lite.ecotrack.tracking.domain.Activity;
import com.lite.ecotrack.tracking.repo.ActivityRepository;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = TrackingController.class)
@Import(TrackingControllerTest.TestConfig.class)
class TrackingControllerTest {

    @Configuration
    static class TestConfig {
        @Bean
        SimpleMeterRegistry meterRegistry() { return new SimpleMeterRegistry(); }
    }

    @Autowired
    MockMvc mockMvc;

    @Autowired
    ObjectMapper objectMapper;

    @MockBean
    ActivityRepository activityRepository;

    @MockBean
    KafkaTemplate<String, Object> kafkaTemplate;

    @Test
    void ingest_returns200_onValidRequest() throws Exception {
        CreateActivityRequest req = new CreateActivityRequest(10L, "transport", 4.5);
        Activity saved = new Activity();
        saved.setId(100L);
        saved.setUserId(req.userId());
        saved.setActivityType(req.activityType());
        saved.setCarbonFootprint(req.carbonFootprint());
        when(activityRepository.save(ArgumentMatchers.any(Activity.class))).thenReturn(saved);

        mockMvc.perform(post("/api/v1/activities")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(100L))
                .andExpect(jsonPath("$.userId").value(10L))
                .andExpect(jsonPath("$.activityType").value("transport"))
                .andExpect(jsonPath("$.carbonFootprint").value(4.5));
    }

    @Test
    void ingest_returns400_onValidationError() throws Exception {
        String invalid = "{\"userId\":null,\"activityType\":\"\",\"carbonFootprint\":-1}";
        mockMvc.perform(post("/api/v1/activities")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalid))
                .andExpect(status().isBadRequest());
    }
}
