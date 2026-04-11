package com.websocket.websocket.controller;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.websocket.websocket.model.Conversations;
import com.websocket.websocket.model.MessageStatus;
import com.websocket.websocket.model.Users;
import com.websocket.websocket.model.ChatMessage;
import com.websocket.websocket.model.ConversationReference;
import com.websocket.websocket.repository.ChatMessageRepository;
import com.websocket.websocket.repository.ConversationRepository;
import com.websocket.websocket.repository.UsersRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;





@RestController
@RequestMapping("/chat")
@RequiredArgsConstructor
@CrossOrigin(origins = "http://localhost:3000")
public class RestChatController {
    private final ConversationRepository conversationRepository;
    @Autowired
    private ChatMessageRepository chatRepository;

    private final SimpMessagingTemplate messagingTemplate;

    @Autowired
    UsersRepository usersRepository;

    @PostMapping("/create-conversation")
    public ResponseEntity<?> createConversation(@RequestBody Map<String, Object> payload) {

        String user1 = (String) payload.get("user1");
        String user2 = (String) payload.get("user2");

        List<String> participants = Stream.of(user1, user2)
                .sorted()
                .toList();

        Optional<Conversations> existing = conversationRepository.findConversationByParticipants(participants);

        if (existing.isPresent()) {
            return ResponseEntity.ok(existing.get().getId());
        }

        Conversations conversation = conversationRepository.save(
                Conversations.builder()
                        .participants(participants)
                        .build());

        return ResponseEntity.ok(conversation.getId());
    }

    @GetMapping("/conversations/{username}")
    public ResponseEntity<List<ConversationReference>> getUserConversations(@PathVariable String username) {

        try {
            List<Conversations> conversations = conversationRepository.findByParticipantsContaining(username);
            List<ConversationReference> conversationReferences = new ArrayList<>();
            for (Conversations conv : conversations) {
                Users otherUser = usersRepository.findByUsername(
                        conv.getParticipants().stream().filter(p -> !p.equals(username)).findFirst().orElse(null));
                // Fetch the last message for this conversation
                ChatMessage lastMessage = chatRepository.findTopByConversationIdOrderByTimestampDesc(conv.getId());
                conversationReferences.add(ConversationReference.builder()
                        .conversationId(conv.getId())
                        .participant(otherUser != null ? otherUser.getUsername() : "Unknown")
                        .profile(otherUser != null ? otherUser.getProfile() : "Unknown")
                        .lastMessage(lastMessage != null ? lastMessage.getContent() : "No messages")
                        .lastMessageTimestamp(lastMessage != null ? lastMessage.getTimestamp().toString() : null)
                        .build());
            }
            return ResponseEntity.ok(conversationReferences);
        } catch (Exception e) {
            throw new RuntimeException("Error fetching conversations: " + e.getMessage());
        }

    }

    @GetMapping("/allUsers")
    public ResponseEntity<List<Users>> allUsers() {
        return ResponseEntity.ok(usersRepository.findAll());
    }

    // @GetMapping("/chatPage/{conversationId}")
    // public ResponseEntity<String> getMethodName(@PathVariable String conversationId) {

    //     Conversations conversation = conversationRepository.findById(conversationId)
    //             .orElseThrow(() -> new RuntimeException("Conversation not found"));

    //     return ResponseEntity.ok(new String());
    // }

    @GetMapping("/messages/{conversationId}/{username}")
    public ResponseEntity<?> getMessages(@PathVariable String conversationId, @PathVariable String username) {

        List<ChatMessage> messages = chatRepository.findByConversationId(conversationId);
        Users otherUser = usersRepository.findByUsername(
                conversationRepository.findById(conversationId)
                        .orElseThrow(() -> new RuntimeException("Conversation not found"))
                        .getParticipants()
                        .stream()
                        .filter(p -> !p.equals(username))
                        .findFirst()
                        .orElse(null));

        return ResponseEntity
                .ok(Map.of("messages", messages, "otherUserProfile", otherUser != null ? otherUser : "Unknown"));
    }

    @PostMapping("/send")
    public ResponseEntity<?> sendMessage(@RequestBody Map<String, Object> payload) {
        String sender = (String) payload.get("sender");
        String content = (String) payload.get("content");
        String conversationId = (String) payload.get("conversationId");
        System.out.println(
                "Received message: " + content + " from sender: " + sender + " in conversation: " + conversationId);
        ChatMessage message = chatRepository.save(ChatMessage.builder()
                .sender(sender)
                .content(content)
                .conversationId(conversationId)
                .timestamp(LocalDateTime.now())
                .build());

        return ResponseEntity.ok(message);
    }

    @PostMapping("/delivered")
    public ResponseEntity<?> markAsDelivered(@RequestBody Map<String, Object> payload) {
        String messageId = (String) payload.get("messageId");
        ChatMessage message = chatRepository.findById(messageId)
                .orElseThrow(() -> new RuntimeException("Message not found"));
        message.setStatus(MessageStatus.DELIVERED);
        chatRepository.save(message);
        messagingTemplate.convertAndSend(
                "/topic/conversation/" + message.getConversationId(),
                message);
        return ResponseEntity.ok().build();
    }
    
    @PostMapping("/seen")
    public ResponseEntity<?> markAsSeen(@RequestBody Map<String, Object> payload) {
        String messageId = (String) payload.get("messageId");
        ChatMessage message = chatRepository.findById(messageId)
                .orElseThrow(() -> new RuntimeException("Message not found"));
        message.setStatus(MessageStatus.SEEN);
        chatRepository.save(message);
        messagingTemplate.convertAndSend(
                "/topic/messages/" + message.getConversationId(),
                message);
        return ResponseEntity.ok().build();
    }

}
