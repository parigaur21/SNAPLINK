package com.snaplink.service;

public interface JwtService {
    String generateToken(Long userId);

    /** Verifies the signature and expiry, then returns the user id. Throws if the token is not valid. */
    Long parseUserId(String token);
}
