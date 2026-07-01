package com.example.cache.service;

import com.example.cache.dto.CachedInvoice;
import com.example.cache.dto.CachedSubscription;
import com.example.cache.dto.PageResponse;
import com.example.cache.dto.UserInfoResponse;
import com.example.cache.repository.UserCacheRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class UserInfoService {

    private final UserCacheRepository cacheRepository;

    public UserInfoResponse getUserInfo(UUID userId, int page, int size) {
        List<CachedSubscription> activeSubscriptions = cacheRepository.getActiveSubscriptions(userId);

        long total = cacheRepository.countInvoices(userId);
        List<CachedInvoice> invoicesPage = cacheRepository.getInvoicesPage(userId, page, size);

        int totalPages = size == 0 ? 0 : (int) Math.ceil((double) total / size);

        PageResponse<CachedInvoice> pagedInvoices = PageResponse.<CachedInvoice>builder()
                .content(invoicesPage)
                .page(page)
                .size(size)
                .totalElements(total)
                .totalPages(totalPages)
                .build();

        return UserInfoResponse.builder()
                .userId(userId)
                .activeSubscriptions(activeSubscriptions)
                .invoices(pagedInvoices)
                .build();
    }
}
