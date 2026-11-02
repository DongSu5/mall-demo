package com.mall.controller;

import com.mall.common.PageParams;
import com.mall.common.PageResult;
import com.mall.common.Result;
import com.mall.security.SecurityUtils;
import com.mall.service.OrderService;
import com.mall.service.StoreService;
import com.mall.vo.OrderVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "商家-订单")
@RestController
@RequestMapping("/api/merchant/orders")
@RequiredArgsConstructor
public class MerchantOrderController {

    private final OrderService orderService;
    private final StoreService storeService;

    @Operation(summary = "本店订单列表")
    @GetMapping
    public Result<PageResult<OrderVO>> list(
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "1") long current,
            @RequestParam(defaultValue = "10") long size) {
        Long storeId = storeService.requireActiveStore(SecurityUtils.userId()).getId();
        return Result.ok(orderService.merchantList(storeId, status,
                PageParams.current(current), PageParams.size(size)));
    }

    @Operation(summary = "发货（仅待发货订单）")
    @PostMapping("/{id}/ship")
    public Result<Void> ship(@PathVariable Long id) {
        Long storeId = storeService.requireActiveStore(SecurityUtils.userId()).getId();
        orderService.ship(storeId, id);
        return Result.ok();
    }
}
