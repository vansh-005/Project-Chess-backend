package com.example.cds.controller;

import com.example.cds.DTOs.CreateSubscriptionReq;
import com.example.cds.DTOs.SubscriptionResponse;
import com.example.cds.entities.Subscription;
import com.example.cds.service.SubscriptionService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/users/{userId}/subscriptions")
@RequiredArgsConstructor
public class SubscriptionController {

    private final SubscriptionService subscriptionService;

    @PostMapping
    public SubscriptionResponse create(
            @PathVariable Long userId,
            @RequestBody CreateSubscriptionReq req
    ) {
        return subscriptionService.createSubscription(userId, req);
    }

    @GetMapping
    public Page<SubscriptionResponse> list(
            @PathVariable Long userId,
            Pageable pageable
    ) {
        return subscriptionService.getUserSubscriptions(userId, pageable);
    }

    @DeleteMapping("/{subscriptionId}")
    public ResponseEntity<String> delete(
            @PathVariable Long userId,
            @PathVariable Long subscriptionId
    ) {
        subscriptionService.deleteSubscription(userId, subscriptionId);
        return ResponseEntity.ok("Deleted");
    }
}
