package com.snaplink.mapper;

import com.snaplink.dto.UrlResponse;
import com.snaplink.entity.Url;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.net.URI;

@Component
public class UrlMapper {

    @Value("${app.base-url:http://localhost:8080}")
    private String baseUrl;

    /** Shortening one of our own links could create an endless redirect loop. */
    public boolean isOwnUrl(String destination) {
        URI target = URI.create(destination);
        URI own = URI.create(baseUrl);
        return own.getHost().equalsIgnoreCase(target.getHost()) && own.getPort() == target.getPort();
    }

    public UrlResponse toResponse(Url url) {
        if (url == null) {
            return null;
        }
        
        // If a custom alias is present, we prioritize it for the short URL representation
        String code = (url.getCustomAlias() != null && !url.getCustomAlias().isEmpty())
                ? url.getCustomAlias()
                : url.getShortCode();

        return UrlResponse.builder()
                .id(url.getId())
                .originalUrl(url.getOriginalUrl())
                .shortCode(url.getShortCode())
                .shortUrl(baseUrl + "/" + code)
                .customAlias(url.getCustomAlias())
                .clickCount(url.getClickCount())
                .createdAt(url.getCreatedAt())
                .expiresAt(url.getExpiresAt())
                .active(url.isActive())
                .userId(url.getUser().getId())
                .build();
    }
}
