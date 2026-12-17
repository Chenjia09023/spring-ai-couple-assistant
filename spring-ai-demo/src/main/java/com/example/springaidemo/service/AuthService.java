package com.example.springaidemo.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.springaidemo.common.BusinessException;
import com.example.springaidemo.config.JwtUtil;
import com.example.springaidemo.dto.LoginRequest;
import com.example.springaidemo.entity.User;
import com.example.springaidemo.mapper.UserMapper;
import com.example.springaidemo.vo.LoginVO;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

/**
 * 登录业务：查用户 → 比对 BCrypt 密码 → 签发 JWT。
 * 和项目里其它 Service 一样，构造器注入 Mapper，不写 @Autowired。
 */
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    public LoginVO login(LoginRequest request) {
        String username = request.username() == null ? "" : request.username().trim();
        String password = request.password() == null ? "" : request.password();

        if (username.isEmpty() || password.isEmpty()) {
            throw new BusinessException(400, "用户名或密码不能为空");
        }

        User user = userMapper.selectOne(
                new LambdaQueryWrapper<User>().eq(User::getUsername, username));
        // 用户不存在和密码错误给同一个提示，避免泄露"哪些用户名存在"
        if (user == null || !passwordEncoder.matches(password, user.getPasswordHash())) {
            throw new BusinessException(401, "用户名或密码错误");
        }

        String token = jwtUtil.generateToken(user.getUsername());
        return new LoginVO(token, user.getUsername(), user.getNickname());
    }

    /** 供 /api/auth/me 用：token 里的用户名 → 当前登录人信息 */
    public User findByUsername(String username) {
        return userMapper.selectOne(
                new LambdaQueryWrapper<User>().eq(User::getUsername, username));
    }
}
