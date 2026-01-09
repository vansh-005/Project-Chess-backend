package com.example.cds.config;



import com.example.cds.security.AuthHandshakeInterceptor;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.web.socket.config.annotation.*;

@Configuration
@EnableWebSocketMessageBroker
@RequiredArgsConstructor
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    private final AuthHandshakeInterceptor authHandshakeInterceptor;

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        // client will connect to ws://host:port/ws
        registry.addEndpoint("/ws")
                .setAllowedOriginPatterns("*") // tighten in prod
                .addInterceptors(authHandshakeInterceptor)
                .withSockJS(); // optional, useful for browsers fallback
    }

    @Override
    public void configureMessageBroker(MessageBrokerRegistry registry) {
        // Broker to push to clients
        registry.enableSimpleBroker("/topic");
        registry.setApplicationDestinationPrefixes("/app");
    }
}

