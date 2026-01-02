package com.example.cds.controller;

import com.example.cds.DTOs.*;
import com.example.cds.entities.NotificationPreferences;
import com.example.cds.entities.User;
import com.example.cds.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    // Working
    @PostMapping
    public UserResponse create(@RequestBody CreateUserRequest req) {
        return userService.createUser(req);
    }

    // Working
    @GetMapping("/{userId}")
    public UserResponse get(@PathVariable Long userId) {
        return userService.getUserResponse(userId);
    }



    // working
    @GetMapping("/{userId}/notification-preferences")
    public NotificationPreferencesResponse getPrefs(@PathVariable Long userId) {
        return userService.getNotificationPreferences(userId);
    }

    // working
    @PutMapping("/{userId}/notification-preferences")
    public NotificationPreferencesUpdateRes updatePrefs(
            @PathVariable Long userId,
            @RequestBody UpdateNotifPrefReq req
    ) {
        return userService.updateNotificationPreferences(req, userId);
    }
}
