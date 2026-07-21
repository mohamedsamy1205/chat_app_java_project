package com.websocket.websocket.dto;

import jakarta.validation.constraints.NotEmpty;
import lombok.Getter;
import lombok.Setter;

import java.util.Set;

@Getter
@Setter
public class CreateChatRequest {
    @NotEmpty(message = "Participants list cannot be empty")
    private Set<Long> participantIds;

    private String name; // Nullable for 1-1, required or optional for group chat

    private boolean isGroup;
}
