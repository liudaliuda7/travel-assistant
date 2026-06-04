package com.travel.controller;

import com.travel.common.StompPrincipal;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedDeque;

@Controller
public class RoomMessageController {

    private static final int MAX_HISTORY = 50;
    private final ConcurrentHashMap<String, ConcurrentLinkedDeque<Map<String, Object>>> messageHistory = new ConcurrentHashMap<>();

    @Autowired
    private SimpMessagingTemplate messagingTemplate;

    @MessageMapping("/room/{code}/chat")
    public void handleChat(@DestinationVariable String code,
                           @Payload Map<String, String> payload,
                           SimpMessageHeaderAccessor headerAccessor) {
        StompPrincipal principal = (StompPrincipal) headerAccessor.getUser();
        if (principal == null) return;

        Map<String, Object> msg = new HashMap<>();
        msg.put("type", "CHAT");
        msg.put("senderId", principal.getUserId());
        msg.put("senderName", principal.getNickname());
        msg.put("content", payload.get("content"));
        msg.put("timestamp", LocalDateTime.now().toString());

        storeMessage(code, msg);
        messagingTemplate.convertAndSend("/topic/room/" + code + "/messages", msg);
    }

    @MessageMapping("/room/{code}/cursor")
    public void handleCursor(@DestinationVariable String code,
                             @Payload Map<String, Object> payload,
                             SimpMessageHeaderAccessor headerAccessor) {
        StompPrincipal principal = (StompPrincipal) headerAccessor.getUser();
        if (principal == null) return;

        Map<String, Object> msg = new HashMap<>();
        msg.put("userId", principal.getUserId());
        msg.put("nickname", principal.getNickname());
        msg.put("x", payload.get("x"));
        msg.put("y", payload.get("y"));
        messagingTemplate.convertAndSend("/topic/room/" + code + "/cursor", msg);
    }

    @GetMapping("/user/room/{code}/messages")
    @ResponseBody
    public Map<String, Object> getRecentMessages(@PathVariable String code,
                                                  @RequestParam(defaultValue = "50") int limit) {
        ConcurrentLinkedDeque<Map<String, Object>> history = messageHistory.get(code);
        List<Map<String, Object>> list = new ArrayList<>();
        if (history != null) {
            Iterator<Map<String, Object>> it = history.iterator();
            while (it.hasNext() && list.size() < limit) {
                list.add(it.next());
            }
        }
        Map<String, Object> result = new HashMap<>();
        result.put("code", 200);
        result.put("message", "ok");
        result.put("data", list);
        return result;
    }

    public void storeMessage(String code, Map<String, Object> msg) {
        ConcurrentLinkedDeque<Map<String, Object>> history = messageHistory.computeIfAbsent(code, k -> new ConcurrentLinkedDeque<>());
        history.addLast(msg);
        while (history.size() > MAX_HISTORY) {
            history.pollFirst();
        }
    }
}
