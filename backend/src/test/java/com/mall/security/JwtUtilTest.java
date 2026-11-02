package com.mall.security;

import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class JwtUtilTest {

    private static final String SECRET = "mall-dev-secret-key-change-me-0123456789abcdef";

    private JwtUtil newJwtUtil(long expirationMs) {
        JwtProperties props = new JwtProperties();
        props.setSecret(SECRET);
        props.setExpirationMs(expirationMs);
        return new JwtUtil(props);
    }

    @Test
    void generatedTokenCarriesUserIdUsernameAndRole() {
        JwtUtil jwtUtil = newJwtUtil(3_600_000L);

        String token = jwtUtil.generateToken(42L, "alice", "BUYER");
        LoginUser loginUser = jwtUtil.parseToken(token);

        assertEquals(42L, loginUser.id());
        assertEquals("alice", loginUser.username());
        assertEquals("BUYER", loginUser.role());
    }

    @Test
    void tamperedTokenIsRejected() {
        JwtUtil jwtUtil = newJwtUtil(3_600_000L);
        String token = jwtUtil.generateToken(1L, "bob", "BUYER");

        assertThrows(JwtException.class, () -> jwtUtil.parseToken(token + "tampered"));
    }

    @Test
    void expiredTokenIsRejected() throws InterruptedException {
        JwtUtil jwtUtil = newJwtUtil(1L);
        String token = jwtUtil.generateToken(1L, "carol", "BUYER");

        Thread.sleep(20);

        assertThrows(ExpiredJwtException.class, () -> jwtUtil.parseToken(token));
    }
}
