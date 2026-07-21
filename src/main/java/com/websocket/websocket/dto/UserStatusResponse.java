package com.websocket.websocket.dto;

import java.time.LocalDateTime;

public class UserStatusResponse {
    private boolean online;
    private LocalDateTime lastSeen;

    public UserStatusResponse(boolean online, LocalDateTime lastSeen) {
        this.online = online;
        this.lastSeen = lastSeen;
    }

    public boolean isOnline() { return online; }
    public LocalDateTime getLastSeen() { return lastSeen; }
}
