package com.example.cds.controller;


import com.example.cds.DTOs.CreateUserRequest;
import com.example.cds.DTOs.LoginRequest;
import com.example.cds.DTOs.TokenResponse;
import com.example.cds.DTOs.UserResponse;
import com.example.cds.security.JwtUtil;
import com.example.cds.service.RefreshTokenService;
import com.example.cds.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RequiredArgsConstructor
@RestController
@RequestMapping("/auth")
public class AuthController {

    private final JwtUtil jwtUtil;
    private final AuthenticationManager authManager;
    private final RefreshTokenService refreshService;
    private final UserService userService;

    @PostMapping("/login")
    public TokenResponse login(@RequestBody LoginRequest req) {
        Authentication auth = authManager.authenticate(
                new UsernamePasswordAuthenticationToken(req.username(), req.password())
        );

        String role = auth.getAuthorities()
                .iterator()
                .next()
                .getAuthority();


        String access = jwtUtil.generateAccessToken(req.username(), role);
        String refresh = refreshService.create(req.username());

        return new TokenResponse(access, req.username());
    }

    @PostMapping("/register")
    public UserResponse create(@RequestBody CreateUserRequest req) {
        return userService.createUser(req);
    }

}
