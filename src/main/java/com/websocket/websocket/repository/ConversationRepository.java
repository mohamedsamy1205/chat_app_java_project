package com.websocket.websocket.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;

import com.websocket.websocket.model.Conversations;

public interface ConversationRepository extends MongoRepository<Conversations, String>{
    List<Conversations> findByParticipantsContaining(String username);
    
    @Query(value = "{ 'participants': { $all: [?0, ?1] } }", exists = true)
    Boolean existsConversationBetween(String user1, String user2);

    @Query("{ 'participants': { $all: ?0 } }")
    Optional<Conversations> findConversationByParticipants(List<String> participants);
}
