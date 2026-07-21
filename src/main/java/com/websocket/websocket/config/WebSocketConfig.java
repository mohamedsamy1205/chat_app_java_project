package com.websocket.websocket.config;

import com.websocket.websocket.domain.Chat;
import com.websocket.websocket.domain.User;
import com.websocket.websocket.security.JwtTokenProvider;
import com.websocket.websocket.service.ChatService;
import com.websocket.websocket.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.http.server.ServletServerHttpRequest;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.util.StringUtils;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;
import org.springframework.web.socket.server.HandshakeInterceptor;

import java.security.Principal;
import java.util.Map;

@Configuration
@EnableWebSocketMessageBroker
@RequiredArgsConstructor
@Slf4j
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    private final JwtTokenProvider tokenProvider;
    private final UserDetailsService userDetailsService;
    private final UserService userService;
    private final ChatService chatService;

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        registry.addEndpoint("/chat")
                .setAllowedOriginPatterns("*")
                .addInterceptors(new HandshakeInterceptor() {
                    @Override
                    public boolean beforeHandshake(ServerHttpRequest request, ServerHttpResponse response,
                                                   WebSocketHandler wsHandler, Map<String, Object> attributes) throws Exception {
                        if (request instanceof ServletServerHttpRequest servletRequest) {
                            String token = servletRequest.getServletRequest().getParameter("token");
                            if (StringUtils.hasText(token)) {
                                attributes.put("token", token);
                            }
                        }
                        return true;
                    }

                    @Override
                    public void afterHandshake(ServerHttpRequest request, ServerHttpResponse response,
                                               WebSocketHandler wsHandler, Exception exception) {
                    }
                })
                .withSockJS();
    }

    @Override
    public void configureMessageBroker(MessageBrokerRegistry registry) {
        registry.setApplicationDestinationPrefixes("/app");
        registry.enableSimpleBroker("/topic", "/queue");
    }

    @Override
    public void configureClientInboundChannel(ChannelRegistration registration) {
        registration.interceptors(new ChannelInterceptor() {

            @Override
            public Message<?> preSend(Message<?> message, MessageChannel channel) {
                StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);

                if (accessor == null)
                    return message;

                // =========================
                // 🔐 HANDLE CONNECT (AUTH)
                // =========================
                if (StompCommand.CONNECT.equals(accessor.getCommand())) {

                    String token = accessor.getFirstNativeHeader("Authorization");

                    // حاول تجيب التوكن من الهيدر
                    if (StringUtils.hasText(token) && token.startsWith("Bearer ")) {
                        token = token.substring(7);
                    } else {
                        // fallback من handshake (SockJS)
                        Map<String, Object> sessionAttributes = accessor.getSessionAttributes();
                        if (sessionAttributes != null) {
                            token = (String) sessionAttributes.get("token");
                        }
                    }

                    // ❌ امنع الاتصال لو التوكن مش صالح
                    if (!StringUtils.hasText(token) || !tokenProvider.validateToken(token)) {
                        log.error("❌ WebSocket connection rejected: invalid or missing token");
                        throw new IllegalArgumentException("Invalid or missing token");
                    }

                    // ✅ اعمل authentication
                    String username = tokenProvider.getUsernameFromJwt(token);
                    UserDetails userDetails = userDetailsService.loadUserByUsername(username);

                    UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                            userDetails,
                            null,
                            userDetails.getAuthorities());

                    accessor.setUser(authentication);

                    log.info("✅ WebSocket connected user authenticated: {}", username);
                }

                // =========================
                // 🔒 HANDLE SUBSCRIBE SECURITY
                // =========================
                else if (StompCommand.SUBSCRIBE.equals(accessor.getCommand())) {

                    String destination = accessor.getDestination();

                    if (destination != null && destination.startsWith("/topic/chat/")) {

                        try {
                            // ✅ خد الـ chatId قبل أي / بعده
                            String chatIdStr = destination
                                    .replace("/topic/chat/", "")
                                    .split("/")[0];

                            Long chatId = Long.parseLong(chatIdStr);

                            Principal principal = accessor.getUser();
                            if (principal == null) {
                                throw new IllegalArgumentException("Access Denied: Unauthenticated user");
                            }

                            String username = principal.getName();
                            User user = userService.findByUsername(username);
                            Chat chat = chatService.getChatEntity(chatId);

                            if (! chat.getParticipants().stream()
                                    .anyMatch(u -> u.getId().equals(user.getId()))) {
                                log.warn("❌ Unauthorized subscription: user {} → chat {}", username, chatId);
                                throw new IllegalArgumentException("Access Denied: Not a participant");
                            }

                            log.info("✅ User {} subscribed to chat {}", username, chatId);

                        } catch (Exception e) {
                            log.error("❌ Subscription error for destination: {}", destination, e);
                            throw new IllegalArgumentException("Invalid subscription");
                        }
                    }
                }

                return message;
            }
        });
    }
}
