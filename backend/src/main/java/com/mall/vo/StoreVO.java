package com.mall.vo;

import com.mall.entity.Store;

import java.time.LocalDateTime;

public record StoreVO(
        Long id,
        Long userId,
        String name,
        String logo,
        String description,
        String status,
        String rejectReason,
        LocalDateTime createdAt,
        String username
) {

    public static StoreVO from(Store store) {
        return new StoreVO(
                store.getId(),
                store.getUserId(),
                store.getName(),
                store.getLogo(),
                store.getDescription(),
                store.getStatus(),
                store.getRejectReason(),
                store.getCreatedAt(),
                null
        );
    }

    public StoreVO withUsername(String username) {
        return new StoreVO(id, userId, name, logo, description, status, rejectReason, createdAt, username);
    }
}
