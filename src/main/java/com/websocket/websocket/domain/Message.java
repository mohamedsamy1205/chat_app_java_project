package com.websocket.websocket.domain;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "messages", indexes = {
    @Index(name = "idx_chat_id", columnList = "chat_id"),
    @Index(name = "idx_sender_id", columnList = "sender_id"),
    @Index(name = "idx_timestamp", columnList = "timestamp"),
    @Index(name = "idx_chat_sequence", columnList = "chat_id, sequence_number"),
    @Index(name = "idx_client_message_id", columnList = "client_message_id", unique = true)
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Message {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "chat_id", nullable = false)
    private Chat chat;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "sender_id", nullable = false)
    private User sender;

    @Column(length = 1000)
    private String content;

    @Column(nullable = false)
    private LocalDateTime timestamp;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private MessageStatus status;

    @Column(name = "is_deleted", nullable = false)
    private boolean isDeleted;

    // --- Media support ---

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private MessageType type = MessageType.TEXT;

    @Column(name = "media_url", length = 1000)
    private String mediaUrl;

    /** Duration in seconds (for audio messages). */
    @Column
    private Integer duration;

    /** File size in bytes. */
    @Column(name = "file_size")
    private Long fileSize;

    // --- Ordering & Idempotency ---

    /** Auto-incrementing sequence per chat for guaranteed ordering. */
    @Column(name = "sequence_number", nullable = false)
    private Long sequenceNumber;

    /** Client-generated UUID to prevent duplicate messages. */
    @Column(name = "client_message_id", nullable = false, unique = true)
    private String clientMessageId;
}
