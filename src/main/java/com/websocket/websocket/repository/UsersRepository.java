package com.websocket.websocket.repository;

import org.springframework.data.mongodb.repository.MongoRepository;

import com.websocket.websocket.model.Users;




public interface UsersRepository extends MongoRepository<Users, String> {
    boolean existsByUsername(String username);
    Users findByUsername(String username);
}
