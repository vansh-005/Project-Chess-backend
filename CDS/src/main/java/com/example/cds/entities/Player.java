package com.example.cds.entities;

import jakarta.persistence.*;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Entity
@NoArgsConstructor

public class Player {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String firstName;
    private String lastName;

    private String lichessPlayerName;

    @Column(nullable = true)
    private String fideId;

    @Column(nullable = true)
    private Integer fideRating;

    @Column(nullable = true)
    private String fideTitle;

}
