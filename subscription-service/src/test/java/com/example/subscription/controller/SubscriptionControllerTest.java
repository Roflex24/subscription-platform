package com.example.subscription.controller;

import com.example.subscription.dto.SubscriptionDto;
import com.example.subscription.exception.GlobalExceptionHandler;
import com.example.subscription.exception.SubscriptionAlreadyActiveException;
import com.example.subscription.enums.SubscriptionType;
import com.example.subscription.service.SubscriptionService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDate;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class SubscriptionControllerTest {

    @Mock
    private SubscriptionService subscriptionService;

    private MockMvc mockMvc;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @BeforeEach
    void setUp() {
        SubscriptionController controller = new SubscriptionController(subscriptionService);
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
        objectMapper.findAndRegisterModules();
    }

    @Test
    void activate_shouldReturn201OnSuccess() throws Exception {
        UUID userId = UUID.randomUUID();
        SubscriptionDto.ActivateRequest request = new SubscriptionDto.ActivateRequest();
        request.setUserId(userId);
        request.setType(SubscriptionType.BASIC);
        request.setActivationDate(LocalDate.now());

        SubscriptionDto.Response response = new SubscriptionDto.Response();
        response.setId(UUID.randomUUID());
        response.setUserId(userId);
        response.setType(SubscriptionType.BASIC);
        response.setActive(true);
        response.setActivationDate(LocalDate.now());

        when(subscriptionService.activate(any())).thenReturn(response);

        mockMvc.perform(post("/api/v1/subscriptions/activate")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.userId").value(userId.toString()))
                .andExpect(jsonPath("$.active").value(true));
    }

    @Test
    void activate_shouldReturn400WhenActivationDateInPast() throws Exception {
        UUID userId = UUID.randomUUID();
        String body = """
                {
                  "userId": "%s",
                  "type": "BASIC",
                  "activationDate": "2026-01-01"
                }
                """.formatted(userId);

        mockMvc.perform(post("/api/v1/subscriptions/activate")
                        .contentType("application/json")
                        .content(body))
                .andExpect(status().isBadRequest());
    }

    @Test
    void activate_shouldReturn409WhenAlreadyActive() throws Exception {
        UUID userId = UUID.randomUUID();
        SubscriptionDto.ActivateRequest request = new SubscriptionDto.ActivateRequest();
        request.setUserId(userId);
        request.setType(SubscriptionType.PRO);
        request.setActivationDate(LocalDate.now());

        when(subscriptionService.activate(any()))
                .thenThrow(new SubscriptionAlreadyActiveException("already active"));

        mockMvc.perform(post("/api/v1/subscriptions/activate")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict());
    }

    @Test
    void deactivate_shouldReturn200OnSuccess() throws Exception {
        UUID userId = UUID.randomUUID();
        SubscriptionDto.DeactivateRequest request = new SubscriptionDto.DeactivateRequest();
        request.setUserId(userId);
        request.setType(SubscriptionType.BASIC);

        SubscriptionDto.Response response = new SubscriptionDto.Response();
        response.setUserId(userId);
        response.setActive(false);

        when(subscriptionService.deactivate(any())).thenReturn(response);

        mockMvc.perform(post("/api/v1/subscriptions/deactivate")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));
    }
}
