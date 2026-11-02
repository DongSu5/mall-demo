package com.mall.controller;

import com.mall.common.PageParams;
import com.mall.common.PageResult;
import com.mall.common.Result;
import com.mall.dto.order.CreateOrderRequest;
import com.mall.dto.order.PayRequest;
import com.mall.security.SecurityUtils;
import com.mall.service.OrderService;
import com.mall.vo.OrderVO;
import com.mall.vo.PayResultVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "订单（买家）")
@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;

    @Operation(summary = "下单（按商家拆单）")
    @PostMapping
    public Result<List<OrderVO>> create(@Valid @RequestBody CreateOrderRequest request) {
        return Result.ok(orderService.create(SecurityUtils.userId(), request));
    }

    @Operation(summary = "我的订单列表")
    @GetMapping
    public Result<PageResult<OrderVO>> list(
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "1") long current,
            @RequestParam(defaultValue = "10") long size) {
        return Result.ok(orderService.buyerList(SecurityUtils.userId(), status,
                PageParams.current(current), PageParams.size(size)));
    }

    @Operation(summary = "订单详情")
    @GetMapping("/{id}")
    public Result<OrderVO> detail(@PathVariable Long id) {
        return Result.ok(orderService.buyerDetail(SecurityUtils.userId(), id));
    }

    @Operation(summary = "模拟支付")
    @PostMapping("/{id}/pay")
    public Result<PayResultVO> pay(@PathVariable Long id,
                                   @RequestBody(required = false) PayRequest request) {
        boolean success = request == null || request.success() == null || request.success();
        return Result.ok(orderService.pay(SecurityUtils.userId(), id, success));
    }

    @Operation(summary = "取消订单（仅待支付）")
    @PostMapping("/{id}/cancel")
    public Result<Void> cancel(@PathVariable Long id) {
        orderService.cancel(SecurityUtils.userId(), id);
        return Result.ok();
    }

    @Operation(summary = "确认收货（仅待收货）")
    @PostMapping("/{id}/confirm")
    public Result<Void> confirm(@PathVariable Long id) {
        orderService.confirm(SecurityUtils.userId(), id);
        return Result.ok();
    }
}
