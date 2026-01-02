package com.example.cds.service;

import com.example.cds.repositories.RoundRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Transactional
public class RoundIngestionService {
    private final RoundRepository roundRepository;

}
