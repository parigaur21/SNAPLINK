package com.snaplink.service;

import com.snaplink.dto.AuthResponse;
import com.snaplink.dto.LoginRequest;
import com.snaplink.dto.RegisterRequest;

public interface AuthService {

    AuthResponse register(RegisterRequest request);

    AuthResponse login(LoginRequest request);
}
