-- 原价(划线价) marketPrice：为团期发布商品展示表新增市场价字段并回填。
-- 幂等：列若已存在可忽略首条报错。
ALTER TABLE sale_publish_product_item
  ADD COLUMN market_price DECIMAL(16,4) DEFAULT NULL COMMENT '市场价/原价(划线价)' AFTER sale_price;

UPDATE sale_publish_product_item
  SET market_price = ROUND(sale_price * 1.25, 2)
  WHERE market_price IS NULL;
