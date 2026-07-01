package com.example.subscription.dto;

import com.example.subscription.enums.SubscriptionType;
import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDate;
import java.util.UUID;

public class SubscriptionDto {

    @Data
    public static class ActivateRequest {
        @NotNull(message = "userId is required")
        private UUID userId;

        @NotNull(message = "type is required")
        private SubscriptionType type;

        @NotNull(message = "activationDate is required")
        @FutureOrPresent(message = "activationDate cannot be in the past")
        @JsonFormat(pattern = "yyyy-MM-dd")
        private LocalDate activationDate;
    }

    @Data
    public static class DeactivateRequest {
        @NotNull(message = "userId is required")
        private UUID userId;

        @NotNull(message = "type is required")
        private SubscriptionType type;
    }

    @Data
    public static class Response {
        private UUID id;
        private UUID userId;
        private SubscriptionType type;
        private String typeName;
        private LocalDate activationDate;
        private LocalDate deactivationDate;
        private boolean active;
    }
}
