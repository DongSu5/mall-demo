package com.mall.service;

import com.mall.dto.cart.CartAddRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 购物车与数据库唯一索引的集成测试：验证「删除过的 SKU 再次加入购物车」不会因
 * uk_user_sku 唯一索引与逻辑删除的组合而失败。
 */
@SpringBootTest
@Transactional
class CartServiceIntegrationTest {

    @Autowired
    private CartService cartService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void allowsAddingSkuAgainAfterCartRowWasLogicallyDeleted() {
        Long skuId = jdbcTemplate.queryForObject(
                "SELECT id FROM product_sku WHERE stock > 0 AND deleted = 0 ORDER BY id LIMIT 1",
                Long.class);
        long userId = 987_654_321L;

        int inserted = jdbcTemplate.update("""
                INSERT INTO cart_item (user_id, product_id, sku_id, store_id, quantity, checked, deleted)
                SELECT ?, ps.product_id, ps.id, p.store_id, 1, 1, 1
                FROM product_sku ps
                JOIN product p ON p.id = ps.product_id
                WHERE ps.id = ?
                """, userId, skuId);
        assertThat(inserted).isEqualTo(1);

        cartService.add(userId, new CartAddRequest(skuId, 1));

        Integer active = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM cart_item WHERE user_id = ? AND sku_id = ? AND deleted = 0",
                Integer.class, userId, skuId);
        assertThat(active).isEqualTo(1);
    }
}
