package com.websocket.websocket.repository;

import java.util.List;

import org.springframework.data.mongodb.repository.MongoRepository;

import com.websocket.websocket.model.ChatMessage;

public interface ChatMessageRepository extends MongoRepository<ChatMessage, String> {
    List<ChatMessage> findByConversationId(String conversationId);
    ChatMessage findTopByConversationIdOrderByTimestampDesc(String conversationId);
}
