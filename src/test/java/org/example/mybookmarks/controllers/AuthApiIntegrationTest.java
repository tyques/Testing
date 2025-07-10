package org.example.mybookmarks.controllers;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.mybookmarks.datamodel.UsersRepository;
import org.example.mybookmarks.model.UserCreds;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.ArgumentMatchers.any;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
public class AuthApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UsersRepository usersRepository;

    @MockBean
    private AuthenticationManager authenticationManager;

    @BeforeEach
    void setUp() {
        Mockito.reset(authenticationManager);
    }


    @AfterEach
    void tearDown() {
        usersRepository.deleteAll();
    }

    @Test
    void testRegister_Success() throws Exception {
        UserCreds user = new UserCreds().email("test@example.com").password("password123");
        mockMvc.perform(post("/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(user)))
                .andExpect(status().isOk());
    }

    @Test
    void testRegister_UserExists() throws Exception {
        UserCreds user = new UserCreds().email("user-exists@example.com").password("password123");
        mockMvc.perform(post("/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(user)))
                .andExpect(status().isOk());

        mockMvc.perform(post("/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(user)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("You cannot use " + user.getEmail()));
    }

    @Test
    void testRegister_InvalidInput_InvalidEmail() throws Exception {
        UserCreds user = new UserCreds().email("not-an-email").password("password123");
        mockMvc.perform(post("/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(user)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("invalid email"));
    }

    @Test
    void testRegister_InvalidInput_EmptyCredentials() throws Exception {
        UserCreds userWithEmptyEmail = new UserCreds().email("").password("password123");
        mockMvc.perform(post("/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(userWithEmptyEmail)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Invalid input"));
    }

    @Test
    void testAuth_Success() throws Exception {
        UserCreds user = new UserCreds().email("auth-user@example.com").password("password123");
        mockMvc.perform(post("/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(user)));

        Mockito.when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenReturn(null);

        mockMvc.perform(post("/auth")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(user)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.authToken").exists());
    }

    @Test
    void testAuth_UserDisabled() throws Exception {
        UserCreds user = new UserCreds().email("disabled-user@example.com").password("password123");
        mockMvc.perform(post("/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(user)));

        Mockito.when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenThrow(new DisabledException("User is disabled"));

        mockMvc.perform(post("/auth")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(user)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void testAuth_InvalidCredentials() throws Exception {
        UserCreds user = new UserCreds().email("auth-fail@example.com").password("password123");
        mockMvc.perform(post("/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(user)));

        UserCreds wrongCreds = new UserCreds().email(user.getEmail()).password("wrong-password");

        Mockito.when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenThrow(new BadCredentialsException("Invalid Credentials"));

        mockMvc.perform(post("/auth")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(wrongCreds)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void testDeleteAccount_Success() throws Exception {
        UserCreds user = new UserCreds().email("delete-me@example.com").password("password123");
        mockMvc.perform(post("/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(user)))
                .andExpect(status().isOk());

        Mockito.when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenReturn(null);

        MvcResult result = mockMvc.perform(post("/auth")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(user)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.authToken").exists())
                .andReturn();

        String responseString = result.getResponse().getContentAsString();
        String authToken = objectMapper.readTree(responseString).get("authToken").asText();

        mockMvc.perform(delete("/account")
                        .header("Authorization", "Bearer " + authToken))
                .andExpect(status().isOk());

        assertFalse(usersRepository.findFirstByEmail(user.getEmail()).isPresent(),
                "Пользователь должен быть удален из базы данных.");
    }

    @Test
    void testDeleteAccount_Unauthorized() throws Exception {
        mockMvc.perform(delete("/account"))
                .andExpect(status().isUnauthorized());
    }
}