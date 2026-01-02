package com.example.cds.entities;

import com.example.cds.enums.NotificationChannels;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Entity
@Setter
@NoArgsConstructor
@Getter

public class NotificationPreferences {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    private boolean notifyBlunder;
    private boolean notifyBrilliant;
    private boolean notifyMistake;
    private boolean notifyGameStart;
    private boolean notifyGameEnd;

    @ElementCollection(fetch = FetchType.LAZY)
    @Enumerated(EnumType.STRING)
    @CollectionTable(
            name = "notification_channels",
            joinColumns = @JoinColumn(name = "notification_preference_id")
    )
    @Column(name = "channel")
    private List<NotificationChannels> notificationChannel;
}
