package com.mall.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mall.common.BusinessException;
import com.mall.common.PageResult;
import com.mall.common.ResultCode;
import com.mall.constants.ProductStatus;
import com.mall.dto.product.ProductSaveRequest;
import com.mall.dto.product.SkuSaveRequest;
import com.mall.entity.Category;
import com.mall.entity.Product;
import com.mall.entity.ProductSku;
import com.mall.entity.Store;
import com.mall.mapper.CartItemMapper;
import com.mall.mapper.CategoryMapper;
import com.mall.mapper.ProductMapper;
import com.mall.mapper.ProductSkuMapper;
import com.mall.mapper.StoreMapper;
import com.mall.service.ProductService;
import com.mall.vo.ProductVO;
import com.mall.vo.SkuVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ProductServiceImpl implements ProductService {

    private static final Set<String> ALLOWED_STATUS =
            Set.of(ProductStatus.DRAFT, ProductStatus.ON_SALE, ProductStatus.OFF_SALE);

    private final ProductMapper productMapper;
    private final ProductSkuMapper skuMapper;
    private final StoreMapper storeMapper;
    private final CategoryMapper categoryMapper;
    private final CartItemMapper cartItemMapper;

    @Override
    public PageResult<ProductVO> search(String keyword, Long categoryId, BigDecimal minPrice,
                                        BigDecimal maxPrice, String sort, long current, long size) {
        Page<ProductVO> page = new Page<>(current, size);
        IPage<ProductVO> result = productMapper.searchOnSale(
                page, StringUtils.hasText(keyword) ? keyword.trim() : null,
                categoryId, minPrice, maxPrice, sort);
        return PageResult.of(result);
    }

    @Override
    public ProductVO detail(Long id) {
        Product product = productMapper.selectById(id);
        if (product == null
                || !ProductStatus.ON_SALE.equals(product.getStatus())
                || !"APPROVED".equals(product.getAuditStatus())) {
            throw new BusinessException(ResultCode.PRODUCT_NOT_FOUND);
        }
        Store store = storeMapper.selectById(product.getStoreId());
        if (store == null || !"ACTIVE".equals(store.getStatus())) {
            throw new BusinessException(ResultCode.PRODUCT_NOT_FOUND);
        }

        ProductVO vo = ProductVO.from(product);
        vo.setStoreName(store.getName());
        Category category = categoryMapper.selectById(product.getCategoryId());
        if (category != null) {
            vo.setCategoryName(category.getName());
        }
        List<ProductSku> skus = listSkus(product.getId());
        applySkuInfo(vo, skus);
        return vo;
    }

    @Override
    public PageResult<ProductVO> merchantList(Long storeId, String keyword, String status,
                                              long current, long size) {
        LambdaQueryWrapper<Product> wrapper = new LambdaQueryWrapper<Product>()
                .eq(Product::getStoreId, storeId)
                .like(StringUtils.hasText(keyword), Product::getName, keyword)
                .eq(StringUtils.hasText(status), Product::getStatus, status)
                .orderByDesc(Product::getId);
        Page<Product> page = productMapper.selectPage(new Page<>(current, size), wrapper);

        List<ProductVO> records = page.getRecords().stream().map(ProductVO::from).toList();
        enrich(records, false, true);
        return new PageResult<>(records, page.getTotal(), page.getCurrent(), page.getSize());
    }

    @Override
    public ProductVO merchantDetail(Long storeId, Long productId) {
        Product product = requireOwnedProduct(storeId, productId);
        ProductVO vo = ProductVO.from(product);
        applySkuInfo(vo, listSkus(productId));
        return vo;
    }

    @Override
    @Transactional
    public ProductVO create(Long storeId, ProductSaveRequest request) {
        requireCategory(request.categoryId());
        String status = normalizeStatus(request.status());

        Product product = new Product();
        product.setStoreId(storeId);
        product.setCategoryId(request.categoryId());
        product.setName(request.name());
        product.setSubtitle(request.subtitle());
        product.setMainImage(request.mainImage());
        product.setDetail(request.detail());
        product.setStatus(status);
        product.setAuditStatus("APPROVED");
        product.setSales(0);
        productMapper.insert(product);

        List<ProductSku> skus = insertSkus(product.getId(), request.skus());
        ProductVO vo = ProductVO.from(product);
        applySkuInfo(vo, skus);
        return vo;
    }

    @Override
    @Transactional
    public ProductVO update(Long storeId, Long productId, ProductSaveRequest request) {
        Product product = requireOwnedProduct(storeId, productId);
        requireCategory(request.categoryId());

        product.setCategoryId(request.categoryId());
        product.setName(request.name());
        product.setSubtitle(request.subtitle());
        product.setMainImage(request.mainImage());
        product.setDetail(request.detail());
        product.setStatus(normalizeStatus(request.status()));
        productMapper.updateById(product);

        // SKU 整体替换：先清理购物车中引用旧 SKU 的条目，再逻辑删除旧 SKU 并写入新 SKU
        List<ProductSku> oldSkus = listSkus(productId);
        if (!oldSkus.isEmpty()) {
            List<Long> oldIds = oldSkus.stream().map(ProductSku::getId).toList();
            cartItemMapper.physicalDeleteBySkuIds(oldIds);
            skuMapper.delete(new LambdaQueryWrapper<ProductSku>().eq(ProductSku::getProductId, productId));
        }
        List<ProductSku> skus = insertSkus(productId, request.skus());

        ProductVO vo = ProductVO.from(product);
        applySkuInfo(vo, skus);
        return vo;
    }

    @Override
    @Transactional
    public void delete(Long storeId, Long productId) {
        requireOwnedProduct(storeId, productId);
        List<ProductSku> skus = listSkus(productId);
        if (!skus.isEmpty()) {
            List<Long> skuIds = skus.stream().map(ProductSku::getId).toList();
            cartItemMapper.physicalDeleteBySkuIds(skuIds);
            skuMapper.delete(new LambdaQueryWrapper<ProductSku>().eq(ProductSku::getProductId, productId));
        }
        productMapper.deleteById(productId);
    }

    @Override
    public void updateStatus(Long storeId, Long productId, String status) {
        Product product = requireOwnedProduct(storeId, productId);
        product.setStatus(normalizeStatus(status));
        productMapper.updateById(product);
    }

    @Override
    public PageResult<ProductVO> adminList(String keyword, String status, long current, long size) {
        LambdaQueryWrapper<Product> wrapper = new LambdaQueryWrapper<Product>()
                .like(StringUtils.hasText(keyword), Product::getName, keyword)
                .eq(StringUtils.hasText(status), Product::getStatus, status)
                .orderByDesc(Product::getId);
        Page<Product> page = productMapper.selectPage(new Page<>(current, size), wrapper);
        List<ProductVO> records = page.getRecords().stream().map(ProductVO::from).toList();
        enrich(records, true, true);
        return new PageResult<>(records, page.getTotal(), page.getCurrent(), page.getSize());
    }

    @Override
    public void adminForceOffSale(Long productId) {
        Product product = productMapper.selectById(productId);
        if (product == null) {
            throw new BusinessException(ResultCode.PRODUCT_NOT_FOUND);
        }
        product.setStatus(ProductStatus.OFF_SALE);
        productMapper.updateById(product);
    }

    private Product requireOwnedProduct(Long storeId, Long productId) {
        Product product = productMapper.selectById(productId);
        if (product == null || !Objects.equals(product.getStoreId(), storeId)) {
            throw new BusinessException(ResultCode.PRODUCT_NOT_FOUND);
        }
        return product;
    }

    private void requireCategory(Long categoryId) {
        if (categoryMapper.selectById(categoryId) == null) {
            throw new BusinessException(ResultCode.CATEGORY_NOT_FOUND);
        }
    }

    private String normalizeStatus(String status) {
        if (!StringUtils.hasText(status)) {
            return ProductStatus.DRAFT;
        }
        if (!ALLOWED_STATUS.contains(status)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "非法商品状态");
        }
        return status;
    }

    private List<ProductSku> listSkus(Long productId) {
        return skuMapper.selectList(new LambdaQueryWrapper<ProductSku>()
                .eq(ProductSku::getProductId, productId)
                .orderByAsc(ProductSku::getId));
    }

    private List<ProductSku> insertSkus(Long productId, List<SkuSaveRequest> requests) {
        List<ProductSku> skus = requests.stream().map(request -> {
            ProductSku sku = new ProductSku();
            sku.setProductId(productId);
            sku.setSpecs(StringUtils.hasText(request.specs()) ? request.specs() : "{}");
            sku.setPrice(request.price());
            sku.setStock(request.stock());
            sku.setImage(request.image());
            skuMapper.insert(sku);
            return sku;
        }).toList();
        return skus;
    }

    private void applySkuInfo(ProductVO vo, List<ProductSku> skus) {
        vo.setSkus(skus.stream().map(SkuVO::from).toList());
        vo.setMinPrice(skus.stream().map(ProductSku::getPrice)
                .filter(Objects::nonNull).min(Comparator.naturalOrder()).orElse(null));
        vo.setMaxPrice(skus.stream().map(ProductSku::getPrice)
                .filter(Objects::nonNull).max(Comparator.naturalOrder()).orElse(null));
        vo.setTotalStock(skus.stream().mapToInt(sku -> sku.getStock() == null ? 0 : sku.getStock()).sum());
    }

    /**
     * 为列表数据补全 SKU 聚合信息，可选补全店铺名与分类名。
     */
    private void enrich(List<ProductVO> records, boolean withStoreName, boolean withCategoryName) {
        if (records.isEmpty()) {
            return;
        }
        List<Long> productIds = records.stream().map(ProductVO::getId).toList();
        Map<Long, List<ProductSku>> skuMap = skuMapper.selectList(new LambdaQueryWrapper<ProductSku>()
                        .in(ProductSku::getProductId, productIds))
                .stream().collect(Collectors.groupingBy(ProductSku::getProductId));

        Map<Long, Store> storeMap = Map.of();
        if (withStoreName) {
            List<Long> storeIds = records.stream().map(ProductVO::getStoreId).distinct().toList();
            storeMap = storeMapper.selectBatchIds(storeIds).stream()
                    .collect(Collectors.toMap(Store::getId, Function.identity()));
        }
        Map<Long, Category> categoryMap = Map.of();
        if (withCategoryName) {
            List<Long> categoryIds = records.stream().map(ProductVO::getCategoryId).distinct().toList();
            categoryMap = categoryMapper.selectBatchIds(categoryIds).stream()
                    .collect(Collectors.toMap(Category::getId, Function.identity()));
        }

        for (ProductVO vo : records) {
            applySkuInfo(vo, skuMap.getOrDefault(vo.getId(), List.of()));
            if (withStoreName) {
                Store store = storeMap.get(vo.getStoreId());
                vo.setStoreName(store == null ? null : store.getName());
            }
            if (withCategoryName) {
                Category category = categoryMap.get(vo.getCategoryId());
                vo.setCategoryName(category == null ? null : category.getName());
            }
        }
    }
}
