package com.example.cds.repositories;

import com.example.cds.entities.NotificationPreferences;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationPreferenceRepository extends JpaRepository<NotificationPreferences,Long> {
}
