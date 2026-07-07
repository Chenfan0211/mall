-- 增加测试商品：按 +10,000,000 偏移克隆整条商品链（商品→SKU→团期→发布SKU→展示项），
-- 名称加“臻选·”前缀、价格/销量微调、销售窗口顺延 60 天，保证列表/详情/加购均可用。
-- 应用时务必带 --default-character-set=utf8mb4（含中文）。

-- 商品
INSERT INTO prd_product
  (id, product_no, product_name, front_category_id, stat_category_id, supplier_id, main_image_url, image_json, audit_status, sale_status, city_id, create_account_id, create_time, update_time, is_deleted, origin_place)
SELECT id + 10000000, CONCAT(product_no, '_C'), CONCAT('臻选·', product_name), front_category_id, stat_category_id, supplier_id, main_image_url, image_json, audit_status, sale_status, city_id, create_account_id, NOW(), NOW(), 0, origin_place
FROM prd_product WHERE is_deleted = 0;

-- SKU
INSERT INTO prd_sku
  (id, sku_no, product_id, sku_name, barcode, sale_spec_text, base_unit, supplier_id, weight_gram, status, create_time, update_time, is_deleted)
SELECT id + 10000000, CONCAT(sku_no, '_C'), product_id + 10000000, sku_name, CONCAT('C', id + 10000000), sale_spec_text, base_unit, supplier_id, weight_gram, status, NOW(), NOW(), 0
FROM prd_sku WHERE is_deleted = 0;

-- 团期
INSERT INTO sale_publish_period
  (id, period_no, period_name, region_id, city_id, warehouse_id, sale_start_time, sale_end_time, actual_cutoff_time, delivery_date, stock_mode, status, publish_account_id, publish_time, create_time, update_time, is_deleted)
SELECT id + 10000000, CONCAT(period_no, '_C'), CONCAT(period_name, '·加场'), region_id, city_id, warehouse_id, NOW(), DATE_ADD(NOW(), INTERVAL 60 DAY), DATE_ADD(NOW(), INTERVAL 60 DAY), DATE_ADD(CURDATE(), INTERVAL 1 DAY), stock_mode, status, publish_account_id, NOW(), NOW(), NOW(), 0
FROM sale_publish_period WHERE is_deleted = 0;

-- 发布SKU
INSERT INTO sale_publish_sku
  (id, period_id, product_id, sku_id, supplier_id, sale_price, purchase_price, limit_qty, min_buy_qty, planned_stock_qty, sold_qty, locked_qty, production_date, shelf_life_days, status, create_time, update_time, is_deleted)
SELECT id + 10000000, period_id + 10000000, product_id + 10000000, sku_id + 10000000, supplier_id, ROUND(sale_price * 0.95, 2), purchase_price, limit_qty, min_buy_qty, planned_stock_qty, FLOOR(sold_qty * 0.6), 0, production_date, shelf_life_days, status, NOW(), NOW(), 0
FROM sale_publish_sku WHERE is_deleted = 0;

-- 团期发布商品展示项
INSERT INTO sale_publish_product_item
  (id, period_id, publish_sku_id, city_id, station_id, product_id, sku_id, supplier_id, product_name, sku_name, front_category_id, root_category_id, main_image_url, image_json, sale_price, market_price, min_sale_price, max_sale_price, planned_stock_qty, sold_qty, locked_qty, available_qty, sku_count, available_sku_count, representative_flag, delivery_date, sale_start_time, sale_end_time, actual_cutoff_time, sort_no, status, create_time, update_time, is_deleted)
SELECT id + 10000000, period_id + 10000000, publish_sku_id + 10000000, city_id, station_id, product_id + 10000000, sku_id + 10000000, supplier_id, CONCAT('臻选·', product_name), sku_name, front_category_id, root_category_id, main_image_url, image_json, ROUND(sale_price * 0.95, 2), ROUND(market_price * 0.95, 2), ROUND(min_sale_price * 0.95, 2), ROUND(max_sale_price * 0.95, 2), planned_stock_qty, FLOOR(sold_qty * 0.6), 0, GREATEST(available_qty, 50), sku_count, available_sku_count, representative_flag, DATE_ADD(CURDATE(), INTERVAL 1 DAY), NOW(), DATE_ADD(NOW(), INTERVAL 60 DAY), DATE_ADD(NOW(), INTERVAL 60 DAY), sort_no, status, NOW(), NOW(), 0
FROM sale_publish_product_item WHERE is_deleted = 0;
