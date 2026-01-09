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
@RequestMapping("/api/users/{username}/subscriptions")
@RequiredArgsConstructor
public class SubscriptionController {

    private final SubscriptionService subscriptionService;

    @PostMapping
    public SubscriptionResponse create(
            @PathVariable String username,
            @RequestBody CreateSubscriptionReq req
    ) {
        return subscriptionService.createSubscription(username, req);
    }

    @GetMapping
    public Page<SubscriptionResponse> list(
            @PathVariable String username,
            Pageable pageable
    ) {
        return subscriptionService.getUserSubscriptions(username, pageable);
    }

    @DeleteMapping("/{subscriptionId}")
    public ResponseEntity<String> delete(
            @PathVariable String username,
            @PathVariable Long subscriptionId
    ) {
        subscriptionService.deleteSubscription(username, subscriptionId);
        return ResponseEntity.ok("Deleted");
    }
}
