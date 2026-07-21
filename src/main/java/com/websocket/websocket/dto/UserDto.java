package com.websocket.websocket.dto;

import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserDto {
    private Long id;
    private String username;
    private String profile;
    private String role;
    private LocalDateTime lastSeen;
    private boolean online;
}
