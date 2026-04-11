package com.websocket.websocket.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

@Document(collection = "users")
@Getter
@Setter
@Builder
public class Users {
    @Id
    private String id;
    private String username;
    private String password;
    private String profile; // URL or base64 string for profile picture
}
