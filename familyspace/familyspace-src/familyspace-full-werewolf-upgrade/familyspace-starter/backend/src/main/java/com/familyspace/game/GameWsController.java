package com.familyspace.game;

import com.familyspace.game.werewolf.WerewolfGameEngine;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;

import java.util.HashMap;
import java.util.Map;

@Controller
public class GameWsController {
    private final SimpMessagingTemplate messagingTemplate;

    public GameWsController(SimpMessagingTemplate messagingTemplate, WerewolfGameEngine werewolfEngine) {
        this.messagingTemplate = messagingTemplate;
    }

    /** Broadcast full game state to all players in a room */
    public void broadcastGameState(Long roomId, Map<String, Object> state) {
        messagingTemplate.convertAndSend("/topic/game/" + roomId + "/state", (Object) state);
    }

    /** Broadcast a player action to all players */
    public void broadcastAction(Long roomId, Map<String, Object> action) {
        messagingTemplate.convertAndSend("/topic/game/" + roomId + "/action", (Object) action);
    }

    /** Broadcast phase change notification */
    public void broadcastPhaseChange(Long roomId, String phase, Map<String, Object> data) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("phase", phase);
        payload.put("data", data);
        payload.put("timestamp", System.currentTimeMillis());
        messagingTemplate.convertAndSend("/topic/game/" + roomId + "/phase", (Object) payload);
    }

    /** Send private info to a specific player (role, check results, etc.) */
    public void sendPrivateInfo(Long roomId, Long userId, Map<String, Object> data) {
        messagingTemplate.convertAndSendToUser(
            userId.toString(), "/queue/game/" + roomId + "/private", (Object) data);
    }

    /** STOMP handler: in-game chat message */
    @MessageMapping("/game.{roomId}.chat")
    public void handleGameChat(@DestinationVariable Long roomId, Map<String, Object> message) {
        messagingTemplate.convertAndSend("/topic/game/" + roomId + "/chat", (Object) message);
    }

    /** STOMP handler: heartbeat ping */
    @MessageMapping("/game.{roomId}.ping")
    public void handlePing(@DestinationVariable Long roomId, Map<String, Object> ping) {
        Map<String, Object> pong = new HashMap<>();
        pong.put("timestamp", System.currentTimeMillis());
        messagingTemplate.convertAndSend("/topic/game/" + roomId + "/pong", (Object) pong);
    }
}
