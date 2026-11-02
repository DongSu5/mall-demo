package com.mall.service;

import com.mall.dto.category.CategorySaveRequest;
import com.mall.vo.CategoryVO;

import java.util.List;

public interface CategoryService {

    List<CategoryVO> listEnabled();

    List<CategoryVO> listAll();

    CategoryVO create(CategorySaveRequest request);

    CategoryVO update(Long id, CategorySaveRequest request);

    void delete(Long id);
}
