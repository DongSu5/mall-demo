package com.mall.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mall.common.BusinessException;
import com.mall.common.PageResult;
import com.mall.common.ResultCode;
import com.mall.constants.StoreStatus;
import com.mall.constants.UserRole;
import com.mall.dto.store.StoreApplyRequest;
import com.mall.entity.Store;
import com.mall.entity.User;
import com.mall.mapper.StoreMapper;
import com.mall.mapper.UserMapper;
import com.mall.service.StoreService;
import com.mall.vo.StoreVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class StoreServiceImpl implements StoreService {

    private final StoreMapper storeMapper;
    private final UserMapper userMapper;

    @Override
    @Transactional
    public StoreVO applyOrReapply(Long userId, StoreApplyRequest request) {
        Store store = findByUserId(userId);
        if (store == null) {
            store = new Store();
            store.setUserId(userId);
            store.setName(request.name());
            store.setLogo(request.logo());
            store.setDescription(request.description());
            store.setStatus(StoreStatus.PENDING);
            storeMapper.insert(store);
            return StoreVO.from(store);
        }
        if (!StoreStatus.REJECTED.equals(store.getStatus())) {
            throw new BusinessException(ResultCode.STORE_ALREADY_EXISTS);
        }
        store.setName(request.name());
        store.setLogo(request.logo());
        store.setDescription(request.description());
        store.setStatus(StoreStatus.PENDING);
        store.setRejectReason(null);
        storeMapper.updateById(store);
        return StoreVO.from(store);
    }

    @Override
    public StoreVO myStore(Long userId) {
        Store store = findByUserId(userId);
        return store == null ? null : StoreVO.from(store);
    }

    @Override
    public StoreVO updateMyStore(Long userId, StoreApplyRequest request) {
        Store store = requireStore(userId);
        if (StoreStatus.BANNED.equals(store.getStatus())) {
            throw new BusinessException(ResultCode.STORE_BANNED);
        }
        store.setName(request.name());
        store.setLogo(request.logo());
        store.setDescription(request.description());
        storeMapper.updateById(store);
        return StoreVO.from(store);
    }

    @Override
    public Store requireActiveStore(Long userId) {
        Store store = findByUserId(userId);
        if (store == null) {
            throw new BusinessException(ResultCode.STORE_NOT_FOUND);
        }
        if (StoreStatus.BANNED.equals(store.getStatus())) {
            throw new BusinessException(ResultCode.STORE_BANNED);
        }
        if (!StoreStatus.ACTIVE.equals(store.getStatus())) {
            throw new BusinessException(ResultCode.STORE_NOT_APPROVED);
        }
        return store;
    }

    @Override
    public PageResult<StoreVO> adminList(String status, long current, long size) {
        LambdaQueryWrapper<Store> wrapper = new LambdaQueryWrapper<Store>()
                .eq(StringUtils.hasText(status), Store::getStatus, status)
                .orderByDesc(Store::getId);
        Page<Store> page = storeMapper.selectPage(new Page<>(current, size), wrapper);

        List<Long> userIds = page.getRecords().stream().map(Store::getUserId).toList();
        Map<Long, User> users = userIds.isEmpty() ? Map.of()
                : userMapper.selectBatchIds(userIds).stream()
                .collect(Collectors.toMap(User::getId, Function.identity()));

        List<StoreVO> records = page.getRecords().stream()
                .map(store -> {
                    User user = users.get(store.getUserId());
                    return StoreVO.from(store).withUsername(user == null ? null : user.getUsername());
                })
                .toList();
        return new PageResult<>(records, page.getTotal(), page.getCurrent(), page.getSize());
    }

    @Override
    @Transactional
    public void approve(Long storeId) {
        Store store = requireStoreById(storeId);
        if (!StoreStatus.PENDING.equals(store.getStatus())) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "只有待审核的店铺可以通过审核");
        }
        store.setStatus(StoreStatus.ACTIVE);
        store.setRejectReason(null);
        storeMapper.updateById(store);

        User user = userMapper.selectById(store.getUserId());
        if (user != null && !UserRole.MERCHANT.equals(user.getRole())) {
            user.setRole(UserRole.MERCHANT);
            userMapper.updateById(user);
        }
    }

    @Override
    public void reject(Long storeId, String reason) {
        Store store = requireStoreById(storeId);
        if (!StoreStatus.PENDING.equals(store.getStatus())) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "只有待审核的店铺可以驳回");
        }
        store.setStatus(StoreStatus.REJECTED);
        store.setRejectReason(StringUtils.hasText(reason) ? reason : "未通过审核");
        storeMapper.updateById(store);
    }

    private Store findByUserId(Long userId) {
        return storeMapper.selectOne(new LambdaQueryWrapper<Store>().eq(Store::getUserId, userId));
    }

    private Store requireStore(Long userId) {
        Store store = findByUserId(userId);
        if (store == null) {
            throw new BusinessException(ResultCode.STORE_NOT_FOUND);
        }
        return store;
    }

    private Store requireStoreById(Long storeId) {
        Store store = storeMapper.selectById(storeId);
        if (store == null) {
            throw new BusinessException(ResultCode.STORE_NOT_FOUND);
        }
        return store;
    }
}
