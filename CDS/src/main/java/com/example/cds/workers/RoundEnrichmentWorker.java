package com.example.cds.workers;


import com.example.cds.DTOs.GameDto;
import com.example.cds.DTOs.LichessRoundBroadcastResponse;
import com.example.cds.DTOs.RoundStartDto;
import com.example.cds.entities.*;
import com.example.cds.enums.ResultOfGame;
import com.example.cds.enums.State;
import com.example.cds.enums.Status;
import com.example.cds.repositories.*;
import com.example.cds.service.RoundEnrichmentService;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class RoundEnrichmentWorker {

    private final RoundEnrichmentJobRepository jobRepository;
    private final ThreadPoolTaskExecutor roundStartExecutor;
    private final RoundEnrichmentService roundEnrichmentService;

    private int batchSize = 4;


    @Scheduled(fixedDelay = 5000)
    public void pollForRoundEnrichment() {
        List<RoundEnrichmentJob> jobs = jobRepository
                .findNextJobs(Status.PENDING.name(), PageRequest.of(0, batchSize));
        for(RoundEnrichmentJob job : jobs) {
            roundStartExecutor.submit(() -> roundEnrichmentService.processRoundStart(job));
        }
    }
}
