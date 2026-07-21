package com.websocket.websocket.dto;

import lombok.*;

import java.time.LocalDateTime;
import java.util.Set;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ChatDto {
    private Long id;
    private String name;
    private boolean isGroup;
    private Set<UserDto> participants;
    private LocalDateTime createdAt;
    private MessageDto lastMessage;
    private int unreadMessageCount;
}
