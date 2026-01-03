package com.example.cds.repositories;

import com.example.cds.entities.MoveAnalysis;
import com.example.cds.entities.OutboxEvent;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface MoveAnalysisRepository extends JpaRepository<MoveAnalysis, Long> {
//    List<OutboxEvent> findByStatusAndAvailableAtBefore(String status, Instant before, Pageable p);
//    Optional<OutboxEvent> findByEventId(String eventId);

}