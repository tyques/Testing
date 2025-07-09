package org.example.mybookmarks.controllers;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.mybookmarks.model.BookmarkDTO;
import org.example.mybookmarks.model.BookmarkGetRequest;
import org.example.mybookmarks.security.JwtRequestFilter;
import org.example.mybookmarks.security.MyBookmarksUserDetails;
import org.example.mybookmarks.security.WebSecurityConfig;
import org.example.mybookmarks.services.BookmarksService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Collections;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;


@WebMvcTest(controllers = BookmarkApiController.class,
        excludeFilters = {
                @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, classes = {
                        JwtRequestFilter.class,
                        WebSecurityConfig.class
                })
        })
class BookmarkApiControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private BookmarksService bookmarksService;

    @Autowired
    private ObjectMapper objectMapper;

    private MyBookmarksUserDetails testUserDetails;
    private final Long TEST_USER_ID = 1L;

    @BeforeEach
    void setUp() {
        testUserDetails = new MyBookmarksUserDetails("testuser", "password", TEST_USER_ID);
    }

    @Test
    void bookmarkBookmarkIdDelete_shouldDeleteBookmarkAndReturnOk() throws Exception {
        Long bookmarkId = 100L;
        doNothing().when(bookmarksService).deleteUserBookmark(TEST_USER_ID, bookmarkId);

        mockMvc.perform(delete("/bookmark/{bookmark_id}", bookmarkId)
                        .with(user(testUserDetails))
                        .with(csrf()))
                .andExpect(status().isOk());

        verify(bookmarksService).deleteUserBookmark(TEST_USER_ID, bookmarkId);
    }

    @Test
    void bookmarkBookmarkIdGet_shouldReturnBookmarkWhenFound() throws Exception {
        Long bookmarkId = 101L;

        BookmarkDTO bookmarkDTO = new BookmarkDTO();
        bookmarkDTO.setId(bookmarkId);
        bookmarkDTO.setUrl("http://example.com");
        bookmarkDTO.setTag("example");

        when(bookmarksService.findUserBookmark(TEST_USER_ID, bookmarkId)).thenReturn(bookmarkDTO);

        mockMvc.perform(get("/bookmark/{bookmark_id}", bookmarkId)
                        .with(user(testUserDetails)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(bookmarkId))
                .andExpect(jsonPath("$.url").value("http://example.com"))
                .andExpect(jsonPath("$.tag").value("example"));
    }

    @Test
    void bookmarkGet_shouldReturnListOfBookmarks() throws Exception {
        String tag = "work";
        String sortingOrder = "asc";

        BookmarkDTO bookmark = new BookmarkDTO();
        bookmark.setId(102L);
        bookmark.setUrl("http://test.com");
        bookmark.setTag(tag);
        List<BookmarkDTO> bookmarks = Collections.singletonList(bookmark);

        when(bookmarksService.findUserBookmarks(TEST_USER_ID, tag, sortingOrder)).thenReturn(bookmarks);

        mockMvc.perform(get("/bookmark")
                        .param("tag", tag)
                        .param("sorting_order", sortingOrder)
                        .with(user(testUserDetails)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(102L))
                .andExpect(jsonPath("$[0].tag").value(tag));
    }

    @Test
    void bookmarkPost_shouldCreateBookmarkAndReturnIt() throws Exception {
        BookmarkGetRequest newBookmarkRequest = new BookmarkGetRequest("http://new-bookmark.com", "new_tag");

        BookmarkDTO createdBookmark = new BookmarkDTO();
        createdBookmark.setId(103L);
        createdBookmark.setUrl("http://new-bookmark.com");
        createdBookmark.setTag("new_tag");

        when(bookmarksService.addUserBookmark(eq(TEST_USER_ID), any(String.class), any(String.class)))
                .thenReturn(createdBookmark);

        mockMvc.perform(post("/bookmark")
                        .with(user(testUserDetails))
                        // Добавляем валидный CSRF токен в запрос
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(newBookmarkRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(103L));

        verify(bookmarksService).addUserBookmark(TEST_USER_ID, "http://new-bookmark.com", "new_tag");
    }
}