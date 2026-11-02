package com.mall.controller;

import com.mall.common.PageParams;
import com.mall.common.PageResult;
import com.mall.common.Result;
import com.mall.service.ProductService;
import com.mall.vo.ProductVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "平台-商品管理")
@RestController
@RequestMapping("/api/admin/products")
@RequiredArgsConstructor
public class AdminProductController {

    private final ProductService productService;

    @Operation(summary = "全平台商品列表")
    @GetMapping
    public Result<PageResult<ProductVO>> list(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "1") long current,
            @RequestParam(defaultValue = "10") long size) {
        return Result.ok(productService.adminList(keyword, status,
                PageParams.current(current), PageParams.size(size)));
    }

    @Operation(summary = "强制下架商品")
    @PutMapping("/{id}/off-sale")
    public Result<Void> offSale(@PathVariable Long id) {
        productService.adminForceOffSale(id);
        return Result.ok();
    }
}
