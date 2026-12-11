-- ============================================================
-- 扩充演示商品数据
-- 用法：mysql -u root -p mall < docs/database/seed_more_products.sql
-- 说明：按商品名判重，可重复执行；依赖初始种子数据（分类 1-6、店铺 1-2）。
--       新商品不配图，前端会显示首字母渐变占位。
-- ============================================================

USE mall;

-- ---------------- 手机数码（分类 1 / 店铺 1） ----------------
INSERT INTO product (store_id, category_id, name, subtitle, main_image, detail, status, audit_status, sales)
SELECT 1, 1, '机械键盘 87键', '热插拔 · PBT 键帽', NULL,
       '<p>热插拔 · PBT 键帽</p><p>这是演示商品，可在商家后台编辑或下架。</p>', 'ON_SALE', 'APPROVED', 136
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM product WHERE name = '机械键盘 87键' AND deleted = 0);
INSERT INTO product_sku (product_id, specs, price, stock)
SELECT id, '{"规格":"青轴"}', 299.00, 100 FROM product
WHERE name = '机械键盘 87键' AND deleted = 0
  AND NOT EXISTS (SELECT 1 FROM product_sku s WHERE s.product_id = product.id AND s.specs = '{"规格":"青轴"}');
INSERT INTO product_sku (product_id, specs, price, stock)
SELECT id, '{"规格":"红轴"}', 299.00, 100 FROM product
WHERE name = '机械键盘 87键' AND deleted = 0
  AND NOT EXISTS (SELECT 1 FROM product_sku s WHERE s.product_id = product.id AND s.specs = '{"规格":"红轴"}');
INSERT INTO product_sku (product_id, specs, price, stock)
SELECT id, '{"规格":"茶轴"}', 319.00, 100 FROM product
WHERE name = '机械键盘 87键' AND deleted = 0
  AND NOT EXISTS (SELECT 1 FROM product_sku s WHERE s.product_id = product.id AND s.specs = '{"规格":"茶轴"}');

INSERT INTO product (store_id, category_id, name, subtitle, main_image, detail, status, audit_status, sales)
SELECT 1, 1, '无线静音鼠标', '静音微动 · 双模连接', NULL,
       '<p>静音微动 · 双模连接</p><p>这是演示商品，可在商家后台编辑或下架。</p>', 'ON_SALE', 'APPROVED', 210
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM product WHERE name = '无线静音鼠标' AND deleted = 0);
INSERT INTO product_sku (product_id, specs, price, stock)
SELECT id, '{"规格":"白色"}', 89.00, 150 FROM product
WHERE name = '无线静音鼠标' AND deleted = 0
  AND NOT EXISTS (SELECT 1 FROM product_sku s WHERE s.product_id = product.id AND s.specs = '{"规格":"白色"}');
INSERT INTO product_sku (product_id, specs, price, stock)
SELECT id, '{"规格":"黑色"}', 89.00, 150 FROM product
WHERE name = '无线静音鼠标' AND deleted = 0
  AND NOT EXISTS (SELECT 1 FROM product_sku s WHERE s.product_id = product.id AND s.specs = '{"规格":"黑色"}');

INSERT INTO product (store_id, category_id, name, subtitle, main_image, detail, status, audit_status, sales)
SELECT 1, 1, '27英寸 4K 显示器', 'IPS 广色域 · Type-C 75W 供电', NULL,
       '<p>IPS 广色域 · Type-C 75W 供电</p><p>这是演示商品，可在商家后台编辑或下架。</p>', 'ON_SALE', 'APPROVED', 42
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM product WHERE name = '27英寸 4K 显示器' AND deleted = 0);
INSERT INTO product_sku (product_id, specs, price, stock)
SELECT id, '{"规格":"标准版"}', 1499.00, 30 FROM product
WHERE name = '27英寸 4K 显示器' AND deleted = 0
  AND NOT EXISTS (SELECT 1 FROM product_sku s WHERE s.product_id = product.id AND s.specs = '{"规格":"标准版"}');

-- ---------------- 服饰鞋包（分类 2 / 店铺 2） ----------------
INSERT INTO product (store_id, category_id, name, subtitle, main_image, detail, status, audit_status, sales)
SELECT 2, 2, '男士休闲夹克', '防风防泼水 · 多口袋设计', NULL,
       '<p>防风防泼水 · 多口袋设计</p><p>这是演示商品，可在商家后台编辑或下架。</p>', 'ON_SALE', 'APPROVED', 77
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM product WHERE name = '男士休闲夹克' AND deleted = 0);
INSERT INTO product_sku (product_id, specs, price, stock)
SELECT id, '{"规格":"军绿 L"}', 299.00, 60 FROM product
WHERE name = '男士休闲夹克' AND deleted = 0
  AND NOT EXISTS (SELECT 1 FROM product_sku s WHERE s.product_id = product.id AND s.specs = '{"规格":"军绿 L"}');
