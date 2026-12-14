package com.familyspace.chat;

import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.SendTo;
import org.springframework.stereotype.Controller;

@Controller
public class ChatWsController {
    private final ChatMessageRepository messageRepository;

    public ChatWsController(ChatMessageRepository messageRepository) {
        this.messageRepository = messageRepository;
    }

    @MessageMapping("/chat.group.{groupId}")
    @SendTo("/topic/groups/{groupId}")
    public ChatMessage sendGroup(@DestinationVariable Long groupId, ChatDtos.ChatPayload payload) {
        ChatMessage msg = new ChatMessage();
        msg.setGroupId(groupId);
        msg.setFromUserId(payload.fromUserId());
        msg.setMessageType(payload.messageType() == null ? "TEXT" : payload.messageType());
        msg.setContent(payload.content());
        msg.setMediaUrl(payload.mediaUrl());
        return messageRepository.save(msg);
    }
}
