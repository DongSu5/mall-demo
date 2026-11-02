package com.mall.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.mall.entity.Product;
import com.mall.vo.ProductVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.math.BigDecimal;

@Mapper
public interface ProductMapper extends BaseMapper<Product> {

    /**
     * 买家侧商品搜索：只返回「在售 + 审核通过 + 店铺正常」的商品，
     * 并聚合 SKU 的最低价/最高价/总库存用于列表展示。
     */
    @Select("""
            <script>
            SELECT p.*, c.name AS category_name, s.name AS store_name,
                   (SELECT MIN(ps.price) FROM product_sku ps WHERE ps.product_id = p.id AND ps.deleted = 0) AS min_price,
                   (SELECT MAX(ps.price) FROM product_sku ps WHERE ps.product_id = p.id AND ps.deleted = 0) AS max_price,
                   (SELECT IFNULL(SUM(ps.stock), 0) FROM product_sku ps WHERE ps.product_id = p.id AND ps.deleted = 0) AS total_stock
            FROM product p
            JOIN store s ON s.id = p.store_id AND s.deleted = 0 AND s.status = 'ACTIVE'
            LEFT JOIN category c ON c.id = p.category_id AND c.deleted = 0
            WHERE p.deleted = 0 AND p.status = 'ON_SALE' AND p.audit_status = 'APPROVED'
            <if test="keyword != null and keyword != ''">
                AND (p.name LIKE CONCAT('%', #{keyword}, '%') OR p.subtitle LIKE CONCAT('%', #{keyword}, '%'))
            </if>
            <if test="categoryId != null">
                AND p.category_id = #{categoryId}
            </if>
            <if test="minPrice != null">
                AND EXISTS (SELECT 1 FROM product_sku ps2 WHERE ps2.product_id = p.id AND ps2.deleted = 0 AND ps2.price &gt;= #{minPrice})
            </if>
            <if test="maxPrice != null">
                AND EXISTS (SELECT 1 FROM product_sku ps3 WHERE ps3.product_id = p.id AND ps3.deleted = 0 AND ps3.price &lt;= #{maxPrice})
            </if>
            <choose>
                <when test="sort == 'sales'">ORDER BY p.sales DESC, p.id DESC</when>
                <when test="sort == 'priceAsc'">ORDER BY min_price ASC, p.id DESC</when>
                <when test="sort == 'priceDesc'">ORDER BY min_price DESC, p.id DESC</when>
                <otherwise>ORDER BY p.id DESC</otherwise>
            </choose>
            </script>
            """)
    IPage<ProductVO> searchOnSale(IPage<ProductVO> page,
                                  @Param("keyword") String keyword,
                                  @Param("categoryId") Long categoryId,
                                  @Param("minPrice") BigDecimal minPrice,
                                  @Param("maxPrice") BigDecimal maxPrice,
                                  @Param("sort") String sort);
}
