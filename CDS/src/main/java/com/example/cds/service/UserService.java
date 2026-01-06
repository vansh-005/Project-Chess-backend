package com.example.cds.service;

import com.example.cds.DTOs.*;
import com.example.cds.entities.NotificationPreferences;
import com.example.cds.entities.OutboxEvent;
import com.example.cds.entities.User;
import com.example.cds.enums.NotificationChannels;
import com.example.cds.enums.NotificationType;
import com.example.cds.messages.events.UpdateNotificationPreferenceEvent;
import com.example.cds.messages.events.UserCreatedEvent;
import com.example.cds.repositories.OutboxEventRepository;
import com.example.cds.repositories.UserRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;

import java.time.Instant;
import java.util.*;

import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;


@Service
@RequiredArgsConstructor
@Transactional
@Slf4j
public class UserService {

    private final UserRepository userRepository;
    private final OutboxEventRepository outboxEventRepository;
    private final ObjectMapper objectMapper;
    private final PasswordEncoder passwordEncoder;

    public UserResponse createUser(CreateUserRequest userRequest) {

        User user = new User();
        user.setUsername(userRequest.username());
        user.setPassword(passwordEncoder.encode(userRequest.password()));
        user.setFirstName(userRequest.firstName());
        user.setLastName(userRequest.lastName());
        user.setEmail(userRequest.email());

        NotificationPreferences prefs = new NotificationPreferences();
        prefs.setNotifyBlunder(true);
        prefs.setNotifyBrilliant(true);
        prefs.setNotifyMistake(false);
        prefs.setNotifyGameStart(false);
        prefs.setNotifyGameEnd(false);
        prefs.setNotificationChannel(
                List.of(NotificationChannels.EMAIL, NotificationChannels.IN_APP)
        );

        prefs.setUser(user);
        user.setNotificationPreferences(prefs);

        user = userRepository.save(user);
        NotificationPreferencesResponse prefRes = new NotificationPreferencesResponse(prefs.isNotifyBlunder(),
                prefs.isNotifyBrilliant(),
                prefs.isNotifyMistake(),
                prefs.isNotifyGameStart(),
                prefs.isNotifyGameEnd(),
                prefs.getNotificationChannel()
        );

        Set<NotificationType> types = new HashSet<>();
        types.add(NotificationType.BLUNDER);
        types.add(NotificationType.BRILLIANT);
        types.add(NotificationType.EXCELLENT);
        types.add(NotificationType.INACCURACY);


        UserCreatedEvent event = new UserCreatedEvent(
                user.getUsername(),
                user.getFirstName(),
                user.getLastName(),
                user.getEmail(),
                types,
                List.of(NotificationChannels.EMAIL, NotificationChannels.IN_APP)
        );

        try {
            String payload = objectMapper.writeValueAsString(event);
            OutboxEvent outboxEvent = new OutboxEvent();
            outboxEvent.setId(UUID.randomUUID().toString() + "-user-created-event");
            outboxEvent.setPayload(payload);
            outboxEvent.setEventType("USER_CREATED");
            outboxEvent.setSource("CDS");
            outboxEvent.setVersion(1);
            outboxEvent.setPending(true);
            outboxEventRepository.save(outboxEvent);
        }catch (Exception e){
            log.warn("Cant convert payload to string: " ,e );
        }

        log.info("New user created event: {}", event);
        return new UserResponse(
                user.getUsername(),
                user.getFirstName(),
                user.getLastName(),
                user.getEmail(),
                user.getCreatedAt(),
                prefRes
        );
    }

    public User getUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));
    }
    public UserResponse getUserResponse(Long userId) {
        User user = getUser(userId);
        NotificationPreferences prefs = user.getNotificationPreferences();
        NotificationPreferencesResponse prefRes = new NotificationPreferencesResponse(prefs.isNotifyBlunder(),
                prefs.isNotifyBrilliant(),
                prefs.isNotifyMistake(),
                prefs.isNotifyGameStart(),
                prefs.isNotifyGameEnd(),
                prefs.getNotificationChannel()
        );

        return new UserResponse(
                user.getUsername(),
                user.getFirstName(),
                user.getLastName(),
                user.getEmail(),
                user.getCreatedAt(),
                prefRes
        );
    }

    // TODO: implement update user method


    public NotificationPreferencesResponse getNotificationPreferences(Long userId) {
        NotificationPreferences prefs = userRepository.findById(userId).orElseThrow().getNotificationPreferences();
        NotificationPreferencesResponse prefRes = new NotificationPreferencesResponse(prefs.isNotifyBlunder(),
                prefs.isNotifyBrilliant(),
                prefs.isNotifyMistake(),
                prefs.isNotifyGameStart(),
                prefs.isNotifyGameEnd(),
                prefs.getNotificationChannel()
        );
        return prefRes;
    }

    public NotificationPreferencesUpdateRes updateNotificationPreferences(
            UpdateNotifPrefReq req, Long userId) {

        User user = getUser(userId);
        NotificationPreferences prefs = user.getNotificationPreferences();
        // TODO: Add new fields in CDS also
        prefs.setNotifyBlunder(req.notifyBlunder());
        prefs.setNotifyBrilliant(req.notifyBrilliant());
        prefs.setNotifyMistake(req.notifyMistake());
        prefs.setNotifyGameStart(req.notifyGameStart());
        prefs.setNotifyGameEnd(req.notifyGameEnd());
        prefs.setNotificationChannel(req.notificationChannel());

        Set<NotificationType> notificationTypes = new HashSet<>();
        if(req.notifyBlunder()) notificationTypes.add(NotificationType.BLUNDER);
        if(req.notifyBrilliant()) notificationTypes.add(NotificationType.BRILLIANT);
        if (req.notifyBest()) notificationTypes.add(NotificationType.BEST);
        if (req.notifyMistake()) notificationTypes.add(NotificationType.MISTAKE);
        if (req.notifyGameStart()) notificationTypes.add(NotificationType.GAME_START);
        if (req.notifyGameEnd()) notificationTypes.add(NotificationType.GAME_END);
        if(req.notifyGood()) notificationTypes.add(NotificationType.GOOD);
        if(req.notifyExcellent()) notificationTypes.add(NotificationType.EXCELLENT);
        if(req.notifyInaccuracy()) notificationTypes.add(NotificationType.INACCURACY);

        UpdateNotificationPreferenceEvent event = new UpdateNotificationPreferenceEvent(
                user.getUsername(),
                notificationTypes,
                req.notificationChannel(),
                Instant.now()
        );

        try {
            String payload = objectMapper.writeValueAsString(event);
            OutboxEvent outboxEvent = new OutboxEvent();
            outboxEvent.setId(UUID.randomUUID().toString() + "-update-notif-pref");
            outboxEvent.setPayload(payload);
            outboxEvent.setEventType("NOTIFICATION_PREFERENCE_UPDATED");
            outboxEvent.setSource("CDS");
            outboxEvent.setVersion(1);
            outboxEvent.setPending(true);

            outboxEventRepository.save(outboxEvent);
        }
        catch (Exception e){
            log.warn("Cant convert payload to string: " ,e );
        }
        return new NotificationPreferencesUpdateRes(
                prefs.isNotifyBlunder(),
                prefs.isNotifyBrilliant(),
                prefs.isNotifyMistake(),
                prefs.isNotifyGameStart(),
                prefs.isNotifyGameEnd(),
                prefs.getNotificationChannel()
        );
    }
}
