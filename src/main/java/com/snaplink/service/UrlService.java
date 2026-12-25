package com.snaplink.service;

import com.snaplink.dto.LinkAnalytics;
import com.snaplink.dto.PageResponse;
import com.snaplink.dto.UrlRequest;
import com.snaplink.dto.UrlResponse;
import com.snaplink.dto.UrlUpdateRequest;
import com.snaplink.dto.UserStats;
import com.snaplink.util.ClickSource;

public interface UrlService {
    UrlResponse createShortUrl(UrlRequest request, String userEmail);
    UrlResponse getUrlById(Long id, String userEmail);
    PageResponse<UrlResponse> getUserUrls(String userEmail, String search, int page, int size, String sortBy, String sortDirection);
    UrlResponse updateUrl(Long id, UrlUpdateRequest request, String userEmail);
    void deleteUrl(Long id, String userEmail);
    UserStats getStats(String userEmail);
    LinkAnalytics getAnalytics(Long id, int days, String userEmail);

    /** Finds the destination for a public visit and records the click. */
    String resolveAndRecordClick(String shortCodeOrAlias, ClickSource source);
}
