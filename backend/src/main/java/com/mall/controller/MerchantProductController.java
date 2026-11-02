package com.mall.controller;

import com.mall.common.PageParams;
import com.mall.common.PageResult;
import com.mall.common.Result;
import com.mall.dto.product.ProductSaveRequest;
import com.mall.dto.product.ProductStatusRequest;
import com.mall.security.SecurityUtils;
import com.mall.service.ProductService;
import com.mall.service.StoreService;
import com.mall.vo.ProductVO;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "商家-商品")
@RestController
@RequestMapping("/api/merchant/products")
@RequiredArgsConstructor
public class MerchantProductController {

    private final ProductService productService;
    private final StoreService storeService;

    @Operation(summary = "我的商品列表")
    @GetMapping
    public Result<PageResult<ProductVO>> list(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "1") long current,
            @RequestParam(defaultValue = "10") long size) {
        Long storeId = storeService.requireActiveStore(SecurityUtils.userId()).getId();
        return Result.ok(productService.merchantList(storeId, keyword, status,
                PageParams.current(current), PageParams.size(size)));
    }

    @Operation(summary = "商品详情（编辑用）")
    @GetMapping("/{id}")
    public Result<ProductVO> detail(@PathVariable Long id) {
        Long storeId = storeService.requireActiveStore(SecurityUtils.userId()).getId();
        return Result.ok(productService.merchantDetail(storeId, id));
    }

    @Operation(summary = "新增商品")
    @PostMapping
    public Result<ProductVO> create(@Valid @RequestBody ProductSaveRequest request) {
        Long storeId = storeService.requireActiveStore(SecurityUtils.userId()).getId();
        return Result.ok(productService.create(storeId, request));
    }

    @Operation(summary = "编辑商品（SKU 整体替换）")
    @PutMapping("/{id}")
    public Result<ProductVO> update(@PathVariable Long id, @Valid @RequestBody ProductSaveRequest request) {
        Long storeId = storeService.requireActiveStore(SecurityUtils.userId()).getId();
        return Result.ok(productService.update(storeId, id, request));
    }

    @Operation(summary = "删除商品")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        Long storeId = storeService.requireActiveStore(SecurityUtils.userId()).getId();
        productService.delete(storeId, id);
        return Result.ok();
    }

    @Operation(summary = "上架 / 下架 / 草稿")
    @PutMapping("/{id}/status")
    public Result<Void> updateStatus(@PathVariable Long id, @Valid @RequestBody ProductStatusRequest request) {
        Long storeId = storeService.requireActiveStore(SecurityUtils.userId()).getId();
        productService.updateStatus(storeId, id, request.status());
        return Result.ok();
    }
}
