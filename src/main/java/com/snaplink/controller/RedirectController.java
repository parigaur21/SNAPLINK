package com.snaplink.controller;

import com.snaplink.service.UrlService;
import com.snaplink.util.ClickSource;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class RedirectController {

    private final UrlService urlService;

    /**
     * 302 rather than 301: browsers remember a 301, so later clicks would skip the
     * server and never be counted, and edits to the link would not take effect.
     */
    @GetMapping("/{shortCodeOrAlias}")
    public ResponseEntity<Void> redirect(
            @PathVariable String shortCodeOrAlias,
            @RequestHeader(value = HttpHeaders.REFERER, required = false) String referrer,
            @RequestHeader(value = HttpHeaders.USER_AGENT, required = false) String userAgent) {
        String destination = urlService.resolveAndRecordClick(shortCodeOrAlias, ClickSource.from(referrer, userAgent));
        return ResponseEntity.status(HttpStatus.FOUND)
                .cacheControl(CacheControl.noStore())
                .header(HttpHeaders.LOCATION, destination)
                .build();
    }
}
