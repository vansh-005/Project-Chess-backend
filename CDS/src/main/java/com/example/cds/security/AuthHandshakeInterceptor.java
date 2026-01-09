package com.example.cds.security;

import lombok.RequiredArgsConstructor;
import org.springframework.http.server.ServletServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;

import jakarta.servlet.http.HttpServletRequest;
import java.security.Principal;
import java.util.Map;

@Component
@RequiredArgsConstructor
public class AuthHandshakeInterceptor implements HandshakeInterceptor {

    private final JwtUtil jwtService;

    @Override
    public boolean beforeHandshake(
            org.springframework.http.server.ServerHttpRequest request,
            org.springframework.http.server.ServerHttpResponse response,
            WebSocketHandler wsHandler,
            Map<String, Object> attributes) throws Exception {

        if (!(request instanceof ServletServerHttpRequest)) {
            return true;
        }
        HttpServletRequest servletReq = ((ServletServerHttpRequest) request).getServletRequest();

        // Try Authorization header first
        String authHeader = servletReq.getHeader("Authorization");
        String token = null;
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            token = authHeader.substring(7);
        }

        // fallback: token query param (client can pass ?token=...)
        if (token == null) {
            token = servletReq.getParameter("token");
        }

        if (token == null) {
            // anonymous not allowed (return false) — or allow anonymous as your policy requires
            return false;
        }

        String username = jwtService.extractUsername(token);
        if (username == null || !jwtService.validateToken(token)) {
            return false;
        }

        // set principal to username (SimplePrincipal)
        Principal principal = () -> username;
        attributes.put("principal", principal);
        return true;
    }

    @Override
    public void afterHandshake(org.springframework.http.server.ServerHttpRequest request,
                               org.springframework.http.server.ServerHttpResponse response,
                               WebSocketHandler wsHandler, Exception exception) {
        // no-op
    }
}
