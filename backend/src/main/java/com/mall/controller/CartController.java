package com.mall.controller;

import com.mall.common.Result;
import com.mall.dto.cart.CartAddRequest;
import com.mall.dto.cart.CartUpdateRequest;
import com.mall.security.SecurityUtils;
import com.mall.service.CartService;
import com.mall.vo.CartGroupVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@Tag(name = "购物车")
@RestController
@RequestMapping("/api/cart")
@RequiredArgsConstructor
public class CartController {

    private final CartService cartService;

    @Operation(summary = "购物车（按店铺分组）")
    @GetMapping
    public Result<List<CartGroupVO>> list() {
        return Result.ok(cartService.list(SecurityUtils.userId()));
    }

    @Operation(summary = "加入购物车")
    @PostMapping
    public Result<Void> add(@Valid @RequestBody CartAddRequest request) {
        cartService.add(SecurityUtils.userId(), request);
        return Result.ok();
    }

    @Operation(summary = "修改数量 / 勾选状态")
    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody CartUpdateRequest request) {
        cartService.update(SecurityUtils.userId(), id, request);
        return Result.ok();
    }

    @Operation(summary = "移除条目")
    @DeleteMapping("/{id}")
    public Result<Void> remove(@PathVariable Long id) {
        cartService.remove(SecurityUtils.userId(), id);
        return Result.ok();
    }

    @Operation(summary = "购物车商品总件数")
    @GetMapping("/count")
    public Result<Map<String, Long>> count() {
        return Result.ok(Map.of("count", cartService.count(SecurityUtils.userId())));
    }
}
