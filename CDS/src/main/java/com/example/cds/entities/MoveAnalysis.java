package com.example.cds.entities;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

@Entity
@Getter
@Setter
@Table(name = "move_analysis")
public class MoveAnalysis {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "move_id", nullable = false)
    private Move move; // FK to moves

    @Column(name = "game_id", nullable = false)
    private String gameId;

    @Column(name = "eval_cp")
    private Double evalCp;

    @Column(name = "eval_mate")
    private Integer evalMate;

    @Column
    private Integer depth;

    @Column(name = "classification", length = 64)
    private String classification; // or Enum mapping

    @Column(name = "engine_name")
    private String engineName;

    @Column(name = "engine_version")
    private String engineVersion;

    @Column(name = "analyzed_at")
    private Instant analyzedAt = Instant.now();

    // getters/setters...
}

