package com.snaplink.service.impl;

import com.snaplink.dto.AuthResponse;
import com.snaplink.dto.LoginRequest;
import com.snaplink.dto.RegisterRequest;
import com.snaplink.dto.UserProfileDto;
import com.snaplink.entity.User;
import com.snaplink.entity.UserRole;
import com.snaplink.exception.DuplicateAliasException;
import com.snaplink.exception.UnauthorizedException;
import com.snaplink.mapper.UserMapper;
import com.snaplink.repository.UserRepository;
import com.snaplink.service.AuthService;
import com.snaplink.service.JwtService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    @Override
    @Transactional
    public AuthResponse register(RegisterRequest request) {
        log.info("Processing registration for email: {}", request.getEmail());
        
        if (userRepository.existsByEmail(request.getEmail())) {
            log.warn("Registration failed: email {} already exists", request.getEmail());
            throw new DuplicateAliasException("Email address is already registered");
        }

        User user = User.builder()
                .name(request.getName())
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .role(UserRole.ROLE_USER)
                .build();

        User savedUser = userRepository.save(user);
        String token = jwtService.generateToken(savedUser.getEmail());
        UserProfileDto userProfileDto = userMapper.toProfileDto(savedUser);

        log.info("Successfully registered user: {}", savedUser.getEmail());
        return AuthResponse.builder()
                .token(token)
                .user(userProfileDto)
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        log.info("Processing login attempt for email: {}", request.getEmail());
        
        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> {
                    log.warn("Login failed: user with email {} not found", request.getEmail());
                    return new UnauthorizedException("Invalid email or password");
                });

        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            log.warn("Login failed: password mismatch for email {}", request.getEmail());
            throw new UnauthorizedException("Invalid email or password");
        }

        String token = jwtService.generateToken(user.getEmail());
        UserProfileDto userProfileDto = userMapper.toProfileDto(user);

        log.info("Successfully authenticated user: {}", user.getEmail());
        return AuthResponse.builder()
                .token(token)
                .user(userProfileDto)
                .build();
    }
}
