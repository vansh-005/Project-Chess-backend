package com.example.orchestrator.services;


import com.example.orchestrator.DTO.ActiveBroadcast;
import com.example.orchestrator.DTO.BroadcastResponse;
import com.example.orchestrator.DTO.RoundAndTourMetadata;
import com.example.orchestrator.events.OngoingRoundsSnapshotEvent;
import com.example.orchestrator.events.RoundStartEvent;
import com.example.orchestrator.messages.EventEnvelope;
import com.example.orchestrator.messages.RabbitRoundDomainPublisher;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class BroadcastActivityDetector {
    // Job is to poll lichess periodically using @Scheduled and check with lichess for live rounds
    // then give a list of live rounds to RoundScheduling

    private static final Logger log = LoggerFactory.getLogger(BroadcastActivityDetector.class);
    @Qualifier("lichessRestTemplate")
    private final RestTemplate lichessRestTemplate;
    private final RoundLifecycleRegistry roundLifecycleRegistry;
    private final InProcessRoundEventPublisher inProcessRoundEventPublisher;
    public final RabbitRoundDomainPublisher rabbitRoundDomainPublisher;

    @Value("${lichess.base-url}")
    private String lichessBaseUrl;



    @Scheduled(fixedDelayString = "${broadcast.polling.delay:15000}")
    public void detectActiveBroadcasts() {
        try{
            log.info("Checking active broadcasts");
            URI uri = UriComponentsBuilder
                    .fromHttpUrl(lichessBaseUrl + "/broadcast/top")
                    .queryParam("page", 1)
                    .queryParam("html", false)
                    .build()
                    .toUri();

//            System.out.println(uri);

            ResponseEntity<BroadcastResponse> response =
                    lichessRestTemplate.exchange(
                        uri,
                        HttpMethod.GET,
                        HttpEntity.EMPTY,
                        BroadcastResponse.class
                    );

            BroadcastResponse body = response.getBody();
            if(body == null || body.getActive() == null){
                System.out.println("Empty broadcast response from lichess");
                return;
            }
            List<ActiveBroadcast> activeBroadcasts = body.getActive();

            log.info("Total active: " + activeBroadcasts.size());
            List<RoundAndTourMetadata> ongoingRounds = new ArrayList<>();
            Integer ongoingCount = 0;
            for (ActiveBroadcast broadcast : activeBroadcasts) {
                if (Boolean.TRUE.equals(broadcast.getRound().getOngoing())) {
                    log.info(broadcast.getTour().getName());
                    ongoingCount++;
                    // Resdis SETNX
                    Boolean firstTime = roundLifecycleRegistry.
                            markRoundStartedIfFirstTime(broadcast.getRound().getId(),broadcast.getTour().getId());

                    // TODO: emit RoundStartEvent for CDS

                    if(firstTime) {
                        RoundStartEvent event = new RoundStartEvent(broadcast.getRound().getId(), Instant.now());
                        rabbitRoundDomainPublisher.publishRoundStarted(event);
                    }
                    RoundAndTourMetadata currentRound = new RoundAndTourMetadata(broadcast.getRound().getId(), broadcast.getTour().getId(), broadcast.getTour().getName());
                    ongoingRounds.add(currentRound);
                }

                // Handoff to scheduler
                OngoingRoundsSnapshotEvent ongoingRoundsSnapshotEvent = new OngoingRoundsSnapshotEvent(ongoingRounds);
                inProcessRoundEventPublisher.publishRoundStarted(ongoingRoundsSnapshotEvent);

            }
            log.info("Ongoing count: " + ongoingCount);

        }catch (Exception e){
            System.out.println("Polling failed " + e);
        }
    }
}


