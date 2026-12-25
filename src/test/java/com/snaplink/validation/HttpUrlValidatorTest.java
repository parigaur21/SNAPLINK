package com.snaplink.validation;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HttpUrlValidatorTest {

    private final HttpUrlValidator validator = new HttpUrlValidator();

    @ParameterizedTest
    @ValueSource(strings = {"https://example.com", "http://example.com:8443/path", "https://example.com#section", "https://sub.example.co.in/a?b=c&d=e"})
    void acceptsWebUrls(String url) {
        assertTrue(validator.isValid(url, null));
    }

    @ParameterizedTest
    @ValueSource(strings = {"javascript:alert(1)", "data:text/html,hi", "ftp://example.com", "example.com", "https://", "https://localhost", "https://exa mple.com"})
    void rejectsEverythingElse(String url) {
        assertFalse(validator.isValid(url, null));
    }
}
