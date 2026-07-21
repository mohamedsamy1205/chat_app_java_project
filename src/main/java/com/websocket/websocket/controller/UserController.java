package com.websocket.websocket.controller;

import java.time.LocalDateTime;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.websocket.websocket.domain.User;
import com.websocket.websocket.dto.UserStatusResponse;
import com.websocket.websocket.repository.UserRepository;
import com.websocket.websocket.service.PresenceService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final PresenceService presenceService;
    private final UserRepository userRepository;

    @GetMapping("/{username}/status")
    public ResponseEntity<UserStatusResponse> getUserStatus(
            @PathVariable String username) {

        boolean online = presenceService.isOnline(username);

        LocalDateTime lastSeen = userRepository
                .findByUsername(username)
                .map(User::getLastSeen)
                .orElse(null);

        return ResponseEntity.ok(
                new UserStatusResponse(online, lastSeen));
    }
}
