package org.example.todolist.util;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

@Component
public class JwtUtil {

    @Value("${jwt.secret-key}")
    private String secretStr;

    @Value("${jwt.expire-minute}")
    private Long expireMin;

    private SecretKey getKey() {
        byte[] keyBytes = secretStr.getBytes(StandardCharsets.UTF_8);
        return Keys.hmacShaKeyFor(keyBytes);
    }

    public String generateToken(Long userId, int tokenVersion) {
        long expireMs = expireMin * 60 * 1000;
        return Jwts.builder()
                //载荷
                .subject(userId.toString())
                .claim("ver", tokenVersion)
                .expiration(new Date(System.currentTimeMillis() + expireMs))
                //签名
                .signWith(getKey())
                .compact();
    }

    public JwtPayload parseToken(String token) {
        Claims claims = Jwts.parser()
                .verifyWith(getKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();

        Object versionClaim = claims.get("ver");
        if (claims.getSubject() == null || !(versionClaim instanceof Number version)) {
            throw new JwtException("令牌缺少必要声明");
        }

        try {
            return new JwtPayload(Long.valueOf(claims.getSubject()), version.intValue());
        } catch (NumberFormatException ex) {
            throw new JwtException("令牌中的用户标识无效", ex);
        }
    }

    //载荷记录类
    public record JwtPayload(Long userId, int tokenVersion) {
    }
}
