package com.snaplink.service.impl;

import com.snaplink.dto.AuthResponse;
import com.snaplink.dto.LoginRequest;
import com.snaplink.dto.RegisterRequest;
import com.snaplink.dto.UserProfileDto;
import com.snaplink.entity.User;
import com.snaplink.entity.UserRole;
import com.snaplink.exception.DuplicateAliasException;
import com.snaplink.exception.InvalidCredentialsException;
import com.snaplink.mapper.UserMapper;
import com.snaplink.repository.UserRepository;
import com.snaplink.service.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceImplTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private UserMapper userMapper;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @InjectMocks
    private AuthServiceImpl authService;

    private User testUser;
    private RegisterRequest registerRequest;
    private LoginRequest loginRequest;

    @BeforeEach
    void setUp() {
        testUser = User.builder()
                .id(1L)
                .name("Alice")
                .email("alice@example.com")
                .password("hashed_password")
                .role(UserRole.ROLE_USER)
                .build();

        registerRequest = RegisterRequest.builder()
                .name("Alice")
                .email("alice@example.com")
                .password("password123")
                .build();

        loginRequest = LoginRequest.builder()
                .email("alice@example.com")
                .password("password123")
                .build();
    }

    @Test
    void register_Success() {
        when(userRepository.existsByEmail(registerRequest.getEmail())).thenReturn(false);
        when(passwordEncoder.encode(registerRequest.getPassword())).thenReturn("hashed_password");
        when(userRepository.save(any(User.class))).thenReturn(testUser);
        when(jwtService.generateToken(testUser.getId())).thenReturn("jwt_token");
        when(userMapper.toProfileDto(testUser)).thenReturn(
                UserProfileDto.builder().id(1L).email("alice@example.com").name("Alice").build()
        );

        AuthResponse response = authService.register(registerRequest);

        assertNotNull(response);
        assertEquals("jwt_token", response.getToken());
        assertEquals("alice@example.com", response.getUser().getEmail());
        verify(userRepository, times(1)).save(any(User.class));
    }

    @Test
    void register_ThrowsDuplicateAliasException() {
        when(userRepository.existsByEmail(registerRequest.getEmail())).thenReturn(true);

        assertThrows(DuplicateAliasException.class, () -> authService.register(registerRequest));
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void login_Success() {
        when(userRepository.findByEmail(loginRequest.getEmail())).thenReturn(Optional.of(testUser));
        when(passwordEncoder.matches(loginRequest.getPassword(), testUser.getPassword())).thenReturn(true);
        when(jwtService.generateToken(testUser.getId())).thenReturn("jwt_token");
        when(userMapper.toProfileDto(testUser)).thenReturn(
                UserProfileDto.builder().id(1L).email("alice@example.com").name("Alice").build()
        );

        AuthResponse response = authService.login(loginRequest);

        assertNotNull(response);
        assertEquals("jwt_token", response.getToken());
        assertEquals("alice@example.com", response.getUser().getEmail());
    }

    @Test
    void login_ThrowsInvalidCredentialsException_WhenUserNotFound() {
        when(userRepository.findByEmail(loginRequest.getEmail())).thenReturn(Optional.empty());

        assertThrows(InvalidCredentialsException.class, () -> authService.login(loginRequest));
    }

    @Test
    void login_ThrowsInvalidCredentialsException_WhenPasswordMismatch() {
        when(userRepository.findByEmail(loginRequest.getEmail())).thenReturn(Optional.of(testUser));
        when(passwordEncoder.matches(loginRequest.getPassword(), testUser.getPassword())).thenReturn(false);

        assertThrows(InvalidCredentialsException.class, () -> authService.login(loginRequest));
    }

    @Test
    void register_StoresEmailInLowerCase() {
        registerRequest.setEmail("Alice@Example.COM");
        when(userRepository.save(any(User.class))).thenReturn(testUser);

        authService.register(registerRequest);

        verify(userRepository).save(argThat(user -> user.getEmail().equals("alice@example.com")));
    }
}
