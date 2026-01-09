package com.example.cds.repositories;

import com.example.cds.entities.OutboxEvent;
import jakarta.transaction.Transactional;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface OutboxEventRepository extends JpaRepository<OutboxEvent, Long> {
    List<OutboxEvent> findByPending(boolean pending);
    List<OutboxEvent> findTop100ByPendingTrueOrderByOccuredAtAsc();
    @Modifying
    @Transactional
    @Query("""
UPDATE OutboxEvent e
SET e.pending = false
WHERE e.id IN :ids
""")
    void markAsCompleted(@Param("ids") List<String> ids);
    List<OutboxEvent> findByStatusAndAvailableAtBefore(String status, Instant before, Pageable p);
    List<OutboxEvent> findByStatus(String status, Pageable p);
}