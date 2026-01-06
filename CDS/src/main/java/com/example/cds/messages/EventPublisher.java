package com.example.cds.messages;

import com.example.cds.entities.OutboxEvent;
import com.example.cds.messages.events.EventEnvelope;
import com.example.cds.repositories.OutboxEventRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class EventPublisher {
    private final OutboxEventRepository outboxEventRepository;
    private final RabbitTemplate rabbitTemplate;

    @Value("${rabbitmq.notification.exchange}")
    private String exchangeName;

    @Scheduled(fixedDelay = 10000)
    public void publishEvents() {
        List<OutboxEvent> events = outboxEventRepository.findTop100ByPendingTrueOrderByOccuredAtAsc();

        List<String> completedEvents = new ArrayList<>();

        for (OutboxEvent event : events) {
            try{
                rabbitTemplate.convertAndSend(
                        exchangeName,
                        getRoutingKey(event.getEventType()),
                        new EventEnvelope(
                                event.getId(),
                                event.getEventType(),
                                event.getSource(),
                                event.getVersion(),
                                event.getOccuredAt(),
                                event.getPayload()
                        )
                );
                completedEvents.add(event.getId());
            }catch (Exception ex) {
                log.error("Unable to publish event: {}", event.getId());
            }
        }
        if(!completedEvents.isEmpty()) outboxEventRepository.markAsCompleted(completedEvents);
    }

    private String getRoutingKey(String eventType) {
        switch (eventType) {
            case "USER_CREATED" -> {
                return "user.created";
            }
            case "USER_UPDATED" -> {
                return "user.updated";
            }
            case "NOTIFICATION_PREFERENCE_UPDATED" -> {
                return "notification.preference.updated";
            }
            case "SUBSCRIPTION_CHANGED" -> {
                return  "subscription.changed";
            }
        }
        // TODO: Fix this outbox taking GAME_MOVE_PERSISTED also althogh not a bit concern we can just ignore it
        // just make sure events are not lost
        log.error("Invalid event type: {}", eventType);
        return "";
    }
}
