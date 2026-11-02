package com.mall.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.mall.common.BusinessException;
import com.mall.common.ResultCode;
import com.mall.dto.category.CategorySaveRequest;
import com.mall.entity.Category;
import com.mall.entity.Product;
import com.mall.mapper.CategoryMapper;
import com.mall.mapper.ProductMapper;
import com.mall.service.CategoryService;
import com.mall.vo.CategoryVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CategoryServiceImpl implements CategoryService {

    private final CategoryMapper categoryMapper;
    private final ProductMapper productMapper;

    @Override
    public List<CategoryVO> listEnabled() {
        return categoryMapper.selectList(new LambdaQueryWrapper<Category>()
                        .eq(Category::getStatus, 1)
                        .orderByAsc(Category::getSort)
                        .orderByAsc(Category::getId))
                .stream()
                .map(CategoryVO::from)
                .toList();
    }

    @Override
    public List<CategoryVO> listAll() {
        return categoryMapper.selectList(new LambdaQueryWrapper<Category>()
                        .orderByAsc(Category::getSort)
                        .orderByAsc(Category::getId))
                .stream()
                .map(CategoryVO::from)
                .toList();
    }

    @Override
    public CategoryVO create(CategorySaveRequest request) {
        Long parentId = request.parentId() == null ? 0L : request.parentId();
        checkParent(parentId, null);

        Category category = new Category();
        category.setParentId(parentId);
        category.setName(request.name());
        category.setIcon(request.icon());
        category.setSort(request.sort() == null ? 0 : request.sort());
        category.setStatus(request.status() == null ? 1 : request.status());
        categoryMapper.insert(category);
        return CategoryVO.from(category);
    }

    @Override
    public CategoryVO update(Long id, CategorySaveRequest request) {
        Category category = requireCategory(id);
        Long parentId = request.parentId() == null ? 0L : request.parentId();
        checkParent(parentId, id);

        category.setParentId(parentId);
        category.setName(request.name());
        category.setIcon(request.icon());
        category.setSort(request.sort() == null ? 0 : request.sort());
        category.setStatus(request.status() == null ? category.getStatus() : request.status());
        categoryMapper.updateById(category);
        return CategoryVO.from(category);
    }

    @Override
    public void delete(Long id) {
        requireCategory(id);
        Long children = categoryMapper.selectCount(
                new LambdaQueryWrapper<Category>().eq(Category::getParentId, id));
        if (children != null && children > 0) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "该分类下还有子分类，无法删除");
        }
        Long products = productMapper.selectCount(
                new LambdaQueryWrapper<Product>().eq(Product::getCategoryId, id));
        if (products != null && products > 0) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "该分类下还有商品，无法删除");
        }
        categoryMapper.deleteById(id);
    }

    private Category requireCategory(Long id) {
        Category category = categoryMapper.selectById(id);
        if (category == null) {
            throw new BusinessException(ResultCode.CATEGORY_NOT_FOUND);
        }
        return category;
    }

    private void checkParent(Long parentId, Long selfId) {
        if (parentId == 0) {
            return;
        }
        if (selfId != null && parentId.equals(selfId)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "上级分类不能是自己");
        }
        if (categoryMapper.selectById(parentId) == null) {
            throw new BusinessException(ResultCode.CATEGORY_NOT_FOUND);
        }
    }
}
