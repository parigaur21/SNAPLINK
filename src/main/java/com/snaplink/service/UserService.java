package com.snaplink.service;

import com.snaplink.dto.UserProfileDto;
import com.snaplink.dto.UserProfileUpdateRequest;
import com.snaplink.entity.User;

public interface UserService {

    UserProfileDto getCurrentUserProfile(String email);

    UserProfileDto updateCurrentUserProfile(String email, UserProfileUpdateRequest request);

    User getUserByEmail(String email);
}
