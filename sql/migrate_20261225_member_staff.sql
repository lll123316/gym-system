-- ============================================================
-- 迁移：会员关联教练 / 会籍（教练姓名 + 会籍姓名，均可为空）
-- 适用：MySQL 5.7+（库名以 db.properties 为准，本机为 ktv）
-- 特点：可重复执行，已存在列会自动跳过
-- 执行方式：
--   mysql -u 用户名 -p ktv < sql/migrate_20261225_member_staff.sql
--   或在 Navicat 中打开 ktv 库后整段运行
-- ============================================================

-- 1. 新增 coach_name 列（教练姓名，可空）
SET @col_exists = (
  SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE()
    AND TABLE_NAME = 'member'
    AND COLUMN_NAME = 'coach_name'
);
SET @ddl = IF(@col_exists = 0,
  'ALTER TABLE member ADD COLUMN coach_name VARCHAR(50) NOT NULL DEFAULT '''' COMMENT ''教练姓名（可不填）'' AFTER remaining_times',
  'SELECT ''[跳过] member.coach_name 列已存在'' AS info');
PREPARE s FROM @ddl; EXECUTE s; DEALLOCATE PREPARE s;

-- 2. 新增 consultant_name 列（会籍姓名，可空）
SET @col_exists = (
  SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE()
    AND TABLE_NAME = 'member'
    AND COLUMN_NAME = 'consultant_name'
);
SET @ddl = IF(@col_exists = 0,
  'ALTER TABLE member ADD COLUMN consultant_name VARCHAR(50) NOT NULL DEFAULT '''' COMMENT ''会籍姓名（可不填）'' AFTER coach_name',
  'SELECT ''[跳过] member.consultant_name 列已存在'' AS info');
PREPARE s FROM @ddl; EXECUTE s; DEALLOCATE PREPARE s;
