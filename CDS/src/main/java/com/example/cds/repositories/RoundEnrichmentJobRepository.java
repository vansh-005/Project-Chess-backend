package com.example.cds.repositories;

import com.example.cds.entities.RoundEnrichmentJob;
import com.example.cds.enums.Status;
import jakarta.transaction.Transactional;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface RoundEnrichmentJobRepository extends JpaRepository<RoundEnrichmentJob, Long> {

    @Transactional
    @Query(
            value = """
            SELECT *
            FROM round_enrichment_job
            WHERE status = :status AND next_run_at <= now()
            ORDER BY created_at
            FOR UPDATE SKIP LOCKED
            """,
            nativeQuery = true
    )
    List<RoundEnrichmentJob> findNextJobs(
            @Param("status") String status,
            Pageable pageable
    );
}