package org.example.mybookmarks.services;

import org.example.mybookmarks.model.BadInputParameters;
import org.jsoup.Connection;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.select.Elements;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class UrlTitleFetcherTest {

    @InjectMocks
    private UrlTitleFetcher urlTitleFetcher;

    @Test
    void fetchAndGetTitle_whenTitleExists_shouldReturnTitle() throws IOException {
        String url = "https://example.com";
        String expectedTitle = "Example Domain";

        try (MockedStatic<Jsoup> mockedJsoup = mockStatic(Jsoup.class)) {
            Connection mockConnection = mock(Connection.class);
            Document mockDocument = mock(Document.class);
            Elements mockElements = mock(Elements.class);

            mockedJsoup.when(() -> Jsoup.connect(url)).thenReturn(mockConnection);
            when(mockConnection.get()).thenReturn(mockDocument);
            when(mockDocument.select("title")).thenReturn(mockElements);
            when(mockElements.hasText()).thenReturn(true);
            when(mockElements.text()).thenReturn(expectedTitle);

            String actualTitle = urlTitleFetcher.fetchAndGetTitle(url);

            assertEquals(expectedTitle, actualTitle);
        }
    }

    @Test
    void fetchAndGetTitle_whenTitleIsEmpty_shouldThrowException() throws IOException {
        String url = "https://no-title.com";
        try (MockedStatic<Jsoup> mockedJsoup = mockStatic(Jsoup.class)) {
            Connection mockConnection = mock(Connection.class);
            Document mockDocument = mock(Document.class);
            Elements mockElements = mock(Elements.class);

            mockedJsoup.when(() -> Jsoup.connect(url)).thenReturn(mockConnection);
            when(mockConnection.get()).thenReturn(mockDocument);
            when(mockDocument.select("title")).thenReturn(mockElements);
            when(mockElements.hasText()).thenReturn(false);

            BadInputParameters ex = assertThrows(BadInputParameters.class, () -> {
                urlTitleFetcher.fetchAndGetTitle(url);
            });
            assertTrue(ex.getMessage().contains("error occurred"));
        }
    }

    @Test
    void fetchAndGetTitle_whenConnectionFails_shouldThrowException() throws IOException {
        String url = "https://invalid-url.com";
        try (MockedStatic<Jsoup> mockedJsoup = mockStatic(Jsoup.class)) {
            Connection mockConnection = mock(Connection.class);
            mockedJsoup.when(() -> Jsoup.connect(url)).thenReturn(mockConnection);
            when(mockConnection.get()).thenThrow(new IOException("Connection failed"));

            BadInputParameters ex = assertThrows(BadInputParameters.class, () -> {
                urlTitleFetcher.fetchAndGetTitle(url);
            });
            assertTrue(ex.getMessage().contains("error occurred"));
        }
    }
}