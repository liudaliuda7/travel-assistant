package com.travel.interceptor;

import com.travel.common.StompPrincipal;
import com.travel.entity.SysUser;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.stereotype.Component;

@Component
public class AuthChannelInterceptor implements ChannelInterceptor {

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        if (accessor != null && StompCommand.CONNECT.equals(accessor.getCommand())) {
            SysUser user = (SysUser) accessor.getSessionAttributes().get("user");
            if (user != null) {
                accessor.setUser(new StompPrincipal(user.getId(), user.getUsername(), user.getNickname()));
            }
        }
        return message;
    }
}
