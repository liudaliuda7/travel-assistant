package com.travel.common;

import com.travel.entity.SysUser;
import org.springframework.stereotype.Component;

import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class TokenStore {
    private final ConcurrentHashMap<String, SysUser> map = new ConcurrentHashMap<>();

    public String issue(SysUser user) {
        String token = UUID.randomUUID().toString().replace("-", "");
        map.put(token, user);
        return token;
    }

    public SysUser get(String token) {
        return token == null ? null : map.get(token);
    }

    public void revoke(String token) {
        if (token != null) map.remove(token);
    }

    public void update(SysUser user) {
        map.replaceAll((k, v) -> v.getId().equals(user.getId()) ? user : v);
    }
}
