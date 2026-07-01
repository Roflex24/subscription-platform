package com.example.cache.controller;

import com.example.cache.dto.CachedInvoice;
import com.example.cache.dto.CachedSubscription;
import com.example.cache.dto.PageResponse;
import com.example.cache.dto.SubscriptionType;
import com.example.cache.dto.UserInfoResponse;
import com.example.cache.exception.GlobalExceptionHandler;
import com.example.cache.repository.UserCacheRepository;
import com.example.cache.service.UserInfoService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class UserInfoControllerTest {

    @Mock
    private UserInfoService userInfoService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        UserInfoController controller = new UserInfoController(userInfoService);
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void getUserInfo_shouldReturn200WithData() throws Exception {
        UUID userId = UUID.randomUUID();

        CachedSubscription subscription = CachedSubscription.builder()
                .subscriptionId(UUID.randomUUID())
                .type(SubscriptionType.BASIC)
                .typeName("Basic")
                .activationDate(LocalDate.now())
                .active(true)
                .build();

        CachedInvoice invoice = CachedInvoice.builder()
                .invoiceId(UUID.randomUUID())
                .billingDate(LocalDate.now())
                .amount(new BigDecimal("100.00"))
                .subscriptionType(SubscriptionType.BASIC)
                .subscriptionName("Basic")
                .activationDate(LocalDate.now())
                .build();

        UserInfoResponse response = UserInfoResponse.builder()
                .userId(userId)
                .activeSubscriptions(List.of(subscription))
                .invoices(PageResponse.<CachedInvoice>builder()
                        .content(List.of(invoice))
                        .page(0)
                        .size(10)
                        .totalElements(1)
                        .totalPages(1)
                        .build())
                .build();

        when(userInfoService.getUserInfo(eq(userId), eq(0), eq(10))).thenReturn(response);

        mockMvc.perform(get("/api/v1/users/{userId}", userId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(userId.toString()))
                .andExpect(jsonPath("$.activeSubscriptions.length()").value(1))
                .andExpect(jsonPath("$.invoices.content.length()").value(1))
                .andExpect(jsonPath("$.invoices.totalElements").value(1));
    }

    @Test
    void getUserInfo_shouldUseProvidedPaginationParams() throws Exception {
        UUID userId = UUID.randomUUID();
        UserInfoResponse response = UserInfoResponse.builder()
                .userId(userId)
                .activeSubscriptions(List.of())
                .invoices(PageResponse.<CachedInvoice>builder()
                        .content(List.of())
                        .page(2)
                        .size(5)
                        .totalElements(0)
                        .totalPages(0)
                        .build())
                .build();

        when(userInfoService.getUserInfo(eq(userId), eq(2), eq(5))).thenReturn(response);

        mockMvc.perform(get("/api/v1/users/{userId}", userId)
                        .param("page", "2")
                        .param("size", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.invoices.page").value(2))
                .andExpect(jsonPath("$.invoices.size").value(5));
    }

    @Test
    void getUserInfo_shouldReturn503WhenRedisUnavailable() throws Exception {
        UUID userId = UUID.randomUUID();

        when(userInfoService.getUserInfo(eq(userId), eq(0), eq(10)))
                .thenThrow(new UserCacheRepository.RedisUnavailableException("down", new RuntimeException()));

        mockMvc.perform(get("/api/v1/users/{userId}", userId))
                .andExpect(status().isServiceUnavailable());
    }
}
