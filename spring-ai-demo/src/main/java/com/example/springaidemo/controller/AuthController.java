package com.example.springaidemo.controller;

import com.example.springaidemo.common.BusinessException;
import com.example.springaidemo.common.Result;
import com.example.springaidemo.dto.LoginRequest;
import com.example.springaidemo.entity.User;
import com.example.springaidemo.service.AuthService;
import com.example.springaidemo.vo.LoginVO;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 登录相关接口。返回值统一包成 Result，和其它 Controller 保持一致。
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    /** 登录：POST /api/auth/login，这个接口在 SecurityConfig 里放行了 */
    @PostMapping("/login")
    public Result<LoginVO> login(@RequestBody LoginRequest request) {
        return Result.ok(authService.login(request));
    }

    /**
     * 当前登录人：GET /api/auth/me。
     * 前端刷新页面后拿它验证本地 token 是否还有效，并恢复用户名显示。
     */
    @GetMapping("/me")
    public Result<Map<String, String>> me(@AuthenticationPrincipal String username) {
        User user = authService.findByUsername(username);
        if (user == null) {
            throw new BusinessException(401, "登录已失效，请重新登录");
        }
        return Result.ok(Map.of(
                "username", user.getUsername(),
                "nickname", user.getNickname() == null ? user.getUsername() : user.getNickname()));
    }
}
