package com.mall.controller;

import com.mall.common.Result;
import com.mall.dto.store.StoreApplyRequest;
import com.mall.security.SecurityUtils;
import com.mall.service.StoreService;
import com.mall.vo.StoreVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 店铺自助接口：任意登录用户都可查看/提交开店申请（买家也可申请），
 * 审核通过后用户角色升级为 MERCHANT。
 */
@Tag(name = "店铺（登录用户）")
@RestController
@RequestMapping("/api/stores")
@RequiredArgsConstructor
public class StoreController {

    private final StoreService storeService;

    @Operation(summary = "我的店铺（未申请返回 null）")
    @GetMapping("/my")
    public Result<StoreVO> myStore() {
        return Result.ok(storeService.myStore(SecurityUtils.userId()));
    }

    @Operation(summary = "提交 / 重新提交开店申请")
    @PostMapping("/apply")
    public Result<StoreVO> apply(@Valid @RequestBody StoreApplyRequest request) {
        return Result.ok(storeService.applyOrReapply(SecurityUtils.userId(), request));
    }

    @Operation(summary = "修改店铺信息")
    @PutMapping("/my")
    public Result<StoreVO> update(@Valid @RequestBody StoreApplyRequest request) {
        return Result.ok(storeService.updateMyStore(SecurityUtils.userId(), request));
    }
}
