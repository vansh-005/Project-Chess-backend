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


    @Modifying
    @Transactional
    @Query("""
    
""")
    List<RoundEnrichmentJob> findNextJobs(
            @Param("status") Status status,
            Pageable pageable
    );
}