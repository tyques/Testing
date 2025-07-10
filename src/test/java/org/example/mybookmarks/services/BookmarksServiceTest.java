package org.example.mybookmarks.services;

import org.example.mybookmarks.datamodel.Bookmark;
import org.example.mybookmarks.datamodel.BookmarksRepository;
import org.example.mybookmarks.datamodel.UserDAO;
import org.example.mybookmarks.model.BadInputParameters;
import org.example.mybookmarks.model.BookmarkDTO;
import org.example.mybookmarks.model.ResourceNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.modelmapper.ModelMapper;

import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BookmarksServiceTest {

    @Mock
    private BookmarksRepository repo;

    @Mock
    private ModelMapper mapper;

    @Mock
    private UrlTitleFetcher urlTitleFetcher;

    @InjectMocks
    private BookmarksService bookmarksService;

    private UserDAO user;
    private Bookmark bookmark;
    private BookmarkDTO bookmarkDTO;
    private final Long userId = 1L;
    private final Long bookmarkId = 10L;

    @BeforeEach
    void setUp() {
        user = new UserDAO(userId);
        bookmark = new Bookmark("https://example.com", "tech", "Example Title", user);
        bookmark.setId(bookmarkId);
        bookmark.setCreatedDate(Instant.now());

        bookmarkDTO = new BookmarkDTO();
        bookmarkDTO.setId(bookmarkId);
        bookmarkDTO.setUrl("https://example.com");
        bookmarkDTO.setTag("tech");
        bookmarkDTO.setTitle("Example Title");
        bookmarkDTO.setCreatedDate(bookmark.getCreatedDate());
    }

    @Test
    void deleteUserBookmark_shouldCallRepository() {
        doNothing().when(repo).deleteBookmarkByUserAndId(any(UserDAO.class), eq(bookmarkId));
        bookmarksService.deleteUserBookmark(userId, bookmarkId);
        verify(repo, times(1)).deleteBookmarkByUserAndId(any(UserDAO.class), eq(bookmarkId));
    }

    @Test
    void findUserBookmark_whenFound_shouldReturnDTO() {
        when(repo.findByIdAndUserId(bookmarkId, userId)).thenReturn(Optional.of(bookmark));
        when(mapper.map(bookmark, BookmarkDTO.class)).thenReturn(bookmarkDTO);

        BookmarkDTO result = bookmarksService.findUserBookmark(userId, bookmarkId);

        assertNotNull(result);
        assertEquals(bookmarkId, result.getId());
        verify(repo, times(1)).findByIdAndUserId(bookmarkId, userId);
    }

    @Test
    void findUserBookmark_whenNotFound_shouldThrowException() {
        when(repo.findByIdAndUserId(bookmarkId, userId)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> {
            bookmarksService.findUserBookmark(userId, bookmarkId);
        });
    }

    @Test
    void findUserBookmarks_whenNoTag_shouldFindAll() {
        when(repo.findAllByUser(any(UserDAO.class))).thenReturn(Collections.singletonList(bookmark));
        when(mapper.map(any(), eq(BookmarkDTO.class))).thenReturn(bookmarkDTO);

        List<BookmarkDTO> results = bookmarksService.findUserBookmarks(userId, null, null);

        assertFalse(results.isEmpty());
        assertEquals(1, results.size());
        verify(repo, times(1)).findAllByUser(any(UserDAO.class));
    }

    @Test
    void findUserBookmarks_whenEmptyTag_shouldFindByNullTag() {
        when(repo.findAllByUserAndTag(any(UserDAO.class), isNull())).thenReturn(Collections.singletonList(bookmark));
        when(mapper.map(any(), eq(BookmarkDTO.class))).thenReturn(bookmarkDTO);

        List<BookmarkDTO> results = bookmarksService.findUserBookmarks(userId, "", null);

        assertFalse(results.isEmpty());
        verify(repo, times(1)).findAllByUserAndTag(any(UserDAO.class), isNull());
    }

    @Test
    void findUserBookmarks_whenTagProvided_shouldFindByTag() {
        String tag = "tech";
        when(repo.findAllByUserAndTag(any(UserDAO.class), eq(tag))).thenReturn(Collections.singletonList(bookmark));
        when(mapper.map(any(), eq(BookmarkDTO.class))).thenReturn(bookmarkDTO);

        List<BookmarkDTO> results = bookmarksService.findUserBookmarks(userId, tag, null);

        assertFalse(results.isEmpty());
        verify(repo, times(1)).findAllByUserAndTag(any(UserDAO.class), eq(tag));
    }

    @Test
    void findUserBookmarks_withInvalidSortingOrder_shouldThrowException() {
        when(repo.findAllByUser(any(UserDAO.class))).thenReturn(Collections.singletonList(bookmark));

        assertThrows(BadInputParameters.class, () -> {
            bookmarksService.findUserBookmarks(userId, null, "INVALID_ORDER");
        });
    }

    @Test
    void addUserBookmark_shouldSaveAndReturnDTO() {
        String url = "https://new.com";
        String tag = "new";
        String title = "New Title";

        when(urlTitleFetcher.fetchAndGetTitle(url)).thenReturn(title);
        when(repo.save(any(Bookmark.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(mapper.map(any(Bookmark.class), eq(BookmarkDTO.class))).thenReturn(bookmarkDTO);

        BookmarkDTO result = bookmarksService.addUserBookmark(userId, url, tag);

        assertNotNull(result);
        verify(urlTitleFetcher, times(1)).fetchAndGetTitle(url);
        verify(repo, times(1)).save(any(Bookmark.class));
        verify(mapper, times(1)).map(any(Bookmark.class), eq(BookmarkDTO.class));
    }
}