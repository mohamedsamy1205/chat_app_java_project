package com.websocket.websocket.repository;

import com.websocket.websocket.domain.Message;
import com.websocket.websocket.domain.MessageStatus;
import com.websocket.websocket.domain.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface MessageRepository extends JpaRepository<Message, Long> {

    Page<Message> findByChatIdOrderByTimestampDesc(Long chatId, Pageable pageable);

    Optional<Message> findFirstByChatIdOrderByTimestampDescIdDesc(Long chatId);

    @Query("SELECT COALESCE(MAX(m.sequenceNumber), 0) + 1 FROM Message m WHERE m.chat.id = :chatId")
    Long getNextSequenceForChat(@Param("chatId") Long chatId);

    @Query("SELECT m FROM Message m JOIN m.chat c JOIN c.participants p " +
           "WHERE p = :user AND m.status = :status AND m.sender <> :user")
    List<Message> findMessagesForUserWithStatus(@Param("user") User user, @Param("status") MessageStatus status);

@Query(value = """
    SELECT COUNT(*)
    FROM messages
    WHERE chat_id = :chatId
    AND sender_id <> :userId
    AND status <> :readStatus
    """, nativeQuery = true)
int countUnreadMessages(
        @Param("chatId") Long chatId,
        @Param("userId") Long userId,
        @Param("readStatus") String readStatus
);
}
