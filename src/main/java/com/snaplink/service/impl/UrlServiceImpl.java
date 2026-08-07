package com.snaplink.service.impl;

import com.snaplink.dto.UrlRequest;
import com.snaplink.dto.UrlResponse;
import com.snaplink.dto.UrlUpdateRequest;
import com.snaplink.entity.Url;
import com.snaplink.entity.User;
import com.snaplink.exception.DuplicateAliasException;
import com.snaplink.exception.ExpiredURLException;
import com.snaplink.exception.ResourceNotFoundException;
import com.snaplink.exception.UnauthorizedException;
import com.snaplink.mapper.UrlMapper;
import com.snaplink.repository.UrlRepository;
import com.snaplink.repository.UserRepository;
import com.snaplink.service.UrlService;
import com.snaplink.util.Base62Util;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
@Slf4j
public class UrlServiceImpl implements UrlService {

    private final UrlRepository urlRepository;
    private final UserRepository userRepository;
    private final UrlMapper urlMapper;

    @Override
    @Transactional
    public UrlResponse createShortUrl(UrlRequest request, String userEmail) {
        log.info("Creating short URL for user: {}, originalUrl: {}", userEmail, request.getOriginalUrl());
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with email: " + userEmail));

        String customAlias = request.getCustomAlias();
        String shortCode;

        if (customAlias != null && !customAlias.trim().isEmpty()) {
            customAlias = customAlias.trim();
            // Validate alias is not already used as code or alias
            if (urlRepository.existsByCustomAlias(customAlias) || urlRepository.existsByShortCode(customAlias)) {
                log.warn("Custom alias collision: {}", customAlias);
                throw new DuplicateAliasException("Custom alias '" + customAlias + "' is already in use");
            }
            shortCode = Base62Util.generateShortCode(); // Generate backing short code just in case custom alias is removed or for system indexing
        } else {
            customAlias = null;
            // Generate unique short code with collision handling
            int retries = 0;
            do {
                shortCode = Base62Util.generateShortCode();
                retries++;
            } while ((urlRepository.existsByShortCode(shortCode) || urlRepository.existsByCustomAlias(shortCode)) && retries < 5);

            if (retries >= 5) {
                log.error("Failed to generate unique short code after 5 attempts");
                throw new RuntimeException("Service busy. Please try again.");
            }
        }

        Url url = Url.builder()
                .originalUrl(request.getOriginalUrl())
                .shortCode(shortCode)
                .customAlias(customAlias)
                .expiresAt(request.getExpiresAt())
                .user(user)
                .build();

        Url savedUrl = urlRepository.save(url);
        log.info("Successfully shortened URL: shortCode={}, alias={}", shortCode, customAlias);
        return urlMapper.toResponse(savedUrl);
    }

    @Override
    @Transactional(readOnly = true)
    public UrlResponse getUrlById(Long id, String userEmail) {
        log.info("Fetching URL detail: id={}, user={}", id, userEmail);
        Url url = urlRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("URL not found with id: " + id));

        verifyOwnership(url, userEmail);
        return urlMapper.toResponse(url);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<UrlResponse> getUserUrls(String userEmail, String search, int page, int size, String sortBy, String sortDirection) {
        log.info("Fetching paginated URLs for user: {}, search: {}, page: {}, size: {}", userEmail, search, page, size);
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with email: " + userEmail));

        Sort sort = sortDirection.equalsIgnoreCase("desc") ? Sort.by(sortBy).descending() : Sort.by(sortBy).ascending();
        Pageable pageable = PageRequest.of(page, size, sort);

        Page<Url> urlPage = urlRepository.searchUserUrls(user, search, pageable);
        return urlPage.map(urlMapper::toResponse);
    }

    @Override
    @Transactional
    public UrlResponse updateUrl(Long id, UrlUpdateRequest request, String userEmail) {
        log.info("Updating URL: id={}, user={}", id, userEmail);
        Url url = urlRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("URL not found with id: " + id));

        verifyOwnership(url, userEmail);

        String newAlias = request.getCustomAlias();
        if (newAlias != null && !newAlias.trim().isEmpty()) {
            newAlias = newAlias.trim();
            // If alias is changing, verify new alias is not already in use
            if (!newAlias.equals(url.getCustomAlias())) {
                if (urlRepository.existsByCustomAlias(newAlias) || urlRepository.existsByShortCode(newAlias)) {
                    log.warn("Custom alias collision during update: {}", newAlias);
                    throw new DuplicateAliasException("Custom alias '" + newAlias + "' is already in use");
                }
                url.setCustomAlias(newAlias);
            }
        } else {
            url.setCustomAlias(null);
        }

        url.setOriginalUrl(request.getOriginalUrl());
        url.setExpiresAt(request.getExpiresAt());
        url.setActive(request.isActive());

        Url updatedUrl = urlRepository.save(url);
        log.info("Successfully updated URL: id={}", id);
        return urlMapper.toResponse(updatedUrl);
    }

    @Override
    @Transactional
    public void deleteUrl(Long id, String userEmail) {
        log.info("Deleting URL: id={}, user={}", id, userEmail);
        Url url = urlRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("URL not found with id: " + id));

        verifyOwnership(url, userEmail);
        urlRepository.delete(url);
        log.info("Successfully deleted URL: id={}", id);
    }

    @Override
    @Transactional
    public String getOriginalUrlAndIncrementClick(String shortCodeOrAlias) {
        log.info("Redirection lookup for short code or alias: {}", shortCodeOrAlias);
        Url url = urlRepository.findByShortCodeOrCustomAlias(shortCodeOrAlias)
                .orElseThrow(() -> new ResourceNotFoundException("Short URL not found: " + shortCodeOrAlias));

        if (!url.isActive()) {
            log.warn("Attempted to access inactive URL: {}", shortCodeOrAlias);
            throw new ExpiredURLException("This short URL has been deactivated");
        }

        if (url.getExpiresAt() != null && url.getExpiresAt().isBefore(LocalDateTime.now())) {
            log.warn("Attempted to access expired URL: {}, expired at: {}", shortCodeOrAlias, url.getExpiresAt());
            url.setActive(false);
            urlRepository.save(url);
            throw new ExpiredURLException("This short URL has expired");
        }

        url.setClickCount(url.getClickCount() + 1);
        urlRepository.save(url);
        log.info("Incremented click count for: {}, new count: {}", shortCodeOrAlias, url.getClickCount());

        return url.getOriginalUrl();
    }

    private void verifyOwnership(Url url, String userEmail) {
        if (!url.getUser().getEmail().equalsIgnoreCase(userEmail)) {
            log.error("Access denied for user {} to URL owned by {}", userEmail, url.getUser().getEmail());
            throw new UnauthorizedException("You are not authorized to access or modify this URL resource");
        }
    }
}
