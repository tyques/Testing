package org.example.mybookmarks.services;

import org.example.mybookmarks.model.BadInputParameters;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.example.mybookmarks.services.UserService.validateEmail;
import static org.junit.jupiter.api.Assertions.*;

public class UserServiceTest {

    @ParameterizedTest(name = "Тест на невалидном email: {0}")
    @ValueSource(strings = {
            "testexample.com",
            "test@",
            "@domain.com",
            "test@.com",
            "plainaddress",
            "#@%^%#$@#$@#.com",
            "@example.com",
            "Joe Smith <email@example.com>",
            "email.example.com",
            "email@example@example.com",
            ".email@example.com",
            "email.@example.com",
            "email..email@example.com",
            "email@example.com (Joe Smith)",
            "email@example",
            "",
    })
    void testInvalidEmails(String invalidEmail) {
        BadInputParameters exception = assertThrows(
                BadInputParameters.class,
                () -> validateEmail(invalidEmail)
        );

        assertEquals("invalid email", exception.getMessage());
    }

    @Test
    void testValidEmail() {
        assertDoesNotThrow(() -> validateEmail("test@example.com"));
    }

    @Test
    void testNullEmail() {
        assertThrows(NullPointerException.class, () -> validateEmail(null));
    }
}
