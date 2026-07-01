package com.example.cache.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CachedSubscription {
    private UUID subscriptionId;
    private SubscriptionType type;
    private String typeName;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate activationDate;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate deactivationDate;

    private boolean active;
}
