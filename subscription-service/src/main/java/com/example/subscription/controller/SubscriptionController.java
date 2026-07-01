package com.example.subscription.controller;

import com.example.subscription.dto.SubscriptionDto;
import com.example.subscription.service.SubscriptionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/subscriptions")
@RequiredArgsConstructor
public class SubscriptionController {

    private final SubscriptionService subscriptionService;

    @PostMapping("/activate")
    public ResponseEntity<SubscriptionDto.Response> activate(
            @Valid @RequestBody SubscriptionDto.ActivateRequest request) {
        SubscriptionDto.Response response = subscriptionService.activate(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/deactivate")
    public ResponseEntity<SubscriptionDto.Response> deactivate(
            @Valid @RequestBody SubscriptionDto.DeactivateRequest request) {
        SubscriptionDto.Response response = subscriptionService.deactivate(request);
        return ResponseEntity.ok(response);
    }
}
