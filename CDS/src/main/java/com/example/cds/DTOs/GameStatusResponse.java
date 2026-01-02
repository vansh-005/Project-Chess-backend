package com.example.cds.DTOs;

import com.example.cds.enums.ResultOfGame;
import com.example.cds.enums.State;

public record GameStatusResponse(
        Long gameId,
        State state,
        ResultOfGame result
) {}

