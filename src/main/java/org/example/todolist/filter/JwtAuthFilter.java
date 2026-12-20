package org.example.todolist.filter;

import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.example.todolist.common.ApiResponseWriter;
import org.example.todolist.entity.User;
import org.example.todolist.mapper.UserMapper;
import org.example.todolist.util.JwtUtil;
import org.example.todolist.util.UserContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Collections;

@Component
public class JwtAuthFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(JwtAuthFilter.class);

    private final JwtUtil jwtUtil;
    private final UserMapper userMapper;
    private final ApiResponseWriter responseWriter;

    public JwtAuthFilter(JwtUtil jwtUtil, UserMapper userMapper, ApiResponseWriter responseWriter) {
        this.jwtUtil = jwtUtil;
        this.userMapper = userMapper;
        this.responseWriter = responseWriter;
    }

    //过滤器主流程
    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        try {
            String token = resolveToken(request);
            if (token != null && !authenticate(response, token)) {
                return;//有token，数据库炸了，不用继续了
            }
            filterChain.doFilter(request, response);//放行，可能有认证信息也可能没有，交给后续组件
        } finally {
            UserContext.clear();
            SecurityContextHolder.clearContext();
        }
    }

    //
    private boolean authenticate(HttpServletResponse response, String token) throws IOException {
        JwtUtil.JwtPayload payload;
        try {
            payload = jwtUtil.parseToken(token);
        } catch (JwtException | IllegalArgumentException ex) {
            log.debug("JWT 校验失败: {}", ex.getClass().getSimpleName());
            return true;//token解析失败，无认证信息返回
        }

        User user;
        try {
            user = userMapper.selectById(payload.userId());
        } catch (RuntimeException ex) {
            log.error("JWT 校验时查询用户失败", ex);
            responseWriter.write(response, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "服务器异常");
            return false;//数据库炸了，不用继续了
        }

        if (user == null) {
            return true;//数据库查无此人，无认证信息返回
        }

        int currentVersion = user.getTokenVersion() == null ? 0 : user.getTokenVersion();
        if (currentVersion != payload.tokenVersion()) {
            return true;//token版本不对，无认证信息返回
        }

        //认证通过，设置认证信息
        UserContext.setUserId(user.getId());
        UsernamePasswordAuthenticationToken authentication =
                new UsernamePasswordAuthenticationToken(user.getId(), null, Collections.emptyList());
        SecurityContextHolder.getContext().setAuthentication(authentication);
        return true;//携带认证信息返回
    }

    //从请求头中取出token
    private String resolveToken(HttpServletRequest request) {
        String authHeader = request.getHeader("Authorization");
        if (authHeader == null
                || authHeader.length() <= 7
                || !authHeader.regionMatches(true, 0, "Bearer ", 0, 7)) {
            return null;
        }
        String token = authHeader.substring(7).trim();
        return token.isEmpty() ? null : token;
    }
}
