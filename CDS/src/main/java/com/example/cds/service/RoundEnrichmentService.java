package com.example.cds.service;

import com.example.cds.DTOs.GameDto;
import com.example.cds.DTOs.LichessRoundBroadcastResponse;
import com.example.cds.DTOs.RoundStartDto;
import com.example.cds.entities.*;
import com.example.cds.enums.ResultOfGame;
import com.example.cds.enums.State;
import com.example.cds.enums.Status;
import com.example.cds.repositories.*;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class RoundEnrichmentService {

    private final RestTemplate restTemplate;
    private final RoundEnrichmentJobRepository jobRepository;
    private final RoundEnrichmentProcessor roundEnrichmentProcessor;

    @Value("${lichess.base-url}")
    private String baseUrl;

    public void processRoundStart(RoundEnrichmentJob job) {
        try{
            String url = baseUrl + "/broadcast/-/-/" + job.getRoundId();
            // call lichess using rest template

            LichessRoundBroadcastResponse response =
                    restTemplate.getForObject(url, LichessRoundBroadcastResponse.class);


            if (response == null || response.getGames() == null) {
                throw new IllegalStateException("Empty broadcast response");
            }

            roundEnrichmentProcessor.persistAndEmitJob(response, job);
        }catch (Exception e){
            handleFailure(job, e);
        }
    }



    private void handleFailure(RoundEnrichmentJob job, Exception e) {
        job.setNextRunAt(Instant.now().plusSeconds(2L *job.getAttempts()));
        job.setAttempts(job.getAttempts() + 1);
        if (job.getAttempts() >= 5) {
            job.setStatus(Status.FAILED);
            log.error("Round enrichment permanently failed for round {}", job.getRoundId(), e);
        } else {
            job.setStatus(Status.PENDING);
            log.warn("Round enrichment retry {} for round {}", job.getAttempts(), job.getRoundId());
        }
        jobRepository.save(job);
    }

}
