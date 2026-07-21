package com.websocket.websocket.service;

import com.websocket.websocket.domain.Chat;
import com.websocket.websocket.domain.Message;
import com.websocket.websocket.domain.MessageStatus;
import com.websocket.websocket.domain.User;
import com.websocket.websocket.dto.MessageDto;
import com.websocket.websocket.dto.SendMessageRequest;
import com.websocket.websocket.exception.ResourceNotFoundException;
import com.websocket.websocket.exception.UnauthorizedException;
import com.websocket.websocket.repository.ChatRepository;
import com.websocket.websocket.repository.MessageRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;


@Service
@RequiredArgsConstructor
@Slf4j
public class MessageService {

    private final MessageRepository messageRepository;
    private final ChatRepository chatRepository;
    private final SimpMessagingTemplate messagingTemplate;

    @Transactional
    public MessageDto sendMessage(SendMessageRequest request, User sender) {
        Chat chat = chatRepository.findByIdWithParticipants(request.getChatId())
                .orElseThrow(() -> new ResourceNotFoundException("Chat not found with ID: " + request.getChatId()));

        if (chatRepository.isUserInChat(chat.getId(), sender.getId()) == false) {
            throw new UnauthorizedException("You are not a participant in this chat");
        }
        if (request.getClientMessageId() == null) {
            throw new IllegalArgumentException("clientMessageId is required");
        }
        Long sequence = messageRepository.getNextSequenceForChat(chat.getId());

        Message message = Message.builder()
                .chat(chat)
                .sender(sender)
                .content(request.getContent())
                .timestamp(LocalDateTime.now())
                .status(MessageStatus.SENT)
                .isDeleted(false)
                .sequenceNumber(sequence) // 👈 دي اللي كانت ناقصة
                .clientMessageId(request.getClientMessageId()) // 👈 دي اللي كانت ناقصة
                .build();

        Message savedMessage = messageRepository.save(message);
        MessageDto messageDto = convertToDto(savedMessage);

        // Broadcast to WebSocket subscribers of the chat channel
        messagingTemplate.convertAndSend("/topic/chat/" + chat.getId(), messageDto);
        return messageDto;
    }

    @Transactional(readOnly = true)
    public Page<MessageDto> getChatMessages(Long chatId, User user, int page, int size) {

        Chat chat = chatRepository.findByIdWithParticipants(chatId)
                .orElseThrow(() -> new ResourceNotFoundException("Chat not found with ID: " + chatId));
        boolean isParticipant = chat.getParticipants()
                .stream()
                .anyMatch(u -> u.getId().equals(user.getId()));

        if (!isParticipant) {
            throw new UnauthorizedException("You are not a participant in this chat");
        }

        Pageable pageable = PageRequest.of(page, size);

        Page<Message> messagesPage = messageRepository.findByChatIdOrderByTimestampDesc(chatId, pageable);

        return messagesPage.map(this::convertToDto);
    }

    @Transactional
    public MessageDto markAsDelivered(Long messageId, User user) {
        Message message = messageRepository.findById(messageId)
                .orElseThrow(() -> new ResourceNotFoundException("Message not found with ID: " + messageId));

        if (!message.getChat().getParticipants().contains(user)) {
            throw new UnauthorizedException("You are not authorized to access this message");
        }

        if (message.getStatus() == MessageStatus.SENT) {
            message.setStatus(MessageStatus.DELIVERED);
            message = messageRepository.save(message);
            MessageDto dto = convertToDto(message);
            // Notify participants of status change
            messagingTemplate.convertAndSend("/topic/chat/" + message.getChat().getId(), dto);
            return dto;
        }

        return convertToDto(message);
    }

    @Transactional
    public MessageDto markAsRead(Long messageId, User user) {
        Message message = messageRepository.findById(messageId)
                .orElseThrow(() -> new ResourceNotFoundException("Message not found with ID: " + messageId));
        log.info("Marking message {} as read for user {}", messageId, user.getUsername());
        if (message.getChat().getParticipants().stream()
                .noneMatch(u -> u.getId().equals(user.getId()))) {
            throw new UnauthorizedException("You are not authorized to access this message");
        }

        // Only the receiver can mark a message as read (sender cannot read their own message)
        if (message.getSender().getId().equals(user.getId())) {
            return convertToDto(message); // Silent return
        }

        if (message.getStatus() != MessageStatus.READ) {
            message.setStatus(MessageStatus.READ);
            message = messageRepository.save(message);
            MessageDto dto = convertToDto(message);
            // Notify participants of status change
            messagingTemplate.convertAndSend("/topic/chat/" + message.getChat().getId(), dto);
            return dto;
        }

        return convertToDto(message);
    }

    @Transactional
    public void softDeleteMessage(Long messageId, User user) {
        Message message = messageRepository.findById(messageId)
                .orElseThrow(() -> new ResourceNotFoundException("Message not found with ID: " + messageId));

        if (!message.getSender().getId().equals(user.getId())) {
            throw new UnauthorizedException("You can only delete your own messages");
        }

        message.setDeleted(true);
        messageRepository.save(message);

        MessageDto dto = convertToDto(message);
        // Broadcast the update
        messagingTemplate.convertAndSend("/topic/chat/" + message.getChat().getId(), dto);
    }

    @Transactional
    public void autoDeliverPendingMessages(User user) {
        // Find all messages sent to chats containing this user, where status is SENT and sender is not this user
        List<Message> pendingMessages = messageRepository.findMessagesForUserWithStatus(user, MessageStatus.SENT);
        
        if (!pendingMessages.isEmpty()) {
            log.info("Auto-delivering {} pending messages for user {}", pendingMessages.size(), user.getUsername());
            for (Message message : pendingMessages) {
                message.setStatus(MessageStatus.DELIVERED);
                messageRepository.save(message);
                
                MessageDto dto = convertToDto(message);
                // Broadcast update to the chat topic
                messagingTemplate.convertAndSend("/topic/chat/" + message.getChat().getId(), dto);
            }
        }
    }

    public MessageDto convertToDto(Message message) {
        return MessageDto.builder()
                .id(message.getId())
                .senderId(message.getSender().getId())
                .senderUsername(message.getSender().getUsername())
                .chatId(message.getChat().getId())
                .content(message.isDeleted() ? "This message was deleted" : message.getContent())
                .timestamp(message.getTimestamp())
                .status(message.getStatus().name())
                .clientMessageId(message.getClientMessageId())
                .build();
    }
}
