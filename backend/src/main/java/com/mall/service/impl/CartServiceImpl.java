package com.mall.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.mall.common.BusinessException;
import com.mall.common.ResultCode;
import com.mall.constants.ProductStatus;
import com.mall.constants.StoreStatus;
import com.mall.dto.cart.CartAddRequest;
import com.mall.dto.cart.CartUpdateRequest;
import com.mall.entity.CartItem;
import com.mall.entity.Product;
import com.mall.entity.ProductSku;
import com.mall.entity.Store;
import com.mall.mapper.CartItemMapper;
import com.mall.mapper.ProductMapper;
import com.mall.mapper.ProductSkuMapper;
import com.mall.mapper.StoreMapper;
import com.mall.service.CartService;
import com.mall.vo.CartGroupVO;
import com.mall.vo.CartItemVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CartServiceImpl implements CartService {

    private final CartItemMapper cartItemMapper;
    private final ProductMapper productMapper;
    private final ProductSkuMapper skuMapper;
    private final StoreMapper storeMapper;

    @Override
    public List<CartGroupVO> list(Long userId) {
        List<CartItem> items = cartItemMapper.selectList(new LambdaQueryWrapper<CartItem>()
                .eq(CartItem::getUserId, userId)
                .orderByDesc(CartItem::getId));
        if (items.isEmpty()) {
            return List.of();
        }

        Map<Long, Product> products = batchMap(
                productMapper.selectBatchIds(distinct(items, CartItem::getProductId)), Product::getId);
        Map<Long, ProductSku> skus = batchMap(
                skuMapper.selectBatchIds(distinct(items, CartItem::getSkuId)), ProductSku::getId);
        Map<Long, Store> stores = batchMap(
                storeMapper.selectBatchIds(distinct(items, CartItem::getStoreId)), Store::getId);

        // LinkedHashMap 保持最近加入的店铺顺序
        Map<Long, CartGroupVO> groups = new LinkedHashMap<>();
        for (CartItem item : items) {
            Product product = products.get(item.getProductId());
            ProductSku sku = skus.get(item.getSkuId());
            if (product == null || sku == null) {
                continue;
            }
            Store store = stores.get(item.getStoreId());
            boolean storeActive = store != null && StoreStatus.ACTIVE.equals(store.getStatus());
            boolean onSale = ProductStatus.ON_SALE.equals(product.getStatus());

            CartItemVO vo = new CartItemVO();
            vo.setId(item.getId());
            vo.setProductId(item.getProductId());
            vo.setSkuId(item.getSkuId());
            vo.setStoreId(item.getStoreId());
            vo.setStoreName(store == null ? "店铺已关闭" : store.getName());
            vo.setProductName(product.getName());
            vo.setProductImage(sku.getImage() != null ? sku.getImage() : product.getMainImage());
            vo.setSpecs(sku.getSpecs());
            vo.setPrice(sku.getPrice());
            vo.setStock(sku.getStock());
            vo.setQuantity(item.getQuantity());
            vo.setChecked(item.getChecked());
            vo.setAvailable(storeActive && onSale && sku.getStock() != null && sku.getStock() > 0);

            groups.computeIfAbsent(item.getStoreId(),
                            key -> new CartGroupVO(key, vo.getStoreName(), new ArrayList<>()))
                    .getItems().add(vo);
        }
        return new ArrayList<>(groups.values());
    }

    @Override
    public void add(Long userId, CartAddRequest request) {
        ProductSku sku = skuMapper.selectById(request.skuId());
        if (sku == null) {
            throw new BusinessException(ResultCode.SKU_NOT_FOUND);
        }
        Product product = productMapper.selectById(sku.getProductId());
        if (product == null || !ProductStatus.ON_SALE.equals(product.getStatus())) {
            throw new BusinessException(ResultCode.PRODUCT_NOT_ON_SALE);
        }
        Store store = storeMapper.selectById(product.getStoreId());
        if (store == null || !StoreStatus.ACTIVE.equals(store.getStatus())) {
            throw new BusinessException(ResultCode.STORE_NOT_APPROVED);
        }

        CartItem existing = cartItemMapper.selectOne(new LambdaQueryWrapper<CartItem>()
                .eq(CartItem::getUserId, userId)
                .eq(CartItem::getSkuId, request.skuId()));

        int targetQuantity = request.quantity() + (existing == null ? 0 : existing.getQuantity());
        if (sku.getStock() == null || targetQuantity > sku.getStock()) {
            throw new BusinessException(ResultCode.STOCK_NOT_ENOUGH);
        }

        if (existing == null) {
            // 历史版本删除购物车走的是逻辑删除，留下的 deleted=1 行会撞上 uk_user_sku 唯一索引
            cartItemMapper.purgeDeleted(userId, request.skuId());

            CartItem item = new CartItem();
            item.setUserId(userId);
            item.setProductId(product.getId());
            item.setSkuId(sku.getId());
            item.setStoreId(product.getStoreId());
            item.setQuantity(request.quantity());
            item.setChecked(1);
            cartItemMapper.insert(item);
        } else {
            existing.setQuantity(targetQuantity);
            cartItemMapper.updateById(existing);
        }
    }

    @Override
    public void update(Long userId, Long itemId, CartUpdateRequest request) {
        CartItem item = requireOwnedItem(userId, itemId);
        if (request.quantity() != null) {
            ProductSku sku = skuMapper.selectById(item.getSkuId());
            if (sku == null) {
                throw new BusinessException(ResultCode.SKU_NOT_FOUND);
            }
            if (sku.getStock() == null || request.quantity() > sku.getStock()) {
                throw new BusinessException(ResultCode.STOCK_NOT_ENOUGH);
            }
            item.setQuantity(request.quantity());
        }
        if (request.checked() != null) {
            item.setChecked(request.checked());
        }
        cartItemMapper.updateById(item);
    }

    @Override
    public void remove(Long userId, Long itemId) {
        requireOwnedItem(userId, itemId);
        cartItemMapper.physicalDeleteById(itemId);
    }

    @Override
    public long count(Long userId) {
        List<CartItem> items = cartItemMapper.selectList(new LambdaQueryWrapper<CartItem>()
                .eq(CartItem::getUserId, userId));
        return items.stream().mapToLong(item -> item.getQuantity() == null ? 0 : item.getQuantity()).sum();
    }

    private CartItem requireOwnedItem(Long userId, Long itemId) {
        CartItem item = cartItemMapper.selectById(itemId);
        if (item == null || !Objects.equals(item.getUserId(), userId)) {
            throw new BusinessException(ResultCode.CART_ITEM_NOT_FOUND);
        }
        return item;
    }

    private static List<Long> distinct(List<CartItem> items, Function<CartItem, Long> getter) {
        return items.stream().map(getter).filter(Objects::nonNull).distinct().toList();
    }

    private static <T> Map<Long, T> batchMap(List<T> list, Function<T, Long> idGetter) {
        return list.stream().collect(Collectors.toMap(idGetter, Function.identity()));
    }
}