INSERT INTO product_sku (product_id, specs, price, stock)
SELECT id, '{"规格":"黑色 XL"}', 299.00, 60 FROM product
WHERE name = '男士休闲夹克' AND deleted = 0
  AND NOT EXISTS (SELECT 1 FROM product_sku s WHERE s.product_id = product.id AND s.specs = '{"规格":"黑色 XL"}');

INSERT INTO product (store_id, category_id, name, subtitle, main_image, detail, status, audit_status, sales)
SELECT 2, 2, '轻量跑步鞋', '回弹中底 · 防滑外底', NULL,
       '<p>回弹中底 · 防滑外底</p><p>这是演示商品，可在商家后台编辑或下架。</p>', 'ON_SALE', 'APPROVED', 158
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM product WHERE name = '轻量跑步鞋' AND deleted = 0);
INSERT INTO product_sku (product_id, specs, price, stock)
SELECT id, '{"规格":"白色 42"}', 359.00, 80 FROM product
WHERE name = '轻量跑步鞋' AND deleted = 0
  AND NOT EXISTS (SELECT 1 FROM product_sku s WHERE s.product_id = product.id AND s.specs = '{"规格":"白色 42"}');
INSERT INTO product_sku (product_id, specs, price, stock)
SELECT id, '{"规格":"灰色 43"}', 359.00, 80 FROM product
WHERE name = '轻量跑步鞋' AND deleted = 0
  AND NOT EXISTS (SELECT 1 FROM product_sku s WHERE s.product_id = product.id AND s.specs = '{"规格":"灰色 43"}');

INSERT INTO product (store_id, category_id, name, subtitle, main_image, detail, status, audit_status, sales)
SELECT 2, 2, '真皮托特包', '头层牛皮 · 通勤大容量', NULL,
       '<p>头层牛皮 · 通勤大容量</p><p>这是演示商品，可在商家后台编辑或下架。</p>', 'ON_SALE', 'APPROVED', 63
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM product WHERE name = '真皮托特包' AND deleted = 0);
INSERT INTO product_sku (product_id, specs, price, stock)
SELECT id, '{"规格":"焦糖棕"}', 459.00, 40 FROM product
WHERE name = '真皮托特包' AND deleted = 0
  AND NOT EXISTS (SELECT 1 FROM product_sku s WHERE s.product_id = product.id AND s.specs = '{"规格":"焦糖棕"}');

-- ---------------- 家居日用（分类 3 / 店铺 1） ----------------
INSERT INTO product (store_id, category_id, name, subtitle, main_image, detail, status, audit_status, sales)
SELECT 1, 3, '记忆棉护颈枕', '慢回弹 · 人体工学曲线', NULL,
       '<p>慢回弹 · 人体工学曲线</p><p>这是演示商品，可在商家后台编辑或下架。</p>', 'ON_SALE', 'APPROVED', 189
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM product WHERE name = '记忆棉护颈枕' AND deleted = 0);
INSERT INTO product_sku (product_id, specs, price, stock)
SELECT id, '{"规格":"标准款"}', 129.00, 120 FROM product
WHERE name = '记忆棉护颈枕' AND deleted = 0
  AND NOT EXISTS (SELECT 1 FROM product_sku s WHERE s.product_id = product.id AND s.specs = '{"规格":"标准款"}');

INSERT INTO product (store_id, category_id, name, subtitle, main_image, detail, status, audit_status, sales)
SELECT 1, 3, '陶瓷马克杯 350ml', '高温釉面 · 可微波加热', NULL,
       '<p>高温釉面 · 可微波加热</p><p>这是演示商品，可在商家后台编辑或下架。</p>', 'ON_SALE', 'APPROVED', 301
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM product WHERE name = '陶瓷马克杯 350ml' AND deleted = 0);
INSERT INTO product_sku (product_id, specs, price, stock)
SELECT id, '{"规格":"奶白"}', 39.00, 200 FROM product
WHERE name = '陶瓷马克杯 350ml' AND deleted = 0
  AND NOT EXISTS (SELECT 1 FROM product_sku s WHERE s.product_id = product.id AND s.specs = '{"规格":"奶白"}');
