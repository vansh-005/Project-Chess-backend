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

    List<OutboxEvent> findByStatusAndAvailableAtLessThanEqual(String status, Instant now ,Pageable p);

    @Query(
            value = """
    SELECT *
    FROM outbox_event
    WHERE status = 'PENDING'
      AND available_at <= now()
    ORDER BY created_at
    FOR UPDATE SKIP LOCKED
    LIMIT :limit
  """,
            nativeQuery = true
    )
    List<OutboxEvent> claimNextBatch(@Param("limit") int limit);

}