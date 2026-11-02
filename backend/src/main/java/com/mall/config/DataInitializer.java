package com.mall.config;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.mall.constants.ProductStatus;
import com.mall.constants.StoreStatus;
import com.mall.constants.UserRole;
import com.mall.entity.Product;
import com.mall.entity.ProductSku;
import com.mall.entity.Store;
import com.mall.entity.User;
import com.mall.mapper.ProductMapper;
import com.mall.mapper.ProductSkuMapper;
import com.mall.mapper.StoreMapper;
import com.mall.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Map;

/**
 * 首次启动时写入演示数据：平台管理员、两个商家（含店铺与商品）、一个买家。
 * 已存在用户时跳过初始化，但会为缺少图片的演示商品补齐图片，不会覆盖其他数据。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DataInitializer implements ApplicationRunner {

    private static final String IMG_EARBUDS = "/images/products/wireless-earbuds.jpg";
    private static final String IMG_POWER_BANK = "/images/products/power-bank.jpg";
    private static final String IMG_SMARTWATCH = "/images/products/smartwatch.jpg";
    private static final String IMG_TSHIRT = "/images/products/cotton-tshirt.jpg";
    private static final String IMG_BACKPACK = "/images/products/canvas-backpack.jpg";
    private static final String IMG_BOTTLE = "/images/products/thermos-bottle.jpg";

    /**
     * 演示商品配图。图片来自 Pexels（Pexels License，可免费商用、无需署名），
     * 已下载到 frontend/public/images/products，来源见 README。
     */
    private static final Map<String, String> DEMO_PRODUCT_IMAGES = Map.of(
            "无线蓝牙耳机", IMG_EARBUDS,
            "便携充电宝 20000mAh", IMG_POWER_BANK,
            "智能运动手表", IMG_SMARTWATCH,
            "纯棉圆领 T 恤", IMG_TSHIRT,
            "帆布双肩包", IMG_BACKPACK,
            "不锈钢保温杯 500ml", IMG_BOTTLE);

    private final UserMapper userMapper;
    private final StoreMapper storeMapper;
    private final ProductMapper productMapper;
    private final ProductSkuMapper skuMapper;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(ApplicationArguments args) {
        if (userMapper.selectCount(null) == 0) {
            log.info("初始化演示数据...");

            User admin = createUser("admin", "admin123", "平台管理员", UserRole.ADMIN);
            User merchant1 = createUser("merchant1", "merchant123", "数码店主", UserRole.MERCHANT);
            User merchant2 = createUser("merchant2", "merchant123", "服饰店主", UserRole.MERCHANT);
            createUser("buyer1", "buyer123", "测试买家", UserRole.BUYER);

            Store store1 = createStore(merchant1.getId(), "优选数码旗舰店", "精选数码好物，正品保障");
            Store store2 = createStore(merchant2.getId(), "潮流服饰馆", "年轻人的第一件潮流单品");

            createProduct(store1.getId(), 1L, "无线蓝牙耳机", "主动降噪 · 30 小时续航", IMG_EARBUDS,
                    new String[]{"白色", "黑色"}, new BigDecimal[]{
                            new BigDecimal("199.00"), new BigDecimal("219.00")});
            createProduct(store1.getId(), 1L, "便携充电宝 20000mAh", "双向快充 · 可上飞机", IMG_POWER_BANK,
                    new String[]{"标准版"}, new BigDecimal[]{new BigDecimal("129.00")});
            createProduct(store1.getId(), 1L, "智能运动手表", "心率血氧监测 · 14 天续航", IMG_SMARTWATCH,
                    new String[]{"曜石黑", "星光银"}, new BigDecimal[]{
                            new BigDecimal("599.00"), new BigDecimal("649.00")});

            createProduct(store2.getId(), 2L, "纯棉圆领 T 恤", "250g 重磅纯棉 · 不易变形", IMG_TSHIRT,
                    new String[]{"白色", "黑色"}, new BigDecimal[]{
                            new BigDecimal("79.00"), new BigDecimal("79.00")});
            createProduct(store2.getId(), 2L, "帆布双肩包", "大容量 · 通勤旅行两用", IMG_BACKPACK,
                    new String[]{"米白", "黑色"}, new BigDecimal[]{
                            new BigDecimal("89.00"), new BigDecimal("89.00")});
            createProduct(store2.getId(), 3L, "不锈钢保温杯 500ml", "24 小时保温", IMG_BOTTLE,
                    new String[]{"雾蓝"}, new BigDecimal[]{new BigDecimal("59.00")});

            log.info("演示数据初始化完成，管理员账号：admin / admin123");
        }
        patchDemoProductImages();
    }

    /**
     * 为历史库中已存在但未设置图片的演示商品补齐图片。
     * 仅填充空值，不会覆盖商家自行维护的图片。
     */
    private void patchDemoProductImages() {
        DEMO_PRODUCT_IMAGES.forEach((name, image) -> {
            int updated = productMapper.update(null, new LambdaUpdateWrapper<Product>()
                    .set(Product::getMainImage, image)
                    .eq(Product::getName, name)
                    .and(wrapper -> wrapper.isNull(Product::getMainImage)
                            .or().eq(Product::getMainImage, "")));
            if (updated > 0) {
                log.info("已为演示商品补充图片：{}", name);
            }
        });
    }

    private User createUser(String username, String rawPassword, String nickname, String role) {
        User user = new User();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(rawPassword));
        user.setNickname(nickname);
        user.setRole(role);
        user.setStatus(1);
        userMapper.insert(user);
        return user;
    }

    private Store createStore(Long userId, String name, String description) {
        Store store = new Store();
        store.setUserId(userId);
        store.setName(name);
        store.setDescription(description);
        store.setStatus(StoreStatus.ACTIVE);
        storeMapper.insert(store);
        return store;
    }

    private void createProduct(Long storeId, Long categoryId, String name, String subtitle, String mainImage,
                               String[] specNames, BigDecimal[] prices) {
        Product product = new Product();
        product.setStoreId(storeId);
        product.setCategoryId(categoryId);
        product.setName(name);
        product.setSubtitle(subtitle);
        product.setMainImage(mainImage);
        product.setDetail("<p>" + subtitle + "</p><p>这是演示商品，可在商家后台编辑或下架。</p>");
        product.setStatus(ProductStatus.ON_SALE);
        product.setAuditStatus("APPROVED");
        product.setSales((int) (Math.random() * 200));
        productMapper.insert(product);

        for (int i = 0; i < prices.length; i++) {
            ProductSku sku = new ProductSku();
            sku.setProductId(product.getId());
            sku.setSpecs("{\"规格\":\"" + specNames[i] + "\"}");
            sku.setPrice(prices[i]);
            sku.setStock(100);
            skuMapper.insert(sku);
        }
    }
}
