package com.snaplink.controller;

import com.snaplink.service.UrlService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@Slf4j
public class RedirectController {

    private final UrlService urlService;

    @GetMapping("/{shortCodeOrAlias}")
    public ResponseEntity<Void> redirect(@PathVariable String shortCodeOrAlias) {
        log.info("Redirect request received for code or alias: {}", shortCodeOrAlias);
        String originalUrl = urlService.getOriginalUrlAndIncrementClick(shortCodeOrAlias);
        
        return ResponseEntity.status(HttpStatus.FOUND) // HTTP 302 Found
                .header(HttpHeaders.LOCATION, originalUrl)
                .build();
    }
}
