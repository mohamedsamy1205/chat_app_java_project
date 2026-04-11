package com.websocket.websocket.model;

import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

@Setter
@Getter
@Builder
public class ConversationReference {
    private String conversationId;
    private String participant; // the other participant in the conversation
    private String lastMessage; // the last message in the conversation
    private String lastMessageTimestamp; // the timestamp of the last message
    private String profile;
}