INSERT INTO product_sku (product_id, specs, price, stock)
SELECT id, '{"规格":"墨绿"}', 39.00, 200 FROM product
WHERE name = '陶瓷马克杯 350ml' AND deleted = 0
  AND NOT EXISTS (SELECT 1 FROM product_sku s WHERE s.product_id = product.id AND s.specs = '{"规格":"墨绿"}');

INSERT INTO product (store_id, category_id, name, subtitle, main_image, detail, status, audit_status, sales)
SELECT 1, 3, '护眼无线台灯', '无频闪 · 三档调光', NULL,
       '<p>无频闪 · 三档调光</p><p>这是演示商品，可在商家后台编辑或下架。</p>', 'ON_SALE', 'APPROVED', 94
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM product WHERE name = '护眼无线台灯' AND deleted = 0);
INSERT INTO product_sku (product_id, specs, price, stock)
SELECT id, '{"规格":"白色"}', 159.00, 70 FROM product
WHERE name = '护眼无线台灯' AND deleted = 0
  AND NOT EXISTS (SELECT 1 FROM product_sku s WHERE s.product_id = product.id AND s.specs = '{"规格":"白色"}');

-- ---------------- 食品生鲜（分类 4 / 店铺 2） ----------------
INSERT INTO product (store_id, category_id, name, subtitle, main_image, detail, status, audit_status, sales)
SELECT 2, 4, '云南小粒咖啡豆 500g', '中深烘焙 · 坚果风味', NULL,
       '<p>中深烘焙 · 坚果风味</p><p>这是演示商品，可在商家后台编辑或下架。</p>', 'ON_SALE', 'APPROVED', 122
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM product WHERE name = '云南小粒咖啡豆 500g' AND deleted = 0);
INSERT INTO product_sku (product_id, specs, price, stock)
SELECT id, '{"规格":"500g"}', 79.00, 90 FROM product
WHERE name = '云南小粒咖啡豆 500g' AND deleted = 0
  AND NOT EXISTS (SELECT 1 FROM product_sku s WHERE s.product_id = product.id AND s.specs = '{"规格":"500g"}');

INSERT INTO product (store_id, category_id, name, subtitle, main_image, detail, status, audit_status, sales)
SELECT 2, 4, '有机燕麦片 1kg', '无糖添加 · 高膳食纤维', NULL,
       '<p>无糖添加 · 高膳食纤维</p><p>这是演示商品，可在商家后台编辑或下架。</p>', 'ON_SALE', 'APPROVED', 240
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM product WHERE name = '有机燕麦片 1kg' AND deleted = 0);
INSERT INTO product_sku (product_id, specs, price, stock)
SELECT id, '{"规格":"1kg"}', 45.00, 180 FROM product
WHERE name = '有机燕麦片 1kg' AND deleted = 0
  AND NOT EXISTS (SELECT 1 FROM product_sku s WHERE s.product_id = product.id AND s.specs = '{"规格":"1kg"}');

INSERT INTO product (store_id, category_id, name, subtitle, main_image, detail, status, audit_status, sales)
SELECT 2, 4, '原味山核桃仁 250g', '原味烘烤 · 独立小包', NULL,
       '<p>原味烘烤 · 独立小包</p><p>这是演示商品，可在商家后台编辑或下架。</p>', 'ON_SALE', 'APPROVED', 87
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM product WHERE name = '原味山核桃仁 250g' AND deleted = 0);
INSERT INTO product_sku (product_id, specs, price, stock)
SELECT id, '{"规格":"250g"}', 68.00, 110 FROM product
WHERE name = '原味山核桃仁 250g' AND deleted = 0
  AND NOT EXISTS (SELECT 1 FROM product_sku s WHERE s.product_id = product.id AND s.specs = '{"规格":"250g"}');

-- ---------------- 图书文娱（分类 5 / 店铺 1） ----------------
INSERT INTO product (store_id, category_id, name, subtitle, main_image, detail, status, audit_status, sales)
SELECT 1, 5, '钢笔礼盒装', '铱金笔尖 · 商务送礼', NULL,
       '<p>铱金笔尖 · 商务送礼</p><p>这是演示商品，可在商家后台编辑或下架。</p>', 'ON_SALE', 'APPROVED', 51
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM product WHERE name = '钢笔礼盒装' AND deleted = 0);
INSERT INTO product_sku (product_id, specs, price, stock)
SELECT id, '{"规格":"磨砂黑"}', 168.00, 50 FROM product
WHERE name = '钢笔礼盒装' AND deleted = 0
  AND NOT EXISTS (SELECT 1 FROM product_sku s WHERE s.product_id = product.id AND s.specs = '{"规格":"磨砂黑"}');

