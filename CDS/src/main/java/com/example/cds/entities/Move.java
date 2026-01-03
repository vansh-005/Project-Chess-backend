package com.example.cds.entities;

import com.example.cds.enums.Color;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

//import java.awt.*;
import java.time.Instant;

@Entity
@NoArgsConstructor
@Getter
@Setter
@Table(name = "moves",
        uniqueConstraints = @UniqueConstraint(columnNames = {"game_id", "move_number"}))
public class Move {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "game_id", nullable = false)
    private String gameId;

    @Column(name = "move_number", nullable = false)
    private Integer moveNumber; // half-move index

    @Enumerated(EnumType.STRING)
    @Column(nullable = true)
    private Color color; // WHITE/BLACK enum if you have it

    @Column(columnDefinition = "text")
    private String san;

    @Column(columnDefinition = "text")
    private String uci;

    @Column(columnDefinition = "text")
    private String fenAfter;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    // getters/setters, constructors...
}

