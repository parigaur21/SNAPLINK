package com.snaplink.service;

import com.snaplink.dto.UrlRequest;
import com.snaplink.dto.UrlResponse;
import com.snaplink.dto.UrlUpdateRequest;
import org.springframework.data.domain.Page;

public interface UrlService {

    UrlResponse createShortUrl(UrlRequest request, String userEmail);

    UrlResponse getUrlById(Long id, String userEmail);

    Page<UrlResponse> getUserUrls(String userEmail, String search, int page, int size, String sortBy, String sortDirection);

    UrlResponse updateUrl(Long id, UrlUpdateRequest request, String userEmail);

    void deleteUrl(Long id, String userEmail);

    String getOriginalUrlAndIncrementClick(String shortCodeOrAlias);
}
