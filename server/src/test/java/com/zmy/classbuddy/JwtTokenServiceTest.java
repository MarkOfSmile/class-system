package com.zmy.classbuddy;

import com.zmy.classbuddy.entity.UserRole;
import com.zmy.classbuddy.security.JwtTokenService;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class JwtTokenServiceTest {

    private static final String SECRET = "class-buddy-unit-test-secret-key-1234567890";

    @Test
    void rejectsSecretShorterThan32Bytes() {
        assertThrows(IllegalStateException.class, () -> new JwtTokenService("too-short", 60_000L));
    }

    @Test
    void issueAndParseRoundTrip() {
        JwtTokenService service = new JwtTokenService(SECRET, 60_000L);
        String token = service.issue(42L, UserRole.TEACHER, "王老师");
        assertNotNull(token);
        JwtTokenService.JwtClaims claims = service.parse(token);
        assertEquals(42L, claims.userId());
        assertEquals("TEACHER", claims.role());
        assertEquals("王老师", claims.displayName());
        assertEquals(60L, service.getExpirationSeconds());
    }

    @Test
    void rejectsTamperedToken() {
        JwtTokenService service = new JwtTokenService(SECRET, 60_000L);
        String token = service.issue(1L, UserRole.STUDENT, "学生A");
        int index = token.indexOf('.') + 3;
        String tampered = token.substring(0, index)
                + (token.charAt(index) == 'a' ? 'b' : 'a')
                + token.substring(index + 1);
        assertThrows(JwtException.class, () -> service.parse(tampered));
    }

    @Test
    void rejectsExpiredToken() {
        JwtTokenService service = new JwtTokenService(SECRET, -1_000L);
        String token = service.issue(1L, UserRole.STUDENT, "学生A");
        assertThrows(JwtException.class, () -> service.parse(token));
    }
}
