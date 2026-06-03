package com.travel.common;

import java.security.Principal;

public class StompPrincipal implements Principal {
    private final Long userId;
    private final String username;
    private final String nickname;

    public StompPrincipal(Long userId, String username, String nickname) {
        this.userId = userId;
        this.username = username;
        this.nickname = nickname;
    }

    @Override
    public String getName() {
        return username;
    }

    public Long getUserId() {
        return userId;
    }

    public String getNickname() {
        return nickname;
    }
}
