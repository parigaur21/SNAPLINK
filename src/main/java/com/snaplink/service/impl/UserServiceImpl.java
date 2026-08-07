package com.snaplink.service.impl;

import com.snaplink.dto.UserProfileDto;
import com.snaplink.dto.UserProfileUpdateRequest;
import com.snaplink.entity.User;
import com.snaplink.exception.DuplicateAliasException;
import com.snaplink.exception.ResourceNotFoundException;
import com.snaplink.mapper.UserMapper;
import com.snaplink.repository.UserRepository;
import com.snaplink.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final UserMapper userMapper;

    @Override
    @Transactional(readOnly = true)
    public UserProfileDto getCurrentUserProfile(String email) {
        log.info("Fetching profile for user email: {}", email);
        User user = getUserByEmail(email);
        return userMapper.toProfileDto(user);
    }

    @Override
    @Transactional
    public UserProfileDto updateCurrentUserProfile(String email, UserProfileUpdateRequest request) {
        log.info("Updating profile for user email: {}", email);
        User user = getUserByEmail(email);

        // Check if email is changing and if new email already exists
        if (!user.getEmail().equalsIgnoreCase(request.getEmail())) {
            if (userRepository.existsByEmail(request.getEmail())) {
                log.warn("Attempted profile update to already existing email: {}", request.getEmail());
                throw new DuplicateAliasException("Email address is already in use by another user");
            }
            user.setEmail(request.getEmail());
        }

        user.setName(request.getName());
        User updatedUser = userRepository.save(user);
        log.info("Successfully updated profile for user email: {}", updatedUser.getEmail());
        return userMapper.toProfileDto(updatedUser);
    }

    @Override
    @Transactional(readOnly = true)
    public User getUserByEmail(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> {
                    log.error("User profile not found for email: {}", email);
                    return new ResourceNotFoundException("User not found with email: " + email);
                });
    }
}