INSERT INTO product (store_id, category_id, name, subtitle, main_image, detail, status, audit_status, sales)
SELECT 1, 5, '精装笔记本 A5', '道林纸 · 平摊书写', NULL,
       '<p>道林纸 · 平摊书写</p><p>这是演示商品，可在商家后台编辑或下架。</p>', 'ON_SALE', 'APPROVED', 176
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM product WHERE name = '精装笔记本 A5' AND deleted = 0);
INSERT INTO product_sku (product_id, specs, price, stock)
SELECT id, '{"规格":"深蓝"}', 49.00, 160 FROM product
WHERE name = '精装笔记本 A5' AND deleted = 0
  AND NOT EXISTS (SELECT 1 FROM product_sku s WHERE s.product_id = product.id AND s.specs = '{"规格":"深蓝"}');

INSERT INTO product (store_id, category_id, name, subtitle, main_image, detail, status, audit_status, sales)
SELECT 1, 5, '城市街景拼装积木', '1200 颗粒 · 收藏级', NULL,
       '<p>1200 颗粒 · 收藏级</p><p>这是演示商品，可在商家后台编辑或下架。</p>', 'ON_SALE', 'APPROVED', 33
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM product WHERE name = '城市街景拼装积木' AND deleted = 0);
INSERT INTO product_sku (product_id, specs, price, stock)
SELECT id, '{"规格":"标准版"}', 399.00, 25 FROM product
WHERE name = '城市街景拼装积木' AND deleted = 0
  AND NOT EXISTS (SELECT 1 FROM product_sku s WHERE s.product_id = product.id AND s.specs = '{"规格":"标准版"}');

-- ---------------- 美妆个护（分类 6 / 店铺 2） ----------------
INSERT INTO product (store_id, category_id, name, subtitle, main_image, detail, status, audit_status, sales)
SELECT 2, 6, '氨基酸洁面乳 100g', '温和清洁 · 洗后不紧绷', NULL,
       '<p>温和清洁 · 洗后不紧绷</p><p>这是演示商品，可在商家后台编辑或下架。</p>', 'ON_SALE', 'APPROVED', 268
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM product WHERE name = '氨基酸洁面乳 100g' AND deleted = 0);
INSERT INTO product_sku (product_id, specs, price, stock)
SELECT id, '{"规格":"100g"}', 59.00, 190 FROM product
WHERE name = '氨基酸洁面乳 100g' AND deleted = 0
  AND NOT EXISTS (SELECT 1 FROM product_sku s WHERE s.product_id = product.id AND s.specs = '{"规格":"100g"}');

INSERT INTO product (store_id, category_id, name, subtitle, main_image, detail, status, audit_status, sales)
SELECT 2, 6, '神经酰胺保湿面霜 50g', '长效锁水 · 修护屏障', NULL,
       '<p>长效锁水 · 修护屏障</p><p>这是演示商品，可在商家后台编辑或下架。</p>', 'ON_SALE', 'APPROVED', 145
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM product WHERE name = '神经酰胺保湿面霜 50g' AND deleted = 0);
INSERT INTO product_sku (product_id, specs, price, stock)
SELECT id, '{"规格":"50g"}', 99.00, 130 FROM product
WHERE name = '神经酰胺保湿面霜 50g' AND deleted = 0
  AND NOT EXISTS (SELECT 1 FROM product_sku s WHERE s.product_id = product.id AND s.specs = '{"规格":"50g"}');

INSERT INTO product (store_id, category_id, name, subtitle, main_image, detail, status, audit_status, sales)
SELECT 2, 6, '烟酰胺香氛沐浴露 500ml', '持久留香 · 温和不假滑', NULL,
       '<p>持久留香 · 温和不假滑</p><p>这是演示商品，可在商家后台编辑或下架。</p>', 'ON_SALE', 'APPROVED', 201
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM product WHERE name = '烟酰胺香氛沐浴露 500ml' AND deleted = 0);
INSERT INTO product_sku (product_id, specs, price, stock)
SELECT id, '{"规格":"500ml"}', 69.00, 170 FROM product
WHERE name = '烟酰胺香氛沐浴露 500ml' AND deleted = 0
  AND NOT EXISTS (SELECT 1 FROM product_sku s WHERE s.product_id = product.id AND s.specs = '{"规格":"500ml"}');
