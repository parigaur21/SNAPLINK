package com.snaplink.mapper;

import com.snaplink.dto.UrlResponse;
import com.snaplink.entity.Url;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class UrlMapper {

    @Value("${app.base-url:http://localhost:8080}")
    private String baseUrl;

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
