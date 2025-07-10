package org.example.mybookmarks.controllers;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.mybookmarks.datamodel.UsersRepository;
import org.example.mybookmarks.model.AuthOkResponse;
import org.example.mybookmarks.model.BookmarkDTO;
import org.example.mybookmarks.model.BookmarkGetRequest;
import org.example.mybookmarks.model.UserCreds;
import org.example.mybookmarks.services.UrlTitleFetcherTestConfig;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Import(UrlTitleFetcherTestConfig.class)
@TestPropertySource(properties = "spring.main.allow-bean-definition-overriding=true")
public class BookmarkApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UsersRepository usersRepository;

    private String userToken;

    @BeforeEach
    void setUp() throws Exception {
        UserCreds user = new UserCreds().email("bookmark-user@example.com").password("password123");
        mockMvc.perform(post("/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(user)));

        MvcResult result = mockMvc.perform(post("/auth")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(user)))
                .andReturn();

        AuthOkResponse response = objectMapper.readValue(result.getResponse().getContentAsString(), AuthOkResponse.class);
        userToken = response.getAuthToken();
    }

    @AfterEach
    void tearDown() {
        usersRepository.deleteAll();
    }

    private String authHeader() {
        return "Bearer " + this.userToken;
    }

    @Test
    void createBookmark_Success() throws Exception {
        BookmarkGetRequest request = new BookmarkGetRequest("https://example.com", "tech");

        mockMvc.perform(post("/bookmark")
                        .header("Authorization", authHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.url").value("https://example.com"))
                .andExpect(jsonPath("$.tag").value("tech"))
                .andExpect(jsonPath("$.title").value("Mocked Title"));
    }

    @Test
    void createBookmark_Unauthorized() throws Exception {
        BookmarkGetRequest request = new BookmarkGetRequest("https://example.com", "tech");

        mockMvc.perform(post("/bookmark")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void createBookmark_UrlFetchFails() throws Exception {
        BookmarkGetRequest request = new BookmarkGetRequest("https://bad-url.com", "fail");

        mockMvc.perform(post("/bookmark")
                        .header("Authorization", authHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getBookmarkById_Success() throws Exception {
        BookmarkGetRequest request = new BookmarkGetRequest("https://get-test.com", "test");
        MvcResult postResult = mockMvc.perform(post("/bookmark")
                        .header("Authorization", authHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andReturn();
        BookmarkDTO createdBookmark = objectMapper.readValue(postResult.getResponse().getContentAsString(), BookmarkDTO.class);

        mockMvc.perform(get("/bookmark/" + createdBookmark.getId())
                        .header("Authorization", authHeader()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(createdBookmark.getId()))
                .andExpect(jsonPath("$.url").value("https://get-test.com"));
    }

    @Test
    void getBookmarkById_NotFound() throws Exception {
        mockMvc.perform(get("/bookmark/99999")
                        .header("Authorization", authHeader()))
                .andExpect(status().isNotFound());
    }

    @Test
    void deleteBookmark_Success() throws Exception {
        BookmarkGetRequest request = new BookmarkGetRequest("https://to-delete.com", "delete");
        MvcResult postResult = mockMvc.perform(post("/bookmark")
                        .header("Authorization", authHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andReturn();
        BookmarkDTO createdBookmark = objectMapper.readValue(postResult.getResponse().getContentAsString(), BookmarkDTO.class);

        mockMvc.perform(delete("/bookmark/" + createdBookmark.getId())
                        .header("Authorization", authHeader()))
                .andExpect(status().isOk());

        mockMvc.perform(get("/bookmark/" + createdBookmark.getId())
                        .header("Authorization", authHeader()))
                .andExpect(status().isNotFound());
    }

    @Test
    void getAllBookmarks_WithSorting() throws Exception {
        mockMvc.perform(post("/bookmark").header("Authorization", authHeader()).contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(new BookmarkGetRequest("https://c.com", null))));
        mockMvc.perform(post("/bookmark").header("Authorization", authHeader()).contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(new BookmarkGetRequest("https://a.com", null))));
        mockMvc.perform(post("/bookmark").header("Authorization", authHeader()).contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(new BookmarkGetRequest("https://b.com", null))));

        mockMvc.perform(get("/bookmark").param("sorting_order", "BY_TITLE")
                        .header("Authorization", authHeader()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title").value("A Title"))
                .andExpect(jsonPath("$[1].title").value("B Title"))
                .andExpect(jsonPath("$[2].title").value("C Title"));
    }

    @Test
    void getAllBookmarks_WithTagFilter() throws Exception {
        mockMvc.perform(post("/bookmark").header("Authorization", authHeader()).contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(new BookmarkGetRequest("https://site1.com", "news"))));
        mockMvc.perform(post("/bookmark").header("Authorization", authHeader()).contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(new BookmarkGetRequest("https://site2.com", "tech"))));
        mockMvc.perform(post("/bookmark").header("Authorization", authHeader()).contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(new BookmarkGetRequest("https://site3.com", "news"))));

        mockMvc.perform(get("/bookmark").param("tag", "news")
                        .header("Authorization", authHeader()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", Matchers.hasSize(2)))
                .andExpect(jsonPath("$[0].tag").value("news"))
                .andExpect(jsonPath("$[1].tag").value("news"));

        mockMvc.perform(get("/bookmark").param("tag", "tech")
                        .header("Authorization", authHeader()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", Matchers.hasSize(1)))
                .andExpect(jsonPath("$[0].tag").value("tech"));
    }


    @Test
    void getAllBookmarks_WithEmptyTagFilter() throws Exception {
        mockMvc.perform(post("/bookmark").header("Authorization", authHeader()).contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(new BookmarkGetRequest("https://tagged.com", "tech"))));
        mockMvc.perform(post("/bookmark").header("Authorization", authHeader()).contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(new BookmarkGetRequest("https://untagged.com", null))));

        mockMvc.perform(get("/bookmark").param("tag", "")
                        .header("Authorization", authHeader()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", Matchers.hasSize(1)))
                .andExpect(jsonPath("$[0].url").value("https://untagged.com"));
    }

    @Test
    void getAllBookmarks_DefaultSortingById() throws Exception {
        MvcResult result1 = mockMvc.perform(post("/bookmark").header("Authorization", authHeader()).contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(new BookmarkGetRequest("https://c.com", null)))).andReturn();
        MvcResult result2 = mockMvc.perform(post("/bookmark").header("Authorization", authHeader()).contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(new BookmarkGetRequest("https://a.com", null)))).andReturn();
        MvcResult result3 = mockMvc.perform(post("/bookmark").header("Authorization", authHeader()).contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(new BookmarkGetRequest("https://b.com", null)))).andReturn();

        BookmarkDTO bookmark1 = objectMapper.readValue(result1.getResponse().getContentAsString(), BookmarkDTO.class);
        BookmarkDTO bookmark2 = objectMapper.readValue(result2.getResponse().getContentAsString(), BookmarkDTO.class);
        BookmarkDTO bookmark3 = objectMapper.readValue(result3.getResponse().getContentAsString(), BookmarkDTO.class);

        mockMvc.perform(get("/bookmark")
                        .header("Authorization", authHeader()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(bookmark1.getId()))
                .andExpect(jsonPath("$[1].id").value(bookmark2.getId()))
                .andExpect(jsonPath("$[2].id").value(bookmark3.getId()));
    }

    @Test
    void getAllBookmarks_WithUrlSorting() throws Exception {
        mockMvc.perform(post("/bookmark").header("Authorization", authHeader()).contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(new BookmarkGetRequest("https://c.com", null))));
        mockMvc.perform(post("/bookmark").header("Authorization", authHeader()).contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(new BookmarkGetRequest("https://a.com", null))));
        mockMvc.perform(post("/bookmark").header("Authorization", authHeader()).contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(new BookmarkGetRequest("https://b.com", null))));

        mockMvc.perform(get("/bookmark").param("sorting_order", "BY_URL")
                        .header("Authorization", authHeader()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].url").value("https://a.com"))
                .andExpect(jsonPath("$[1].url").value("https://b.com"))
                .andExpect(jsonPath("$[2].url").value("https://c.com"));
    }

    @Test
    void getAllBookmarks_WithDateSorting() throws Exception {
        MvcResult result1 = mockMvc.perform(post("/bookmark").header("Authorization", authHeader()).contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(new BookmarkGetRequest("https://first.com", null)))).andReturn();
        // A small delay to ensure distinct creation timestamps
        Thread.sleep(50);
        MvcResult result2 = mockMvc.perform(post("/bookmark").header("Authorization", authHeader()).contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(new BookmarkGetRequest("https://second.com", null)))).andReturn();

        BookmarkDTO bookmark1 = objectMapper.readValue(result1.getResponse().getContentAsString(), BookmarkDTO.class);
        BookmarkDTO bookmark2 = objectMapper.readValue(result2.getResponse().getContentAsString(), BookmarkDTO.class);

        mockMvc.perform(get("/bookmark").param("sorting_order", "BY_DATE")
                        .header("Authorization", authHeader()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(bookmark1.getId()))
                .andExpect(jsonPath("$[1].id").value(bookmark2.getId()));
    }

    @Test
    void getAllBookmarks_InvalidSortingOrder() throws Exception {
        mockMvc.perform(get("/bookmark").param("sorting_order", "INVALID_SORT_OPTION")
                        .header("Authorization", authHeader()))
                .andExpect(status().isBadRequest());
    }
}