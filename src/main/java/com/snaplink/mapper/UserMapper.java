package com.snaplink.mapper;

import com.snaplink.dto.UserProfileDto;
import com.snaplink.entity.User;
import org.springframework.stereotype.Component;

@Component
public class UserMapper {

    public UserProfileDto toProfileDto(User user) {
        if (user == null) {
            return null;
        }
        return UserProfileDto.builder()
                .id(user.getId())
                .name(user.getName())
                .email(user.getEmail())
                .role(user.getRole())
                .createdAt(user.getCreatedAt())
                .build();
    }
}
