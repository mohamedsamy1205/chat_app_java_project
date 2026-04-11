package com.websocket.websocket.model;

import java.util.List;

import org.springframework.data.mongodb.core.mapping.Document;

import org.springframework.data.annotation.Id;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

@Document(collection = "conversations")
@Getter
@Setter
@Builder
public class Conversations {
    @Id
    private String id;
    private List<String> participants; // ["mohamed", "ahmed"]
}
