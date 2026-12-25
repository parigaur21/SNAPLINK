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
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final UserMapper userMapper;

    @Override
    @Transactional(readOnly = true)
    public UserProfileDto getCurrentUserProfile(String email) {
        User user = getUserByEmail(email);
        return userMapper.toProfileDto(user);
    }

    @Override
    @Transactional
    public UserProfileDto updateCurrentUserProfile(String email, UserProfileUpdateRequest request) {
        User user = getUserByEmail(email);

        // Check if email is changing and if new email already exists
        String newEmail = User.normalizeEmail(request.getEmail());
        if (!user.getEmail().equalsIgnoreCase(newEmail)) {
            if (userRepository.existsByEmail(newEmail)) {
                throw new DuplicateAliasException("Email address is already in use by another user");
            }
            user.setEmail(newEmail);
        }

        user.setName(request.getName());
        User updatedUser = userRepository.save(user);
        return userMapper.toProfileDto(updatedUser);
    }

    @Override
    @Transactional(readOnly = true)
    public User getUserByEmail(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }
}
