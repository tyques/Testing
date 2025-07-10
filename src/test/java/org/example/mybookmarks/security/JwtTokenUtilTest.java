package org.example.mybookmarks.security;

import io.jsonwebtoken.SignatureException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Collections;
import java.util.Date;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
public class JwtTokenUtilTest {

    @InjectMocks
    private JwtTokenUtil jwtTokenUtil;

    private UserDetails userDetails;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(jwtTokenUtil, "secret", "testSecretKeyWhichIsLongEnoughForHS512");
        userDetails = new User("test@example.com", "password", Collections.emptyList());
    }

    @Test
    void generateToken_shouldCreateValidToken() {
        String token = jwtTokenUtil.generateToken(userDetails);
        assertNotNull(token);
        assertFalse(token.isEmpty());
    }

    @Test
    void getUsernameFromToken_shouldReturnCorrectUsername() {
        String token = jwtTokenUtil.generateToken(userDetails);
        String username = jwtTokenUtil.getUsernameFromToken(token);
        assertEquals(userDetails.getUsername(), username);
    }

    @Test
    void validateToken_withValidToken_shouldReturnTrue() {
        String token = jwtTokenUtil.generateToken(userDetails);
        assertTrue(jwtTokenUtil.validateToken(token, userDetails));
    }

    @Test
    void validateToken_withInvalidUsername_shouldReturnFalse() {
        String token = jwtTokenUtil.generateToken(userDetails);
        UserDetails otherUserDetails = new User("other@example.com", "password", Collections.emptyList());
        assertFalse(jwtTokenUtil.validateToken(token, otherUserDetails));
    }

    @Test
    void validateToken_withInvalidSignature_shouldThrowException() {
        ReflectionTestUtils.setField(jwtTokenUtil, "secret", "anotherSecret");
        String tokenWithDifferentSignature = jwtTokenUtil.generateToken(userDetails);

        ReflectionTestUtils.setField(jwtTokenUtil, "secret", "testSecretKeyWhichIsLongEnoughForHS512");

        assertThrows(SignatureException.class, () -> jwtTokenUtil.validateToken(tokenWithDifferentSignature, userDetails));
    }

    @Test
    void getExpirationDateFromToken_shouldBeInTheFuture() {
        String token = jwtTokenUtil.generateToken(userDetails);
        Date expiration = jwtTokenUtil.getExpirationDateFromToken(token);
        assertTrue(expiration.after(new Date()));
    }
}