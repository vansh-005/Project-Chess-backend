package com.example.cds.entities;

import com.example.cds.enums.State;
import com.example.cds.enums.Status;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@RequiredArgsConstructor
@Getter
@Setter
@AllArgsConstructor
public class OutboxEvent {
    @Id
    private String id;

    private String eventType;

    private String source;

    private int version;

    private Instant occuredAt = Instant.now();

    @Column(name = "payload", columnDefinition = "TEXT", nullable = false)
    private String payload;

    private boolean pending;



    // For game move event:


    private String status ;
    private Integer attempts = 0;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "available_at")
    private Instant availableAt = Instant.now();

//    @PrePersist
//    protected void onCreate() {
//        pending = true;
//    }
}

