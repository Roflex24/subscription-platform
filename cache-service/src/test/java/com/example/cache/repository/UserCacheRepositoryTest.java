package com.example.cache.repository;

import com.example.cache.dto.CachedInvoice;
import com.example.cache.dto.CachedSubscription;
import com.example.cache.dto.SubscriptionType;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.QueryTimeoutException;
import org.springframework.data.redis.core.HashOperations;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ZSetOperations;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserCacheRepositoryTest {

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private HashOperations<String, Object, Object> hashOperations;

    @Mock
    private ZSetOperations<String, String> zSetOperations;

    private final ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());

    private UserCacheRepository repository;

    @BeforeEach
    void setUp() {
        repository = new UserCacheRepository(redisTemplate, objectMapper);
    }

    @Test
    void getActiveSubscriptions_shouldThrowRedisUnavailableExceptionWhenRedisDown() {
        UUID userId = UUID.randomUUID();
        when(redisTemplate.opsForHash()).thenReturn(hashOperations);
        when(hashOperations.values(any())).thenThrow(new QueryTimeoutException("Redis timeout"));

        assertThatThrownBy(() -> repository.getActiveSubscriptions(userId))
                .isInstanceOf(UserCacheRepository.RedisUnavailableException.class);
    }

    @Test
    void getActiveSubscriptions_shouldDeserializeStoredJsonIntoCachedSubscription() throws Exception {
        UUID userId = UUID.randomUUID();
        CachedSubscription subscription = CachedSubscription.builder()
                .subscriptionId(UUID.randomUUID())
                .type(SubscriptionType.BASIC)
                .typeName("Basic")
                .activationDate(LocalDate.of(2026, 7, 1))
                .active(true)
                .build();
        String json = objectMapper.writeValueAsString(subscription);

        when(redisTemplate.opsForHash()).thenReturn(hashOperations);
        when(hashOperations.values(any())).thenReturn(List.of(json));

        List<CachedSubscription> result = repository.getActiveSubscriptions(userId);

        assertThat(result).containsExactly(subscription);
    }

    @Test
    void upsertSubscription_shouldNotThrowWhenRedisUnavailable() {
        UUID userId = UUID.randomUUID();
        CachedSubscription subscription = CachedSubscription.builder()
                .subscriptionId(UUID.randomUUID())
                .type(SubscriptionType.BASIC)
                .typeName("Basic")
                .activationDate(LocalDate.now())
                .active(true)
                .build();

        when(redisTemplate.opsForHash()).thenReturn(hashOperations);
        doThrow(new QueryTimeoutException("Redis timeout"))
                .when(hashOperations).put(any(), any(), any());

        repository.upsertSubscription(userId, subscription);
    }

    @Test
    void appendInvoice_shouldUsePlainStringIdAsZSetMemberMatchingHashKey() {
        UUID userId = UUID.randomUUID();
        UUID invoiceId = UUID.randomUUID();
        CachedInvoice invoice = CachedInvoice.builder()
                .invoiceId(invoiceId)
                .billingDate(LocalDate.of(2026, 7, 1))
                .amount(new BigDecimal("100.00"))
                .subscriptionType(SubscriptionType.BASIC)
                .subscriptionName("Basic")
                .activationDate(LocalDate.of(2026, 7, 1))
                .build();

        when(redisTemplate.opsForZSet()).thenReturn(zSetOperations);
        when(redisTemplate.opsForHash()).thenReturn(hashOperations);

        repository.appendInvoice(userId, invoice);
        repository.appendInvoice(userId, invoice);

        ArgumentCaptor<String> memberCaptor = ArgumentCaptor.forClass(String.class);
        verify(zSetOperations, times(2))
                .add(any(), memberCaptor.capture(), eq(invoice.getBillingDate().toEpochDay() * 1.0));

        for (String member : memberCaptor.getAllValues()) {
            assertThat(member).isEqualTo(invoiceId.toString());
        }

        ArgumentCaptor<Object> hashKeyCaptor = ArgumentCaptor.forClass(Object.class);
        verify(hashOperations, times(2)).put(any(), hashKeyCaptor.capture(), any());
        for (Object hashKey : hashKeyCaptor.getAllValues()) {
            assertThat(hashKey).isEqualTo(invoiceId.toString());
        }
    }

    @Test
    void getInvoicesPage_shouldThrowRedisUnavailableExceptionWhenRedisDown() {
        UUID userId = UUID.randomUUID();
        when(redisTemplate.opsForZSet()).thenReturn(zSetOperations);
        when(zSetOperations.reverseRange(any(), anyLong(), anyLong()))
                .thenThrow(new QueryTimeoutException("Redis timeout"));

        assertThatThrownBy(() -> repository.getInvoicesPage(userId, 0, 10))
                .isInstanceOf(UserCacheRepository.RedisUnavailableException.class);
    }

    @Test
    void getInvoicesPage_shouldReturnEmptyListWhenNoInvoicesIndexed() {
        UUID userId = UUID.randomUUID();
        when(redisTemplate.opsForZSet()).thenReturn(zSetOperations);
        when(zSetOperations.reverseRange(any(), anyLong(), anyLong())).thenReturn(Set.of());

        List<CachedInvoice> result = repository.getInvoicesPage(userId, 0, 10);

        assertThat(result).isEmpty();
    }

    @Test
    void getInvoicesPage_shouldDeserializeStoredJsonIntoCachedInvoiceUsingIdFromZSet() throws Exception {
        UUID userId = UUID.randomUUID();
        UUID invoiceId = UUID.randomUUID();
        CachedInvoice invoice = CachedInvoice.builder()
                .invoiceId(invoiceId)
                .billingDate(LocalDate.of(2026, 7, 1))
                .amount(new BigDecimal("100.00"))
                .subscriptionType(SubscriptionType.BASIC)
                .subscriptionName("Basic")
                .activationDate(LocalDate.of(2026, 7, 1))
                .build();
        String json = objectMapper.writeValueAsString(invoice);

        when(redisTemplate.opsForZSet()).thenReturn(zSetOperations);
        when(zSetOperations.reverseRange(any(), eq(0L), eq(9L))).thenReturn(Set.of(invoiceId.toString()));

        when(redisTemplate.opsForHash()).thenReturn(hashOperations);
        when(hashOperations.multiGet(any(), eq(List.of(invoiceId.toString())))).thenReturn(List.of(json));

        List<CachedInvoice> result = repository.getInvoicesPage(userId, 0, 10);

        assertThat(result).containsExactly(invoice);
    }

    @Test
    void countInvoices_shouldReturnZeroWhenNoInvoicesExist() {
        UUID userId = UUID.randomUUID();
        when(redisTemplate.opsForZSet()).thenReturn(zSetOperations);
        when(zSetOperations.size(any())).thenReturn(null);

        long count = repository.countInvoices(userId);

        assertThat(count).isZero();
    }

    @Test
    void countInvoices_shouldThrowRedisUnavailableExceptionWhenRedisDown() {
        UUID userId = UUID.randomUUID();
        when(redisTemplate.opsForZSet()).thenReturn(zSetOperations);
        when(zSetOperations.size(any())).thenThrow(new QueryTimeoutException("Redis timeout"));

        assertThatThrownBy(() -> repository.countInvoices(userId))
                .isInstanceOf(UserCacheRepository.RedisUnavailableException.class);
    }
}