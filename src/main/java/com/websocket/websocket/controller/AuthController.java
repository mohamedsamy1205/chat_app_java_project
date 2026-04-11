package com.websocket.websocket.controller;

import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.websocket.websocket.model.Users;
import com.websocket.websocket.repository.UsersRepository;

import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;


@RestController
@RequestMapping("/auth")
@CrossOrigin(origins = "http://localhost:3000")
public class AuthController {
    @Autowired
    private UsersRepository usersRepository;

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody Map<String, String> payload) {
        String username = payload.get("username");
        String password = payload.get("password");
        if (username == null || username.isEmpty()) {
            return ResponseEntity.status(400).body("Username is required");
        }
        Users user = usersRepository.findByUsername(username);
        if (user == null || !user.getPassword().equals(password)) {
            return ResponseEntity.status(401).body("Invalid username or password");
        }
        return ResponseEntity.ok(user);
    }
    
    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody Map<String, String> payload) {
        String username = payload.get("username");
        String password = payload.get("password");
        String profile = payload.get("profile");
        if (username == null || username.isEmpty()) {
            return ResponseEntity.status(400).body("Username is required");
        }
        if (profile == null || profile.isEmpty()) {
            return ResponseEntity.status(400).body("Profile is required");
        }
        if (usersRepository.existsByUsername(username)) {
            return ResponseEntity.status(400).body("Username already exists");
        }
        Users user = usersRepository.save(Users.builder().profile(profile).username(username).password(password).build());
        return login(Map.of("username", user.getUsername(), "password", user.getPassword()));
    }
    
}
