-- ============================================================
-- 迁移：办卡订单关联教练 / 会籍（员工姓名 + 岗位）
-- 适用：MySQL 5.7+（库名以 db.properties 为准，本机为 ktv）
-- 特点：可重复执行，已存在列会自动跳过
-- 执行方式：
--   mysql -u 用户名 -p ktv < sql/migrate_20261225_order_staff.sql
--   或在 Navicat 中打开 ktv 库后整段运行
-- ============================================================

-- 1. 新增 staff_name 列（教练 / 会籍姓名，仅当不存在时执行）
SET @col_exists = (
  SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE()
    AND TABLE_NAME = 'sale_order'
    AND COLUMN_NAME = 'staff_name'
);
SET @ddl = IF(@col_exists = 0,
  'ALTER TABLE sale_order ADD COLUMN staff_name VARCHAR(50) NOT NULL DEFAULT '''' COMMENT ''教练/会籍姓名（办卡订单）'' AFTER operator',
  'SELECT ''[跳过] sale_order.staff_name 列已存在'' AS info');
PREPARE s FROM @ddl; EXECUTE s; DEALLOCATE PREPARE s;

-- 2. 新增 staff_position 列（教练 / 会籍岗位，仅当不存在时执行）
SET @col_exists = (
  SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE()
    AND TABLE_NAME = 'sale_order'
    AND COLUMN_NAME = 'staff_position'
);
SET @ddl = IF(@col_exists = 0,
  'ALTER TABLE sale_order ADD COLUMN staff_position VARCHAR(20) NOT NULL DEFAULT '''' COMMENT ''教练/会籍岗位（教练/会籍）'' AFTER staff_name',
  'SELECT ''[跳过] sale_order.staff_position 列已存在'' AS info');
PREPARE s FROM @ddl; EXECUTE s; DEALLOCATE PREPARE s;

-- 3. 核验：办卡订单数 / 已关联教练或会籍的办卡订单数
SELECT COUNT(*) AS card_orders,
       SUM(staff_name <> '') AS with_staff
FROM sale_order
WHERE order_type = '办卡';
