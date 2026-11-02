package com.mall.service;

import com.mall.dto.cart.CartAddRequest;
import com.mall.dto.cart.CartUpdateRequest;
import com.mall.vo.CartGroupVO;

import java.util.List;

public interface CartService {

    List<CartGroupVO> list(Long userId);

    void add(Long userId, CartAddRequest request);

    void update(Long userId, Long itemId, CartUpdateRequest request);

    void remove(Long userId, Long itemId);

    long count(Long userId);
}
