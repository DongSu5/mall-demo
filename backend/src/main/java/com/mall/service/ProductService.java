package com.mall.service;

import com.mall.common.PageResult;
import com.mall.dto.product.ProductSaveRequest;
import com.mall.vo.ProductVO;

import java.math.BigDecimal;

public interface ProductService {

    PageResult<ProductVO> search(String keyword, Long categoryId, BigDecimal minPrice,
                                 BigDecimal maxPrice, String sort, long current, long size);

    ProductVO detail(Long id);

    PageResult<ProductVO> merchantList(Long storeId, String keyword, String status, long current, long size);

    ProductVO merchantDetail(Long storeId, Long productId);

    ProductVO create(Long storeId, ProductSaveRequest request);

    ProductVO update(Long storeId, Long productId, ProductSaveRequest request);

    void delete(Long storeId, Long productId);

    void updateStatus(Long storeId, Long productId, String status);

    PageResult<ProductVO> adminList(String keyword, String status, long current, long size);

    void adminForceOffSale(Long productId);
}
