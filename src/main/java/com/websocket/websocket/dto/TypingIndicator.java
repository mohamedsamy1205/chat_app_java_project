package com.websocket.websocket.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class TypingIndicator {
    private Long chatId;
    private Long userId;
    private String username;
    private boolean typing;
}
