package com.websocket.websocket.service;

import com.websocket.websocket.domain.RefreshToken;
import com.websocket.websocket.domain.Role;
import com.websocket.websocket.domain.User;
import com.websocket.websocket.dto.*;
import com.websocket.websocket.exception.BadRequestException;
import com.websocket.websocket.exception.UnauthorizedException;
import com.websocket.websocket.repository.UserRepository;

import lombok.RequiredArgsConstructor;

import java.io.IOException;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokenService;
    private final AuthenticationManager authenticationManager;
    private final UserService userService;
    private final ImageService imageService;

    @Transactional
    public AuthResponse register(RegisterRequest request , MultipartFile profileImage) throws IOException {
        if (userRepository.existsByUsername(request.getUsername())) {
            throw new BadRequestException("Username is already taken");
        }

        User user = User.builder()
                .username(request.getUsername())
                .password(passwordEncoder.encode(request.getPassword()))
                .profile(imageService.uploadImage(profileImage , "USER" , request.getUsername()))
                .role(Role.ROLE_USER)
                .online(false)
                .build();

        user = userRepository.save(user);

        String accessToken = tokenService.generateAccessToken(user.getUsername());
        RefreshToken refreshToken = tokenService.createRefreshToken(user);

        return AuthResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken.getToken())
                .tokenType("Bearer")
                .expiresIn(tokenService.verifyExpiration(refreshToken).getExpiryDate().toEpochMilli())
                .user(userService.convertToDto(user))
                .build();
    }

    @Transactional
    public AuthResponse login(AuthRequest request) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getUsername(), request.getPassword())
        );

        SecurityContextHolder.getContext().setAuthentication(authentication);
        User user = (User) authentication.getPrincipal();

        // Update online status when logging in
        userService.updateUserStatus(user, true);

        String accessToken = tokenService.generateAccessToken(user.getUsername());
        RefreshToken refreshToken = tokenService.createRefreshToken(user);

        return AuthResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken.getToken())
                .tokenType("Bearer")
                .expiresIn(refreshToken.getExpiryDate().toEpochMilli())
                .user(userService.convertToDto(user))
                .build();
    }

    @Transactional
    public TokenRefreshResponse refresh(String requestRefreshToken) {

        return tokenService.findByToken(requestRefreshToken)
                .map(tokenService::verifyExpiration)
                .map(RefreshToken::getUser)
                .map(user -> {
                    String accessToken = tokenService.generateAccessToken(user.getUsername());
                    // Rotate refresh token
                    RefreshToken newRefreshToken = tokenService.createRefreshToken(user);
                    return new TokenRefreshResponse(accessToken, newRefreshToken.getToken(), "Bearer");
                })
                .orElseThrow(() -> new UnauthorizedException("Refresh token is not in database!"));
    }
}
