package com.travel.service;

import com.travel.entity.Notification;
import com.travel.mapper.NotificationMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
public class NotificationService {

    @Autowired
    private NotificationMapper notificationMapper;

    @Autowired
    private SimpMessagingTemplate messagingTemplate;

    public void send(Long userId, String type, String title, String content, Long bizId, String bizType) {
        Notification n = new Notification();
        n.setUserId(userId);
        n.setType(type);
        n.setTitle(title);
        n.setContent(content);
        n.setBizId(bizId);
        n.setBizType(bizType);
        n.setIsRead(0);
        n.setCreateTime(LocalDateTime.now());
        n.setDeleted(0);
        notificationMapper.insert(n);

        messagingTemplate.convertAndSend("/topic/user/" + userId + "/notifications", n);
    }
}
