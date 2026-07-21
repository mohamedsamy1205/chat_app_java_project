package com.websocket.websocket.service;

import com.websocket.websocket.domain.Chat;
import com.websocket.websocket.domain.Message;
import com.websocket.websocket.domain.MessageStatus;
import com.websocket.websocket.domain.User;
import com.websocket.websocket.dto.ChatDto;
import com.websocket.websocket.dto.CreateChatRequest;
import com.websocket.websocket.dto.MessageDto;
import com.websocket.websocket.dto.UserDto;
import com.websocket.websocket.exception.BadRequestException;
import com.websocket.websocket.exception.ResourceNotFoundException;
import com.websocket.websocket.exception.UnauthorizedException;
import com.websocket.websocket.repository.ChatRepository;
import com.websocket.websocket.repository.MessageRepository;
import com.websocket.websocket.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class ChatService {

    private final ChatRepository chatRepository;
    private final UserRepository userRepository;
    private final MessageRepository messageRepository;
    private final UserService userService;

    @Transactional(readOnly = true)
    public List<ChatDto> getUserChats(User user) {
        List<Chat> chats = chatRepository.findChatsByParticipant(user);
        return chats.stream()
                .map(chat -> convertToDto(chat, user))
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public ChatDto getChatById(Long chatId, User user) {
        Chat chat = chatRepository.findById(chatId)
                .orElseThrow(() -> new ResourceNotFoundException("Chat not found with ID: " + chatId));

        if (!chat.getParticipants().contains(user)) {
            throw new UnauthorizedException("You are not a participant of this chat");
        }

        return convertToDto(chat, user);
    }

    @Transactional
    public ChatDto createChat(CreateChatRequest request, User currentUser) {
        Set<Long> participantIds = new HashSet<>(request.getParticipantIds());
        // Ensure current user is in the participants list
        participantIds.add(currentUser.getId());
        log.info("current user id {}", currentUser.getId());
        log.info("request user id {}", request.getParticipantIds().iterator().next());
        Set<User> participants = participantIds.stream()
                .map(id -> userRepository.findById(id)
                        .orElseThrow(() -> new ResourceNotFoundException("User not found with ID: " + id)))
                .collect(Collectors.toSet());

        // 1-1 Chat duplication check
        if (!request.isGroup()) {
            if (participants.size() != 2) {
                throw new BadRequestException("Private chat must have exactly 2 participants");
            }
            List<User> userList = participants.stream().toList();
            User user1 = userList.get(0);
            User user2 = userList.get(1);

            Optional<Chat> existingChat = chatRepository.findPrivateChatBetweenUsers(user1, user2);
            if (existingChat.isPresent()) {
                return convertToDto(existingChat.get(), currentUser);
            }
        } else {
            if (request.getName() == null || request.getName().trim().isEmpty()) {
                throw new BadRequestException("Group name is required for group chats");
            }
        }

        Chat chat = Chat.builder()
                .name(request.isGroup() ? request.getName() : null)
                .isGroup(request.isGroup())
                .participants(participants)
                .createdAt(LocalDateTime.now())
                .build();

        Chat savedChat = chatRepository.save(chat);
        return convertToDto(savedChat, currentUser);
    }

    @Transactional
    public ChatDto addUserToGroup(Long chatId, Long userId, User currentUser) {
        Chat chat = getChatEntity(chatId);
        validateGroupAdmin(chat, currentUser);

        User userToAdd = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with ID: " + userId));

        chat.getParticipants().add(userToAdd);
        Chat updatedChat = chatRepository.save(chat);
        return convertToDto(updatedChat, currentUser);
    }

    @Transactional
    public ChatDto removeUserFromGroup(Long chatId, Long userId, User currentUser) {
        Chat chat = getChatEntity(chatId);
        validateGroupAdmin(chat, currentUser);

        User userToRemove = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with ID: " + userId));

        chat.getParticipants().remove(userToRemove);
        Chat updatedChat = chatRepository.save(chat);
        return convertToDto(updatedChat, currentUser);
    }

    public Chat getChatEntity(Long chatId) {
        return chatRepository.findByIdWithParticipants(chatId)
                .orElseThrow(() -> new ResourceNotFoundException("Chat not found with ID: " + chatId));
    }

    private void validateGroupAdmin(Chat chat, User user) {
        if (!chat.isGroup()) {
            throw new BadRequestException("This operation is only allowed for group chats");
        }
        if (!chat.getParticipants().contains(user)) {
            throw new UnauthorizedException("You must be a participant of the group to manage members");
        }
        // In a real system, you might check for group creator or admin role. Here we simplify.
    }

    public ChatDto convertToDto(Chat chat, User currentUser) {
        Set<UserDto> participantDtos = chat.getParticipants().stream()
                .map(userService::convertToDto)
                .collect(Collectors.toSet());

        Optional<Message> lastMessageOpt = messageRepository.findFirstByChatIdOrderByTimestampDescIdDesc(chat.getId());

        MessageDto lastMessageDto = lastMessageOpt.map(this::convertToMessageDto).orElse(null);

        int unreadCount = messageRepository.countUnreadMessages(
                chat.getId(),
                currentUser.getId(),
                MessageStatus.READ.name()); 
        return ChatDto.builder()
                .id(chat.getId())
                .name(chat.isGroup() ? chat.getName() : getPrivateChatPartnerName(chat, currentUser))
                .isGroup(chat.isGroup())
                .participants(participantDtos)
                .createdAt(chat.getCreatedAt())
                .lastMessage(lastMessageDto)
            .unreadMessageCount(unreadCount)
        .build();
    }

    private String getPrivateChatPartnerName(Chat chat, User currentUser) {
        if (chat.isGroup()) return chat.getName();
        return chat.getParticipants().stream()
                .filter(u -> !u.getUsername().equals(currentUser.getUsername()))
                .findFirst()
                .map(User::getUsername)
                .orElse("Unknown Partner");
    }

    private MessageDto convertToMessageDto(Message message) {
        return MessageDto.builder()
                .id(message.getId())
                .senderId(message.getSender().getId())
                .senderUsername(message.getSender().getUsername())
                .chatId(message.getChat().getId())
                .content(message.isDeleted() ? "This message was deleted" : message.getContent())
                .timestamp(message.getTimestamp())
                .status(message.getStatus().name())
                .build();
    }
}
