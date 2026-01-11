package com.example.cds.entities;

import com.example.cds.enums.Status;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import javax.annotation.processing.Generated;
import java.time.Instant;
import java.time.LocalDateTime;

@Entity
@Getter
@Setter
@NoArgsConstructor
public class RoundEnrichmentJob {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String roundId;

    @Enumerated(EnumType.STRING)
    private Status status;

    private int attempts;

    private Instant nextRunAt;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;


    public RoundEnrichmentJob(String roundId){
        this.roundId = roundId;
    }


    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
        status = Status.PENDING;
        nextRunAt = Instant.now();
        attempts = 0;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
