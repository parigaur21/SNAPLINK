package com.snaplink.controller;

import com.snaplink.dto.ApiResponse;
import com.snaplink.dto.LinkAnalytics;
import com.snaplink.dto.PageResponse;
import com.snaplink.dto.UrlRequest;
import com.snaplink.dto.UrlResponse;
import com.snaplink.dto.UrlUpdateRequest;
import com.snaplink.dto.UserStats;
import com.snaplink.service.UrlService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;

@RestController
@RequestMapping("/urls")
@RequiredArgsConstructor
public class UrlController {

    private final UrlService urlService;

    @PostMapping
    public ResponseEntity<ApiResponse<UrlResponse>> createShortUrl(
            @Valid @RequestBody UrlRequest request,
            Principal principal) {
        String email = principal.getName();
        UrlResponse response = urlService.createShortUrl(request, email);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Short URL created successfully", response));
    }

    @GetMapping("/stats")
    public ResponseEntity<ApiResponse<UserStats>> getStats(Principal principal) {
        return ResponseEntity.ok(ApiResponse.success("Stats fetched successfully",
                urlService.getStats(principal.getName())));
    }

    @GetMapping("/{id}/analytics")
    public ResponseEntity<ApiResponse<LinkAnalytics>> getAnalytics(
            @PathVariable Long id,
            @RequestParam(defaultValue = "14") int days,
            Principal principal) {
        return ResponseEntity.ok(ApiResponse.success("Analytics fetched successfully",
                urlService.getAnalytics(id, days, principal.getName())));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<UrlResponse>> getUrlById(
            @PathVariable Long id,
            Principal principal) {
        String email = principal.getName();
        UrlResponse response = urlService.getUrlById(id, email);
        return ResponseEntity.ok(ApiResponse.success("URL details fetched successfully", response));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<UrlResponse>>> getUserUrls(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDirection,
            @RequestParam(required = false, defaultValue = "") String search,
            Principal principal) {
        String email = principal.getName();
        PageResponse<UrlResponse> urls = urlService.getUserUrls(email, search, page, size, sortBy, sortDirection);
        return ResponseEntity.ok(ApiResponse.success("URLs fetched successfully", urls));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<UrlResponse>> updateUrl(
            @PathVariable Long id,
            @Valid @RequestBody UrlUpdateRequest request,
            Principal principal) {
        String email = principal.getName();
        UrlResponse response = urlService.updateUrl(id, request, email);
        return ResponseEntity.ok(ApiResponse.success("URL updated successfully", response));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteUrl(
            @PathVariable Long id,
            Principal principal) {
        String email = principal.getName();
        urlService.deleteUrl(id, email);
        return ResponseEntity.ok(ApiResponse.success("URL deleted successfully", null));
    }
}
