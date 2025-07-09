package org.example.mybookmarks.services;

import org.example.mybookmarks.datamodel.UserDAO;
import org.example.mybookmarks.datamodel.UsersRepository;
import org.example.mybookmarks.model.BadInputParameters;
import org.example.mybookmarks.model.ConflictDataException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.example.mybookmarks.services.UserService.validateEmail;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;


@ExtendWith(MockitoExtension.class)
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

    @Mock
    private UsersRepository usersRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UserService userService;

    // Вспомогательные переменные для тестов
    private String email;
    private String password;
    private String encodedPassword;

    @BeforeEach
    void setUp() {
        // Инициализация общих данных перед каждым тестом
        email = "test@example.com";
        password = "plainPassword123";
        encodedPassword = "encodedPasswordABC";
    }


    @Test
    void addNewUser_whenEmailIsNotTaken_shouldSaveNewUser() throws ConflictDataException {
        when(passwordEncoder.encode(password)).thenReturn(encodedPassword);
        when(usersRepository.save(any(UserDAO.class))).thenAnswer(invocation -> invocation.getArgument(0));

        userService.addNewUser(email, password);


        ArgumentCaptor<UserDAO> userCaptor = ArgumentCaptor.forClass(UserDAO.class);

        verify(passwordEncoder, times(1)).encode(password);

        verify(usersRepository, times(1)).save(userCaptor.capture());

        UserDAO savedUser = userCaptor.getValue();

        assertNotNull(savedUser);
        assertEquals(email, savedUser.getEmail());
        assertEquals(encodedPassword, savedUser.getPasswordHash());
    }


    @Test
    void addNewUser_whenEmailIsAlreadyTaken_shouldThrowConflictDataException() {

        when(passwordEncoder.encode(password)).thenReturn(encodedPassword);

        when(usersRepository.save(any(UserDAO.class))).thenThrow(new DataIntegrityViolationException("Email already exists"));


        ConflictDataException exception = assertThrows(ConflictDataException.class, () -> userService.addNewUser(email, password));

        assertEquals("You cannot use " + email, exception.getMessage());

        verify(usersRepository, times(1)).save(any(UserDAO.class));
    }

    @Test
    void deleteUserTest(){
        final long userId = 1L;

        doNothing().when(usersRepository).deleteById(userId);

        userService.deleteAccount(userId);

        verify(usersRepository, times(1)).deleteById(userId);
    }
}
