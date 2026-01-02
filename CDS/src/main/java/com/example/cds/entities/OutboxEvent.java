package com.example.cds.entities;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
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

    private Instant occuredAt;

    private String payload;

    private boolean pending;
}
