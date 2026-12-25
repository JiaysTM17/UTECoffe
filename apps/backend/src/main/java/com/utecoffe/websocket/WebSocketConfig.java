package com.utecoffe.websocket;

import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.web.socket.config.annotation.*;

@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        // SockJS fallback for browsers without native WebSocket
        registry.addEndpoint("/ws-utecoffe")
                .setAllowedOriginPatterns(
                        "https://utecoffe.io.vn",
                        "https://*.utecoffe.io.vn",
                        "http://utecoffe.io.vn",
                        "https://*.vercel.app",
                        "https://utecoffe-platform.onrender.com",
                        "http://localhost:*",
                        "http://127.0.0.1:*"
                )
                .withSockJS();

        // Native WebSocket endpoint
        registry.addEndpoint("/ws-utecoffe")
                .setAllowedOriginPatterns(
                        "https://utecoffe.io.vn",
                        "https://*.utecoffe.io.vn",
                        "http://utecoffe.io.vn",
                        "https://*.vercel.app",
                        "https://utecoffe-platform.onrender.com",
                        "http://localhost:*",
                        "http://127.0.0.1:*"
                );
    }

    @Override
    public void configureMessageBroker(MessageBrokerRegistry registry) {
        // In-memory message broker with destination prefixes
        registry.enableSimpleBroker("/topic", "/queue");
        // Prefix for messages destined for methods annotated with @MessageMapping
        registry.setApplicationDestinationPrefixes("/app");
    }
}
