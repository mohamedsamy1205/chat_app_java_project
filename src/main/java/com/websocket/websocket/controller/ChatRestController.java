package com.websocket.websocket.controller;

import com.websocket.websocket.domain.User;
import com.websocket.websocket.dto.*;
import com.websocket.websocket.exception.BadRequestException;
import com.websocket.websocket.service.ChatService;
import com.websocket.websocket.service.MessageService;
import com.websocket.websocket.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.data.domain.Page;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/chats")
@RequiredArgsConstructor
@Slf4j
public class ChatRestController {

    private final ChatService chatService;
    private final MessageService messageService;
    private final UserService userService;


    @GetMapping
    public ResponseEntity<List<ChatDto>> getChats(@AuthenticationPrincipal User currentUser) {
        return ResponseEntity.ok(chatService.getUserChats(currentUser));
    }

    @GetMapping("/{chatId}")
    public ResponseEntity<ChatDto> getChat(@PathVariable Long chatId, @AuthenticationPrincipal User currentUser) {
        return ResponseEntity.ok(chatService.getChatById(chatId, currentUser));
    }

    @PostMapping
    public ResponseEntity<ChatDto> createChat(
            @Valid @RequestBody CreateChatRequest request,
            @AuthenticationPrincipal User currentUser) {
        return ResponseEntity.ok(chatService.createChat(request, currentUser));
    }

    @PostMapping("/{chatId}/users")
    public ResponseEntity<ChatDto> addUserToGroup(
            @PathVariable Long chatId,
            @RequestBody Map<String, Long> payload,
            @AuthenticationPrincipal User currentUser) {
        Long userId = payload.get("userId");
        return ResponseEntity.ok(chatService.addUserToGroup(chatId, userId, currentUser));
    }

    @DeleteMapping("/{chatId}/users/{userId}")
    public ResponseEntity<ChatDto> removeUserFromGroup(
            @PathVariable Long chatId,
            @PathVariable Long userId,
            @AuthenticationPrincipal User currentUser) {
        return ResponseEntity.ok(chatService.removeUserFromGroup(chatId, userId, currentUser));
    }

    @GetMapping("/{chatId}/messages")
    public ResponseEntity<Page<MessageDto>> getChatMessages(
            @PathVariable Long chatId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @AuthenticationPrincipal User currentUser) {
        log.info(
                "Fetching messages for chat {} for user {} with page {} and size {} and current user {}",
                         chatId, currentUser.getUsername(), page, size, currentUser.getUsername());
        return ResponseEntity.ok(
                messageService.getChatMessages(chatId, currentUser, page, size));
    }

    @PostMapping("/messages/delivered")
    public ResponseEntity<MessageDto> markMessageAsDelivered(
            @RequestBody Map<String, Long> payload,
            @AuthenticationPrincipal User currentUser) {
        Long messageId = payload.get("messageId");
        return ResponseEntity.ok(messageService.markAsDelivered(messageId, currentUser));
    }

    @PostMapping("/messages/read")
    public ResponseEntity<MessageDto> markMessageAsRead(
            @RequestBody Map<String, Long> payload,
            @AuthenticationPrincipal User currentUser) {
        Long messageId = payload.get("messageId");
        try {
            return ResponseEntity.ok(messageService.markAsRead(messageId, currentUser));
        } catch (Exception e) {
            log.error("Error marking message as read: {}", e.getMessage());
            return ResponseEntity.status(500).body(null);
        }
    }

    @DeleteMapping("/messages/{messageId}")
    public ResponseEntity<Void> softDeleteMessage(
            @PathVariable Long messageId,
            @AuthenticationPrincipal User currentUser) {
        messageService.softDeleteMessage(messageId, currentUser);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/users")
    public ResponseEntity<List<UserDto>> getAllUsers() {
        try{
            return ResponseEntity.ok(userService.getAllUsers());
        } catch (BadRequestException e) {
            log.error("this an error: {}", e.getMessage());
            return ResponseEntity.badRequest().body(null);
        }
        
    }
}
