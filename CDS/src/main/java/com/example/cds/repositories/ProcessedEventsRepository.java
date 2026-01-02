package com.example.cds.repositories;

import com.example.cds.entities.ProcessedEvents;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProcessedEventsRepository extends JpaRepository<ProcessedEvents, String> {
}