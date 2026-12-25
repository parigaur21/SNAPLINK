package com.snaplink.service.impl;

import com.snaplink.dto.UrlRequest;
import com.snaplink.dto.UrlResponse;
import com.snaplink.dto.UrlUpdateRequest;
import com.snaplink.entity.Url;
import com.snaplink.entity.User;
import com.snaplink.entity.UserRole;
import com.snaplink.exception.DuplicateAliasException;
import com.snaplink.exception.ExpiredURLException;
import com.snaplink.exception.ResourceNotFoundException;
import com.snaplink.exception.UnauthorizedException;
import com.snaplink.util.ClickSource;
import com.snaplink.mapper.UrlMapper;
import com.snaplink.repository.ClickEventRepository;
import com.snaplink.repository.UrlRepository;
import com.snaplink.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UrlServiceImplTest {

    @Mock
    private UrlRepository urlRepository;

    @Mock
    private ClickEventRepository clickEventRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private UrlMapper urlMapper;

    @InjectMocks
    private UrlServiceImpl urlService;

    private static final ClickSource DIRECT = ClickSource.from(null, null);

    private User testUser;
    private Url testUrl;
    private String userEmail = "test@example.com";

    @BeforeEach
    void setUp() {
        testUser = User.builder()
                .id(1L)
                .name("Test User")
                .email(userEmail)
                .password("password")
                .role(UserRole.ROLE_USER)
                .build();

        testUrl = Url.builder()
                .id(1L)
                .originalUrl("https://google.com")
                .shortCode("abc1234")
                .customAlias("google")
                .clickCount(0)
                .active(true)
                .user(testUser)
                .build();
    }

    @Test
    void createShortUrl_Success_WithoutAlias() {
        UrlRequest request = UrlRequest.builder()
                .originalUrl("https://google.com")
                .build();

        when(userRepository.findByEmail(userEmail)).thenReturn(Optional.of(testUser));
        when(urlRepository.existsByShortCode(anyString())).thenReturn(false);
        when(urlRepository.save(any(Url.class))).thenReturn(testUrl);
        when(urlMapper.toResponse(any(Url.class))).thenReturn(
                UrlResponse.builder().shortCode("abc1234").originalUrl("https://google.com").build()
        );

        UrlResponse response = urlService.createShortUrl(request, userEmail);

        assertNotNull(response);
        assertEquals("https://google.com", response.getOriginalUrl());
        verify(urlRepository, times(1)).save(any(Url.class));
    }

    @Test
    void createShortUrl_Success_WithCustomAlias() {
        UrlRequest request = UrlRequest.builder()
                .originalUrl("https://google.com")
                .customAlias("google")
                .build();

        when(userRepository.findByEmail(userEmail)).thenReturn(Optional.of(testUser));
        when(urlRepository.existsByCustomAlias("google")).thenReturn(false);
        when(urlRepository.existsByShortCode("google")).thenReturn(false);
        when(urlRepository.save(any(Url.class))).thenReturn(testUrl);
        when(urlMapper.toResponse(any(Url.class))).thenReturn(
                UrlResponse.builder().customAlias("google").originalUrl("https://google.com").build()
        );

        UrlResponse response = urlService.createShortUrl(request, userEmail);

        assertNotNull(response);
        assertEquals("google", response.getCustomAlias());
        verify(urlRepository, times(1)).save(any(Url.class));
    }

    @Test
    void createShortUrl_ThrowsDuplicateAliasException() {
        UrlRequest request = UrlRequest.builder()
                .originalUrl("https://google.com")
                .customAlias("google")
                .build();

        when(userRepository.findByEmail(userEmail)).thenReturn(Optional.of(testUser));
        when(urlRepository.existsByCustomAlias("google")).thenReturn(true);

        assertThrows(DuplicateAliasException.class, () -> urlService.createShortUrl(request, userEmail));
        verify(urlRepository, never()).save(any(Url.class));
    }

    @Test
    void resolveAndRecordClick_Success() {
        when(urlRepository.findByShortCodeOrCustomAlias("abc1234")).thenReturn(Optional.of(testUrl));

        String originalUrl = urlService.resolveAndRecordClick("abc1234", DIRECT);

        assertEquals("https://google.com", originalUrl);
        verify(urlRepository).incrementClickCount(1L);
        verify(clickEventRepository).save(any());
    }

    @Test
    void resolveAndRecordClick_ThrowsResourceNotFoundException() {
        when(urlRepository.findByShortCodeOrCustomAlias("invalid")).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> urlService.resolveAndRecordClick("invalid", DIRECT));
    }

    @Test
    void resolveAndRecordClick_ThrowsExpiredException_WhenInactive() {
        testUrl.setActive(false);
        when(urlRepository.findByShortCodeOrCustomAlias("abc1234")).thenReturn(Optional.of(testUrl));

        assertThrows(ExpiredURLException.class, () -> urlService.resolveAndRecordClick("abc1234", DIRECT));
    }

    @Test
    void resolveAndRecordClick_ThrowsExpiredException_WhenExpired() {
        testUrl.setExpiresAt(Instant.now().minusSeconds(60));
        when(urlRepository.findByShortCodeOrCustomAlias("abc1234")).thenReturn(Optional.of(testUrl));

        assertThrows(ExpiredURLException.class, () -> urlService.resolveAndRecordClick("abc1234", DIRECT));
        verify(urlRepository, never()).incrementClickCount(any());
    }

    @Test
    void getUrlById_ThrowsUnauthorizedException_WhenNotOwner() {
        testUser.setEmail("other@example.com"); // Modify owner
        when(urlRepository.findById(1L)).thenReturn(Optional.of(testUrl));

        assertThrows(UnauthorizedException.class, () -> urlService.getUrlById(1L, userEmail));
    }

    @Test
    void deleteUrl_Success() {
        when(urlRepository.findById(1L)).thenReturn(Optional.of(testUrl));

        urlService.deleteUrl(1L, userEmail);

        verify(urlRepository, times(1)).delete(testUrl);
    }

    @Test
    void createShortUrl_SucceedsWhenOnlyTheLastAttemptIsFree() {
        when(userRepository.findByEmail(userEmail)).thenReturn(Optional.of(testUser));
        when(urlRepository.existsByShortCode(anyString())).thenReturn(true, true, true, true, false);
        when(urlRepository.save(any(Url.class))).thenReturn(testUrl);

        urlService.createShortUrl(UrlRequest.builder().originalUrl("https://google.com").build(), userEmail);

        verify(urlRepository, times(5)).existsByShortCode(anyString());
        verify(urlRepository).save(any(Url.class));
    }
}
