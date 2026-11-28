package com.medicare.auth;

import com.medicare.auth.security.JwtUtil;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class JwtUtilTest {

    private static final String SECRET = "medicare-health-alliances-super-secret-key-for-jwt-signing-2024";

    @Test
    void generatedTokenContainsUsernameAndRole() {
        JwtUtil jwtUtil = new JwtUtil(SECRET, 60000);

        String token = jwtUtil.generateToken("john", "PATIENT");
        Claims claims = jwtUtil.parseToken(token);

        assertEquals("john", claims.getSubject());
        assertEquals("PATIENT", claims.get("role", String.class));
    }

    @Test
    void tamperedTokenIsRejected() {
        JwtUtil jwtUtil = new JwtUtil(SECRET, 60000);
        String token = jwtUtil.generateToken("john", "PATIENT");

        assertThrows(JwtException.class, () -> jwtUtil.parseToken(token + "x"));
    }

    @Test
    void tokenSignedWithAnotherSecretIsRejected() {
        JwtUtil other = new JwtUtil("another-completely-different-secret-key-1234567890", 60000);
        JwtUtil jwtUtil = new JwtUtil(SECRET, 60000);

        String foreignToken = other.generateToken("john", "ADMIN");

        assertThrows(JwtException.class, () -> jwtUtil.parseToken(foreignToken));
    }
}
