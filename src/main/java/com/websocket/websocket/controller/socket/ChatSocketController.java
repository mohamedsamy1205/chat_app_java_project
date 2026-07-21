package com.websocket.websocket.controller.socket;

import com.websocket.websocket.domain.Chat;
import com.websocket.websocket.domain.User;
import com.websocket.websocket.dto.SendMessageRequest;
import com.websocket.websocket.dto.TypingIndicator;
import com.websocket.websocket.exception.UnauthorizedException;
import com.websocket.websocket.service.ChatService;
import com.websocket.websocket.service.MessageService;
import com.websocket.websocket.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;

import java.security.Principal;

@Controller
@RequiredArgsConstructor
@Slf4j
public class ChatSocketController {

    private final MessageService messageService;
    private final UserService userService;
    private final ChatService chatService;
    private final SimpMessagingTemplate messagingTemplate;

    @MessageMapping("/chat.sendMessage")
    public void sendMessage(@Payload SendMessageRequest request, Principal principal) {
        if (principal == null) {
            log.warn("Unauthenticated attempt to send a message via WebSocket");
            return;
        }
        log.info("Received WebSocket message from {}: {}", principal.getName(), request);
        try {
            User sender = userService.findByUsername(principal.getName());
            messageService.sendMessage(request, sender);
        } catch (Exception e) {
            log.error("Failed to process WebSocket message from {}", principal.getName(), e);
        }
    }

    @MessageMapping("/chat.typing")
    public void handleTypingIndicator(@Payload TypingIndicator indicator, Principal principal) {
        if (principal == null) {
            log.warn("Typing indicator rejected: no principal");
            return;
        }

        try {
            String username = principal.getName();
            User user = userService.findByUsername(username);
            Chat chat = chatService.getChatEntity(indicator.getChatId());

            boolean isParticipant = chat.getParticipants().stream()
                    .anyMatch(u -> u.getId().equals(user.getId()));

            if (!isParticipant) {
                throw new UnauthorizedException("Not authorized for this chat");
            }

            indicator.setUsername(username);

            messagingTemplate.convertAndSend(
                    "/topic/chat/" + indicator.getChatId() + "/typing",
                    indicator);

        } catch (Exception e) {
            log.error("Typing indicator failed", e);
        }
    }
}
