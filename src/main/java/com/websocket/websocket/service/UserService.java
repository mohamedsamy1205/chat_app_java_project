package com.websocket.websocket.service;

import com.websocket.websocket.domain.User;
import com.websocket.websocket.dto.UserDto;
import com.websocket.websocket.exception.ResourceNotFoundException;
import com.websocket.websocket.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final UserStatusService userStatusService;

    @Transactional(readOnly = true)
    public User findByUsername(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with username: " + username));
    }

    @Transactional(readOnly = true)
    public User findById(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with ID: " + id));
    }

    @Transactional(readOnly = true)
    public List<UserDto> getAllUsers() {
        return userRepository.findAll().stream()
                .map(this::convertToDto)
                .collect(Collectors.toList());
    }

    @Transactional
    public void updateUserStatus(User user, boolean online) {
        user.setOnline(online);
        user.setLastSeen(LocalDateTime.now());
        userRepository.save(user);

        if (online) {
            userStatusService.setUserOnline(user.getUsername());
        } else {
            userStatusService.setUserOffline(user.getUsername());
        }
    }

    public UserDto convertToDto(User user) {
        if (user == null) return null;
        return UserDto.builder()
                .id(user.getId())
                .username(user.getUsername())
                .profile(user.getProfile())
                .role(user.getRole().name())
                .lastSeen(user.getLastSeen())
                .online(userStatusService.isUserOnline(user.getUsername()))
                .build();
    }
}
