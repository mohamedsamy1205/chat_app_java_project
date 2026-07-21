package com.websocket.websocket.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class SendMessageRequest {

    /** Client-generated UUID for idempotency. */
    @NotBlank(message = "clientMessageId is required for idempotency")
    private String clientMessageId;

    @NotNull(message = "Chat ID is required")
    private Long chatId;

    /** Message type: TEXT (default), IMAGE, AUDIO. */
    @NotNull(message = "Message type is required")
    private String type; // TEXT, IMAGE, AUDIO

    /** Text content. Required for TEXT messages, optional for media. */
    private String content;

    /** URL returned by /api/media/upload. Required for IMAGE/AUDIO. */
    private String mediaUrl;

    /** Duration in seconds. Required for AUDIO messages. */
    private Integer duration;

    /** File size in bytes. */
    private Long fileSize;
}
