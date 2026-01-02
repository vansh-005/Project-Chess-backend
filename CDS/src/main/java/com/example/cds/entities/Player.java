package com.example.cds.entities;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Entity
@NoArgsConstructor
@Getter
@Setter
public class Player {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String firstName;
    private String lastName;

    @Column(unique = true)
    private String lichessPlayerName;

    @Column(nullable = true, unique = true)
    private String fideId;

    @Column(nullable = true)
    private Integer fideRating;

    @Column(nullable = true)
    private String fideTitle;

}
