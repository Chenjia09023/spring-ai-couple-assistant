package com.example.springaidemo.config;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.springaidemo.entity.User;
import com.example.springaidemo.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * 启动时确保至少有一个可登录的账号：用户表为空就按配置插入默认账号。
 * 只在"表为空"时插入，不会覆盖你后来手动加的用户，也不会改已有密码。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class UserInitializer implements ApplicationRunner {

    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.auth.default-username:admin}")
    private String defaultUsername;

    @Value("${app.auth.default-password:09023}")
    private String defaultPassword;

    @Override
    public void run(ApplicationArguments args) {
        try {
            Long count = userMapper.selectCount(
                    new LambdaQueryWrapper<User>().eq(User::getUsername, defaultUsername));
            if (count != null && count > 0) {
                log.info("登录账号已存在，跳过默认账号初始化：{}", defaultUsername);
                return;
            }

            User user = new User();
            user.setUsername(defaultUsername);
            user.setPasswordHash(passwordEncoder.encode(defaultPassword));
            user.setNickname(defaultUsername);
            userMapper.insert(user);
            log.warn("已创建默认登录账号：{} / {} —— 部署到公网前请务必通过环境变量改掉！",
                    defaultUsername, defaultPassword);
        } catch (Exception e) {
            // 数据库暂时连不上时不要让整个应用启动失败；表建好后重启会再试一次
            log.warn("初始化默认登录账号失败，请确认已执行 sql/init_user.sql 且数据库可连接：{}", e.getMessage());
        }
    }
}
