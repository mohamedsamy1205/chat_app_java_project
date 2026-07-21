package com.websocket.websocket.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Service
@RequiredArgsConstructor
@Slf4j
public class UserStatusService {

    private final RedisTemplate<String, Object> redisTemplate;
    
    // Fallback in-memory tracking in case Redis is down or not configured
    private final Set<String> localOnlineUsers = ConcurrentHashMap.newKeySet();
    private static final String REDIS_ONLINE_USERS_KEY = "chat:online_users";
    private boolean useRedis = true;

    public void setUserOnline(String username) {
        if (useRedis) {
            try {
                redisTemplate.opsForSet().add(REDIS_ONLINE_USERS_KEY, username);
                return;
            } catch (Exception e) {
                log.warn("Redis is not available for online status. Falling back to local memory. Error: {}", e.getMessage());
                useRedis = false;
            }
        }
        localOnlineUsers.add(username);
    }

    public void setUserOffline(String username) {
        if (useRedis) {
            try {
                redisTemplate.opsForSet().remove(REDIS_ONLINE_USERS_KEY, username);
                return;
            } catch (Exception e) {
                log.warn("Redis is not available for online status. Falling back to local memory. Error: {}", e.getMessage());
                useRedis = false;
            }
        }
        localOnlineUsers.remove(username);
    }

    public boolean isUserOnline(String username) {
        if (useRedis) {
            try {
                Boolean isMember = redisTemplate.opsForSet().isMember(REDIS_ONLINE_USERS_KEY, username);
                return isMember != null && isMember;
            } catch (Exception e) {
                log.warn("Redis is not available for online status check. Falling back to local memory. Error: {}", e.getMessage());
                useRedis = false;
            }
        }
        return localOnlineUsers.contains(username);
    }

    public Set<String> getOnlineUsers() {
        if (useRedis) {
            try {
                Set<Object> members = redisTemplate.opsForSet().members(REDIS_ONLINE_USERS_KEY);
                if (members != null) {
                    Set<String> onlineUsers = new HashSet<>();
                    for (Object member : members) {
                        onlineUsers.add(String.valueOf(member));
                    }
                    return onlineUsers;
                }
                return Collections.emptySet();
            } catch (Exception e) {
                log.warn("Redis is not available for fetching online users. Falling back to local memory. Error: {}", e.getMessage());
                useRedis = false;
            }
        }
        return new HashSet<>(localOnlineUsers);
    }
}
