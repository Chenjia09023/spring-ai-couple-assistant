package com.example.springaidemo.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

/**
 * 每个请求进来先看 Authorization: Bearer &lt;token&gt;，有效就把用户放进 SecurityContext。
 * 无效 token 不在这里拒绝——直接放行到 Security 的鉴权规则，由入口统一返回 401，
 * 这样 JSON 接口和流式接口走同一套响应，不会各写一遍。
 *
 * <p>注意：这个类不要加 @Component，否则会被容器当 servlet filter 注册，导致执行两次。
 * 它由 SecurityConfig 手动 new 并通过 addFilterBefore 挂进 Security 过滤器链。</p>
 */
@RequiredArgsConstructor
public class JwtAuthFilter extends OncePerRequestFilter {

    private final JwtUtil jwtUtil;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            String username = jwtUtil.parseUsername(header.substring(7));
            if (username != null && SecurityContextHolder.getContext().getAuthentication() == null) {
                // 三参构造器会把 authentication 标记为已认证；权限列表为空即可，
                // 因为当前是"登录即可访问全部接口"的全局门禁，没有角色区分。
                var authentication = new UsernamePasswordAuthenticationToken(username, null, List.of());
                SecurityContextHolder.getContext().setAuthentication(authentication);
            }
        }
        filterChain.doFilter(request, response);
    }
}
