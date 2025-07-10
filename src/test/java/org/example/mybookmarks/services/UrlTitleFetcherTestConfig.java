package org.example.mybookmarks.services;

import org.example.mybookmarks.model.BadInputParameters;
import org.mockito.Mockito;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

@TestConfiguration
public class UrlTitleFetcherTestConfig {

    @Bean
    @Primary
    public UrlTitleFetcher urlTitleFetcher() {
        UrlTitleFetcher mockFetcher = Mockito.mock(UrlTitleFetcher.class);

        // Настраиваем общее поведение для любого URL
        Mockito.when(mockFetcher.fetchAndGetTitle(Mockito.anyString())).thenReturn("Mocked Title");

        // Настраиваем поведение для конкретных URL, используемых в тестах
        Mockito.when(mockFetcher.fetchAndGetTitle("https://bad-url.com"))
                .thenThrow(new BadInputParameters("error occurred"));

        Mockito.when(mockFetcher.fetchAndGetTitle("https://c.com")).thenReturn("C Title");
        Mockito.when(mockFetcher.fetchAndGetTitle("https://a.com")).thenReturn("A Title");
        Mockito.when(mockFetcher.fetchAndGetTitle("https://b.com")).thenReturn("B Title");

        return mockFetcher;
    }
}