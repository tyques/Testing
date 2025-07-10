package org.example.mybookmarks.services;

import org.example.mybookmarks.datamodel.UserDAO;
import org.example.mybookmarks.datamodel.UsersRepository;
import org.example.mybookmarks.security.MyBookmarksUserDetails;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class JwtUserDetailsServiceTest {

    @Mock
    private UsersRepository usersRepository;

    @InjectMocks
    private JwtUserDetailsService jwtUserDetailsService;

    @Test
    void loadUserByUsername_whenUserExists_shouldReturnUserDetails() {
        String email = "test@example.com";
        UserDAO userDAO = new UserDAO(email, "passwordHash");
        userDAO.setId(1L);

        when(usersRepository.findFirstByEmail(email)).thenReturn(Optional.of(userDAO));

        UserDetails userDetails = jwtUserDetailsService.loadUserByUsername(email);

        assertNotNull(userDetails);
        assertEquals(email, userDetails.getUsername());
        assertEquals(userDAO.getId(), ((MyBookmarksUserDetails) userDetails).getUserId());
    }

    @Test
    void loadUserByUsername_whenUserDoesNotExist_shouldThrowException() {
        String email = "nonexistent@example.com";
        when(usersRepository.findFirstByEmail(email)).thenReturn(Optional.empty());

        assertThrows(UsernameNotFoundException.class, () -> {
            jwtUserDetailsService.loadUserByUsername(email);
        });
    }
}