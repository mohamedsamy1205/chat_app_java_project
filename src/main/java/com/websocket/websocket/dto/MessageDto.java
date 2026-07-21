package com.websocket.websocket.dto;

import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MessageDto {
    private Long id;
    private Long senderId;
    private String senderUsername;
    private Long chatId;
    private String content;
    private LocalDateTime timestamp;
    private String status; // SENT, DELIVERED, READ

    // Media support
    private String type; // TEXT, IMAGE, AUDIO
    private String mediaUrl;
    private Integer duration; // seconds, for audio
    private Long fileSize;

    // Ordering & Idempotency
    private Long sequenceNumber;
    private String clientMessageId;
}
