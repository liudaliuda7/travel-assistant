package com.travel.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.travel.common.BusinessException;
import com.travel.common.CurrentUserHolder;
import com.travel.common.ErrorCode;
import com.travel.common.Result;
import com.travel.common.TokenStore;
import com.travel.entity.SysUser;
import com.travel.mapper.SysUserMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/auth")
public class AuthController {

    @Autowired private SysUserMapper userMapper;
    @Autowired private TokenStore tokenStore;

    @PostMapping("/login")
    public Result<Map<String, Object>> login(@RequestBody Map<String, String> body) {
        String username = body.getOrDefault("username", "").trim();
        String password = body.getOrDefault("password", "").trim();
        String role = body.getOrDefault("role", "USER").trim();
        if (username.isEmpty() || password.isEmpty()) {
            throw new BusinessException(ErrorCode.AUTH_003, "用户名或密码不能为空");
        }
        SysUser user = userMapper.selectOne(new QueryWrapper<SysUser>().eq("username", username));
        if (user == null || !password.equals(user.getPassword())) {
            throw new BusinessException(ErrorCode.AUTH_004, "用户名或密码错误");
        }
        if (user.getStatus() != null && user.getStatus() == 0) {
            throw new BusinessException(ErrorCode.AUTH_005, "账号已被禁用");
        }
        if ("ADMIN".equalsIgnoreCase(role) && !"ADMIN".equalsIgnoreCase(user.getRole())) {
            throw new BusinessException(ErrorCode.AUTH_006, "非管理员账号，无法登录后台");
        }
        String token = tokenStore.issue(user);
        Map<String, Object> data = new HashMap<>();
        data.put("token", token);
        SysUser safe = sanitize(user);
        data.put("user", safe);
        return Result.success(data);
    }

    @PostMapping("/register")
    public Result<SysUser> register(@RequestBody SysUser body) {
        if (body.getUsername() == null || body.getUsername().isEmpty()
                || body.getPassword() == null || body.getPassword().isEmpty()) {
            throw new BusinessException(ErrorCode.AUTH_008, "用户名和密码必填");
        }
        Long count = userMapper.selectCount(new QueryWrapper<SysUser>().eq("username", body.getUsername()));
        if (count > 0) throw new BusinessException(ErrorCode.AUTH_007, "用户名已存在");
        SysUser u = new SysUser();
        u.setUsername(body.getUsername());
        u.setPassword(body.getPassword());
        u.setNickname(body.getNickname() == null ? body.getUsername() : body.getNickname());
        u.setPhone(body.getPhone());
        u.setEmail(body.getEmail());
        u.setRole("USER");
        u.setStatus(1);
        userMapper.insert(u);
        return Result.success(sanitize(u));
    }

    @GetMapping("/me")
    public Result<SysUser> me() {
        return Result.success(sanitize(CurrentUserHolder.require()));
    }

    @PostMapping("/logout")
    public Result<Void> logout(@RequestHeader(value = "Authorization", required = false) String auth,
                               @RequestHeader(value = "token", required = false) String tk) {
        String token = tk;
        if (token == null && auth != null && auth.startsWith("Bearer ")) token = auth.substring(7);
        tokenStore.revoke(token);
        return Result.success();
    }

    @PostMapping("/password")
    public Result<Void> changePassword(@RequestBody Map<String, String> body) {
        SysUser u = CurrentUserHolder.require();
        String oldPwd = body.getOrDefault("oldPassword", "");
        String newPwd = body.getOrDefault("newPassword", "");
        if (newPwd.length() < 6) throw new BusinessException(ErrorCode.AUTH_009, "新密码至少6位");
        SysUser db = userMapper.selectById(u.getId());
        if (!oldPwd.equals(db.getPassword())) throw new BusinessException(ErrorCode.AUTH_010, "原密码错误");
        db.setPassword(newPwd);
        userMapper.updateById(db);
        tokenStore.update(db);
        return Result.success();
    }

    @PostMapping("/profile")
    public Result<SysUser> updateProfile(@RequestBody SysUser body) {
        SysUser u = CurrentUserHolder.require();
        SysUser db = userMapper.selectById(u.getId());
        if (body.getNickname() != null) db.setNickname(body.getNickname());
        if (body.getPhone() != null) db.setPhone(body.getPhone());
        if (body.getEmail() != null) db.setEmail(body.getEmail());
        if (body.getAvatar() != null) db.setAvatar(body.getAvatar());
        userMapper.updateById(db);
        tokenStore.update(db);
        return Result.success(sanitize(db));
    }

    private SysUser sanitize(SysUser u) {
        SysUser copy = new SysUser();
        copy.setId(u.getId());
        copy.setUsername(u.getUsername());
        copy.setNickname(u.getNickname());
        copy.setAvatar(u.getAvatar());
        copy.setPhone(u.getPhone());
        copy.setEmail(u.getEmail());
        copy.setRole(u.getRole());
        copy.setStatus(u.getStatus());
        copy.setCreateTime(u.getCreateTime());
        return copy;
    }
}
