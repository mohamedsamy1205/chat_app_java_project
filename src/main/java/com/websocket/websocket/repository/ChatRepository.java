package com.websocket.websocket.repository;

import com.websocket.websocket.domain.Chat;
import com.websocket.websocket.domain.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ChatRepository extends JpaRepository<Chat, Long> {

    @Query("SELECT DISTINCT c FROM Chat c LEFT JOIN FETCH c.participants p WHERE :user MEMBER OF c.participants ORDER BY c.createdAt DESC")
    List<Chat> findChatsByParticipant(@Param("user") User user);

    @Query("SELECT c FROM Chat c JOIN FETCH c.participants WHERE c.id = :id")
    Optional<Chat> findByIdWithParticipants(@Param("id") Long id);

    @Query("SELECT COUNT(c) > 0 FROM Chat c JOIN c.participants p WHERE c.id = :chatId AND p.id = :userId")
    boolean isUserInChat(Long chatId, Long userId);

    @Query("SELECT c FROM Chat c JOIN c.participants p1 JOIN c.participants p2 " +
           "WHERE c.isGroup = false AND p1 = :user1 AND p2 = :user2")
    Optional<Chat> findPrivateChatBetweenUsers(@Param("user1") User user1, @Param("user2") User user2);
}
