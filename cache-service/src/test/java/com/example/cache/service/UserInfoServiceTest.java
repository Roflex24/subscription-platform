package com.example.cache.service;

import com.example.cache.dto.CachedInvoice;
import com.example.cache.dto.CachedSubscription;
import com.example.cache.dto.SubscriptionType;
import com.example.cache.dto.UserInfoResponse;
import com.example.cache.repository.UserCacheRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserInfoServiceTest {

    @Mock
    private UserCacheRepository cacheRepository;

    @InjectMocks
    private UserInfoService userInfoService;

    @Test
    void getUserInfo_shouldReturnActiveSubscriptionsAndPagedInvoices() {
        UUID userId = UUID.randomUUID();

        CachedSubscription subscription = CachedSubscription.builder()
                .subscriptionId(UUID.randomUUID())
                .type(SubscriptionType.PRO)
                .typeName("PRO")
                .activationDate(LocalDate.now())
                .active(true)
                .build();

        CachedInvoice invoice = CachedInvoice.builder()
                .invoiceId(UUID.randomUUID())
                .billingDate(LocalDate.now())
                .amount(new BigDecimal("200.00"))
                .subscriptionType(SubscriptionType.PRO)
                .subscriptionName("PRO")
                .activationDate(LocalDate.now())
                .build();

        when(cacheRepository.getActiveSubscriptions(userId)).thenReturn(List.of(subscription));
        when(cacheRepository.countInvoices(userId)).thenReturn(15L);
        when(cacheRepository.getInvoicesPage(userId, 0, 10)).thenReturn(List.of(invoice));

        UserInfoResponse response = userInfoService.getUserInfo(userId, 0, 10);

        assertThat(response.getUserId()).isEqualTo(userId);
        assertThat(response.getActiveSubscriptions()).hasSize(1);
        assertThat(response.getInvoices().getContent()).hasSize(1);
        assertThat(response.getInvoices().getTotalElements()).isEqualTo(15);
        assertThat(response.getInvoices().getTotalPages()).isEqualTo(2);
        assertThat(response.getInvoices().getPage()).isEqualTo(0);
        assertThat(response.getInvoices().getSize()).isEqualTo(10);
    }

    @Test
    void getUserInfo_shouldReturnEmptyListsWhenNoData() {
        UUID userId = UUID.randomUUID();

        when(cacheRepository.getActiveSubscriptions(userId)).thenReturn(List.of());
        when(cacheRepository.countInvoices(userId)).thenReturn(0L);
        when(cacheRepository.getInvoicesPage(userId, 0, 10)).thenReturn(List.of());

        UserInfoResponse response = userInfoService.getUserInfo(userId, 0, 10);

        assertThat(response.getActiveSubscriptions()).isEmpty();
        assertThat(response.getInvoices().getContent()).isEmpty();
        assertThat(response.getInvoices().getTotalPages()).isZero();
    }
}
