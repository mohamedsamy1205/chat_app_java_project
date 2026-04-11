package com.websocket.websocket.model;

import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;

import org.springframework.data.annotation.Id;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

@Document(collection = "chat_messages")
@Getter
@Setter
@Builder
public class ChatMessage {
    @Id
    private String id;

    private String sender;
    private String content;
    private MessageStatus status;
    private String conversationId;

    private LocalDateTime timestamp;
}