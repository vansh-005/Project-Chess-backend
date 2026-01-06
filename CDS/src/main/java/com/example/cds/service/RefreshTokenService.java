package com.example.cds.service;

import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class RefreshTokenService {

    // TODO: Add DB later here

    private final Map<String, String> store = new ConcurrentHashMap<>();

    public String create(String username) {
        String token = UUID.randomUUID().toString();
        store.put(token, username);
        return token;
    }

    public String validate(String token) {
        return store.get(token);
    }

}
