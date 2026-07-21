package com.websocket.websocket.repository;

import com.websocket.websocket.domain.RefreshToken;
import com.websocket.websocket.domain.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;

import java.util.Optional;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long> {
    Optional<RefreshToken> findByToken(String token);

    @Modifying
    void deleteByUser(User user);

    RefreshToken findByUser(User user);
}
