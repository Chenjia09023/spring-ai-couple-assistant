package com.example.springaidemo.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.io.IOException;
import java.util.List;

/**
 * 全局门禁：除登录接口外，所有接口都要带有效 JWT。
 *
 * <p>为什么不存 session：JWT 自包含、无状态，前端每次请求带 Authorization 头即可，
 * 服务端不用维护会话，适合这个单机项目。</p>
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private final JwtUtil jwtUtil;

    public SecurityConfig(JwtUtil jwtUtil) {
        this.jwtUtil = jwtUtil;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                // 无状态 JWT 不需要 CSRF；表单登录 / Basic 弹窗也关掉，统一走自己的 /api/auth/login
                .csrf(csrf -> csrf.disable())
                // 放行 CORS 预检请求（OPTIONS），否则前端跨域带 Authorization 头会被浏览器拦下
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                .formLogin(form -> form.disable())
                .httpBasic(basic -> basic.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        // 错误页转发要放行，否则 401 之后再转发到 /error 会被二次拦截。
                        .dispatcherTypeMatchers(jakarta.servlet.DispatcherType.ERROR,
                                jakarta.servlet.DispatcherType.FORWARD,
                                jakarta.servlet.DispatcherType.ASYNC).permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/auth/login").permitAll()
                        .anyRequest().authenticated())
                .exceptionHandling(ex -> ex.authenticationEntryPoint((request, response, authException) ->
                        writeUnauthorized(response)))
                // 放在用户名密码过滤器之前：先解析 token，后面的鉴权规则才能看到登录态
                .addFilterBefore(new JwtAuthFilter(jwtUtil), UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    /**
     * CORS 配置：允许前端跨域带上 Authorization / Content-Type 头。
     * 开发环境走 Vite 代理是同源，用不到；前后端分开部署时这份配置就必需了。
     * allowedOriginPatterns("*") 配合 allowCredentials(true) 是 Spring 允许的写法
     * （allowedOrigins("*") + credentials 会被拒绝）。生产环境建议收紧到具体域名。
     */
    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOriginPatterns(List.of("*"));
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("Authorization", "Content-Type", "Accept"));
        config.setAllowCredentials(true);
        config.setMaxAge(3600L);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }

    /** 密码哈希器：注册成 bean，登录校验和初始化默认用户都用它 */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /**
     * 未登录统一返回 401 + 项目约定的 Result 结构，前端据此跳登录页。
     * 手写 JSON 而不注入 ObjectMapper：Spring Boot 4 默认用 Jackson 3，
     * 直接注入 Jackson 2 的 ObjectMapper 可能拿不到 bean，这里绕开版本差异。
     */
    private void writeUnauthorized(jakarta.servlet.http.HttpServletResponse response) throws IOException {
        response.setStatus(401);
        response.setContentType("application/json;charset=UTF-8");
        response.setCharacterEncoding("UTF-8");
        String body = "{\"code\":401,\"message\":\"请先登录\",\"data\":null,\"timestamp\":"
                + System.currentTimeMillis() + "}";
        response.getWriter().write(body);
    }
}
