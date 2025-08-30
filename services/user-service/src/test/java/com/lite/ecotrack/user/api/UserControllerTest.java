package com.lite.ecotrack.user.api;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lite.ecotrack.user.api.dto.CreateUserRequest;
import com.lite.ecotrack.user.domain.User;
import com.lite.ecotrack.user.repo.UserRepository;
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
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = UserController.class)
@Import(UserControllerTest.TestConfig.class)
class UserControllerTest {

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
    UserRepository userRepository;

    @Test
    void register_returns200_onValidRequest() throws Exception {
        CreateUserRequest req = new CreateUserRequest("bob@example.com", "Bob");
        User saved = new User();
        saved.setId(1L);
        saved.setEmail(req.email());
        saved.setName(req.name());
        when(userRepository.save(ArgumentMatchers.any(User.class))).thenReturn(saved);

        mockMvc.perform(post("/api/v1/users/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1L))
                .andExpect(jsonPath("$.email").value("bob@example.com"))
                .andExpect(jsonPath("$.name").value("Bob"));
    }

    @Test
    void register_returns400_onValidationError() throws Exception {
        // invalid email and blank name
        String payload = "{\"email\":\"not-an-email\",\"name\":\"\"}";
        mockMvc.perform(post("/api/v1/users/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isBadRequest());
    }
}
