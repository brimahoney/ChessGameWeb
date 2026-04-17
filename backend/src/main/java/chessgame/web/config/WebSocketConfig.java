package chessgame.web.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer
{
    @Override
    public void configureMessageBroker(MessageBrokerRegistry config)
    {
        config.enableSimpleBroker("/topic");
        config.setApplicationDestinationPrefixes("/app");
    }

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry)
    {
        // Native WebSocket endpoint — works cleanly with Vite dev proxy
        registry.addEndpoint("/ws")
                .setAllowedOriginPatterns("*");
        // SockJS fallback (kept for reference — caused ECONNRESET with Vite proxy)
        // registry.addEndpoint("/ws")
        //         .setAllowedOriginPatterns("*")
        //         .withSockJS();
    }
}
