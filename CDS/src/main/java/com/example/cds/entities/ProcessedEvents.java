package com.example.cds.entities;


import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import lombok.NoArgsConstructor;

@Entity
@NoArgsConstructor
public class ProcessedEvents {
    @Id
    private String eventId;

    public ProcessedEvents(String eventId) {
        this.eventId = eventId;
    }
}
