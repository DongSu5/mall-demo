package com.mall.service;

import com.mall.common.PageResult;
import com.mall.dto.store.StoreApplyRequest;
import com.mall.entity.Store;
import com.mall.vo.StoreVO;

public interface StoreService {

    StoreVO applyOrReapply(Long userId, StoreApplyRequest request);

    /** 商家自己的店铺，未申请时返回 null */
    StoreVO myStore(Long userId);

    StoreVO updateMyStore(Long userId, StoreApplyRequest request);

    /** 校验并返回当前商家的正常营业店铺，供商品/订单操作使用 */
    Store requireActiveStore(Long userId);

    PageResult<StoreVO> adminList(String status, long current, long size);

    void approve(Long storeId);

    void reject(Long storeId, String reason);
}
