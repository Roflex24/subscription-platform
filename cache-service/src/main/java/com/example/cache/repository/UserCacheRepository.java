package com.example.cache.repository;

import com.example.cache.dto.CachedInvoice;
import com.example.cache.dto.CachedSubscription;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Repository;

import java.time.Duration;
import java.util.*;


@Slf4j
@Repository
@RequiredArgsConstructor
public class UserCacheRepository {

    private static final String SUBSCRIPTIONS_KEY_PREFIX = "subscriptions:";
    private static final String INVOICES_INDEX_KEY_PREFIX = "invoices:";
    private static final String INVOICES_DATA_KEY_PREFIX = "invoice_data:";
    private static final Duration TTL = Duration.ofDays(30);

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    public void upsertSubscription(UUID userId, CachedSubscription subscription) {
        String key = subscriptionsKey(userId);
        try {
            redisTemplate.opsForHash().put(key, subscription.getSubscriptionId().toString(), toJson(subscription));
            redisTemplate.expire(key, TTL);
        } catch (DataAccessException ex) {
            log.error("Redis unavailable: failed to upsert subscription for user {}: {}", userId, ex.getMessage());
        }
    }

    public void removeSubscription(UUID userId, UUID subscriptionId) {
        String key = subscriptionsKey(userId);
        try {
            redisTemplate.opsForHash().delete(key, subscriptionId.toString());
        } catch (DataAccessException ex) {
            log.error("Redis unavailable: failed to remove subscription for user {}: {}", userId, ex.getMessage());
        }
    }

    public List<CachedSubscription> getActiveSubscriptions(UUID userId) {
        String key = subscriptionsKey(userId);
        try {
            List<Object> values = redisTemplate.opsForHash().values(key);
            List<CachedSubscription> result = new ArrayList<>();
            for (Object v : values) {
                result.add(fromJson((String) v, CachedSubscription.class));
            }
            return result;
        } catch (DataAccessException ex) {
            log.error("Redis unavailable: failed to fetch subscriptions for user {}: {}", userId, ex.getMessage());
            throw new RedisUnavailableException("Redis is unavailable", ex);
        }
    }

    public void appendInvoice(UUID userId, CachedInvoice invoice) {
        String indexKey = invoicesIndexKey(userId);
        String dataKey = invoicesDataKey(userId);
        String invoiceId = invoice.getInvoiceId().toString(); // единый формат ID везде

        try {
            double score = invoice.getBillingDate().toEpochDay();
            redisTemplate.opsForZSet().add(indexKey, invoiceId, score); // обычная строка, без JSON-кавычек
            redisTemplate.opsForHash().put(dataKey, invoiceId, toJson(invoice));
            redisTemplate.expire(indexKey, TTL);
            redisTemplate.expire(dataKey, TTL);
        } catch (DataAccessException ex) {
            log.error("Redis unavailable: failed to append invoice for user {}: {}", userId, ex.getMessage());
        }
    }

    public List<CachedInvoice> getInvoicesPage(UUID userId, int page, int size) {
        String indexKey = invoicesIndexKey(userId);
        String dataKey = invoicesDataKey(userId);
        try {
            long start = (long) page * size;
            long end = start + size - 1;

            Set<String> orderedIds = redisTemplate.opsForZSet().reverseRange(indexKey, start, end);
            if (orderedIds == null || orderedIds.isEmpty()) {
                return Collections.emptyList();
            }

            List<Object> ids = new ArrayList<>(orderedIds);
            List<Object> rawValues = redisTemplate.opsForHash().multiGet(dataKey, ids);

            List<CachedInvoice> result = new ArrayList<>();
            for (Object o : rawValues) {
                if (o != null) {
                    result.add(fromJson((String) o, CachedInvoice.class));
                }
            }
            return result;
        } catch (DataAccessException ex) {
            log.error("Redis unavailable: failed to fetch invoices for user {}: {}", userId, ex.getMessage());
            throw new RedisUnavailableException("Redis is unavailable", ex);
        }
    }

    public long countInvoices(UUID userId) {
        String indexKey = invoicesIndexKey(userId);
        try {
            Long size = redisTemplate.opsForZSet().size(indexKey);
            return size == null ? 0 : size;
        } catch (DataAccessException ex) {
            log.error("Redis unavailable: failed to count invoices for user {}: {}", userId, ex.getMessage());
            throw new RedisUnavailableException("Redis is unavailable", ex);
        }
    }

    private String subscriptionsKey(UUID userId) {
        return SUBSCRIPTIONS_KEY_PREFIX + userId;
    }

    private String invoicesIndexKey(UUID userId) {
        return INVOICES_INDEX_KEY_PREFIX + userId;
    }

    private String invoicesDataKey(UUID userId) {
        return INVOICES_DATA_KEY_PREFIX + userId;
    }

    private String toJson(Object o) {
        try {
            return objectMapper.writeValueAsString(o);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to serialize object for Redis", e);
        }
    }

    private <T> T fromJson(String json, Class<T> type) {
        try {
            return objectMapper.readValue(json, type);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to deserialize object from Redis", e);
        }
    }

    public static class RedisUnavailableException extends RuntimeException {
        public RedisUnavailableException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}