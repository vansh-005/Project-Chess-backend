package com.example.cds.service;

import com.example.cds.DTOs.CreateSubscriptionReq;
import com.example.cds.DTOs.SubscriptionResponse;
import com.example.cds.entities.OutboxEvent;
import com.example.cds.entities.Subscription;
import com.example.cds.entities.User;
import com.example.cds.enums.SubscriptionAction;
import com.example.cds.messages.events.SubscriptionChangedEvent;
import com.example.cds.repositories.OutboxEventRepository;
import com.example.cds.repositories.SubscriptionRepository;
import com.example.cds.repositories.UserRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class SubscriptionService {

    private static final Logger log = LoggerFactory.getLogger(SubscriptionService.class);
    private final SubscriptionRepository subscriptionRepository;
    private final UserRepository userRepository;
    private final ObjectMapper objectMapper;
    private final OutboxEventRepository outboxEventRepository;

    public SubscriptionResponse createSubscription(Long userId, CreateSubscriptionReq req) {

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        Subscription sub = new Subscription();
        sub.setUser(user);
        sub.setTargetType(req.targetType());
        sub.setTargetId(req.targetId());

        SubscriptionChangedEvent event = new SubscriptionChangedEvent(
                UUID.randomUUID().toString(),
                user.getUsername(),
                sub.getTargetType(),
                sub.getTargetId(),
                SubscriptionAction.ADD,
                Instant.now()
        );
        try{
                String payload = objectMapper.writeValueAsString(event);
                outboxEventRepository.save(
                        new OutboxEvent(
                                UUID.randomUUID().toString() + "-created-sub",
                                "SUBSCRIPTION_CHANGED",
                                "CDS",
                                1,
                                Instant.now(),
                                payload,
                                true
                        )
                );
                sub = subscriptionRepository.save(sub);

        }catch (Exception e){
            log.error("Error creating subscription ", e);
        }

        return toResponse(sub);
    }

    public Page<SubscriptionResponse> getUserSubscriptions(Long userId, Pageable pageable) {
        return subscriptionRepository
                .findAllByUserId(userId, pageable)
                .map(this::toResponse);
    }

    public void deleteSubscription(Long userId, Long subscriptionId) {


        Subscription sub = subscriptionRepository.findById(subscriptionId)
                .orElseThrow(() -> new RuntimeException("Subscription not found"));

        User user = sub.getUser();
        if (!user.getId().equals(userId)) {
            throw new RuntimeException("Forbidden");
        }
        SubscriptionChangedEvent event = new SubscriptionChangedEvent(
                UUID.randomUUID().toString(),
                user.getUsername(),
                sub.getTargetType(),
                sub.getTargetId(),
                SubscriptionAction.REMOVE,
                Instant.now()
        );
        try{
            String payload = objectMapper.writeValueAsString(event);
            outboxEventRepository.save(
                    new OutboxEvent(
                            UUID.randomUUID().toString() + "-created-sub",
                            "SUBSCRIPTION_CHANGED",
                            "CDS",
                            1,
                            Instant.now(),
                            payload,
                            true
                    )
            );
            subscriptionRepository.delete(sub);
        }catch (Exception e){
            log.error("Error creating subscription ", e);
        }
    }
    // NOTE: Id had a issue of being long
    // -------- mapper --------
    private SubscriptionResponse toResponse(Subscription s) {
        return new SubscriptionResponse(
                s.getId(),
                s.getTargetType(),
                s.getTargetId(),
                s.getCreatedAt()
        );
    }
}
