package com.websocket.websocket.config;

import com.websocket.websocket.domain.User;
import com.websocket.websocket.service.MessageService;
import com.websocket.websocket.service.PresenceService;
import com.websocket.websocket.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.messaging.SessionConnectedEvent;
import org.springframework.web.socket.messaging.SessionDisconnectEvent;

import java.security.Principal;
import java.time.LocalDateTime;
import java.util.Map;

@Component
@RequiredArgsConstructor
@Slf4j
public class WebSocketEventListener {

    private final UserService userService;
    private final MessageService messageService;
    private final SimpMessagingTemplate messagingTemplate;
    private final PresenceService presenceService;

    @EventListener
    public void handleWebSocketConnectListener(SessionConnectedEvent event) {
        StompHeaderAccessor headerAccessor = StompHeaderAccessor.wrap(event.getMessage());
        Principal principal = headerAccessor.getUser();

        if (principal != null) {
            String username = principal.getName();
            log.info("User connected: {}", username);

            try {
                User user = userService.findByUsername(username);
                userService.updateUserStatus(user, true);
                presenceService.setOnline(username);
                // Auto-deliver any pending messages sent to this user
                messageService.autoDeliverPendingMessages(user);

                // Broadcast online status to all users
                messagingTemplate.convertAndSend("/topic/user.status", (Object) Map.of(
                        "username", username,
                        "online", true,
                        "lastSeen", LocalDateTime.now().toString()
                ));
            } catch (Exception e) {
                log.error("Error updating status for connected user: {}", username, e);
            }
        }
    }

    @EventListener
    public void handleWebSocketDisconnectListener(SessionDisconnectEvent event) {
        Principal principal = event.getUser();

        if (principal != null) {
            String username = principal.getName();
            log.info("User disconnected: {}", username);

            try {
                User user = userService.findByUsername(username);
                userService.updateUserStatus(user, false);
                presenceService.setOffline(username);
                // Broadcast offline status to all users
                messagingTemplate.convertAndSend("/topic/user.status", (Object) Map.of(
                        "username", username,
                        "online", false,
                        "lastSeen", LocalDateTime.now().toString()
                ));
            } catch (Exception e) {
                log.error("Error updating status for disconnected user: {}", username, e);
            }
        }
    }
}
