package com.websocket.websocket.controller;

import java.time.LocalDateTime;
import java.util.Map;

import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;

import com.websocket.websocket.model.ChatMessage;
import com.websocket.websocket.model.MessageStatus;
import com.websocket.websocket.repository.ChatMessageRepository;

import lombok.RequiredArgsConstructor;

@Controller
@RequiredArgsConstructor
public class ChatController {
    private final ChatMessageRepository chatRepository;
    private final SimpMessagingTemplate messagingTemplate;

    @MessageMapping("/chat")
    public void sendMessage(Map<String, Object> payload) {

        String sender = (String) payload.get("sender");
        String content = (String) payload.get("content");
        String conversationId = (String) payload.get("conversationId");
        System.out.println(
                "Received message: " + content + " from sender: " + sender + " in conversation: " + conversationId);

        ChatMessage savedMessage = chatRepository.save(ChatMessage.builder()
                .sender(sender)
                .content(content)
                .status(MessageStatus.SENT)
                .conversationId(conversationId)
                .timestamp(LocalDateTime.now())
                .build());

        messagingTemplate.convertAndSend(
                "/topic/conversation/" + savedMessage.getConversationId(),
                savedMessage
        );
    }
}
