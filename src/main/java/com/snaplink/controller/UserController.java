package com.snaplink.controller;

import com.snaplink.dto.ApiResponse;
import com.snaplink.dto.UserProfileDto;
import com.snaplink.dto.UserProfileUpdateRequest;
import com.snaplink.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;

@RestController
@RequestMapping("/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @GetMapping("/profile")
    public ResponseEntity<ApiResponse<UserProfileDto>> getProfile(Principal principal) {
        String email = principal.getName();
        UserProfileDto profile = userService.getCurrentUserProfile(email);
        return ResponseEntity.ok(ApiResponse.success("Profile fetched successfully", profile));
    }

    @PutMapping("/profile")
    public ResponseEntity<ApiResponse<UserProfileDto>> updateProfile(
            Principal principal,
            @Valid @RequestBody UserProfileUpdateRequest request) {
        String email = principal.getName();
        UserProfileDto updatedProfile = userService.updateCurrentUserProfile(email, request);
        return ResponseEntity.ok(ApiResponse.success("Profile updated successfully", updatedProfile));
    }
}
