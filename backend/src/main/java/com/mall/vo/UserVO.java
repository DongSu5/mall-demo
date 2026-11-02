package com.mall.vo;

import com.mall.entity.User;

import java.time.LocalDateTime;

public record UserVO(
        Long id,
        String username,
        String nickname,
        String phone,
        String avatar,
        String role,
        Integer status,
        LocalDateTime createdAt
) {

    public static UserVO from(User user) {
        return new UserVO(
                user.getId(),
                user.getUsername(),
                user.getNickname(),
                user.getPhone(),
                user.getAvatar(),
                user.getRole(),
                user.getStatus(),
                user.getCreatedAt()
        );
    }
}
