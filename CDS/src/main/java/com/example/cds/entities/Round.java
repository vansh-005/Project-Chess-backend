package com.example.cds.entities;

import com.example.cds.enums.State;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "Round", indexes = {
        @Index(name = "idx_round_state_startsat", columnList = "state, startsAt"),
        @Index(name = "idx_round_lichessid", columnList = "lichessId")
})
@Setter
@Getter
@NoArgsConstructor

public class Round {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique=true, nullable=false)
    private String lichessId;

//    @Column
    private String lichessUrl;

    private String name;

    private String slug;

    private Instant startsAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable=false)
    private State state;

    private boolean rated;

    private boolean startsAfterPrevious;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "tournament_id", nullable = false)
    private Tournament tournament;

//    @OneToMany(mappedBy = "round")
//    private List<Game> games = new ArrayList<>();

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }
    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
}