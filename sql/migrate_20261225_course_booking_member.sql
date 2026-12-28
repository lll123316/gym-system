-- ============================================================
-- 迁移：课程排期关联会员ID（解决同名会员核销扣错次数的问题）
-- 适用：MySQL 5.7+（库名以 db.properties 为准，本机为 ktv）
-- 特点：可重复执行，已存在列/索引会自动跳过
-- 执行方式：
--   mysql -u 用户名 -p ktv < sql/migrate_20261225_course_booking_member.sql
--   或在 Navicat 中打开 ktv 库后整段运行
-- ============================================================

-- 1. 新增 member_id 列（仅当不存在时执行）
SET @col_exists = (
  SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE()
    AND TABLE_NAME = 'course_booking'
    AND COLUMN_NAME = 'member_id'
);
SET @ddl = IF(@col_exists = 0,
  'ALTER TABLE course_booking ADD COLUMN member_id INT DEFAULT NULL COMMENT ''预约会员ID（关联member.id，未建档为空）'' AFTER member_name',
  'SELECT ''[跳过] course_booking.member_id 列已存在'' AS info');
PREPARE s FROM @ddl; EXECUTE s; DEALLOCATE PREPARE s;

-- 2. 新增索引（仅当不存在时执行）
SET @idx_exists = (
  SELECT COUNT(*) FROM information_schema.STATISTICS
  WHERE TABLE_SCHEMA = DATABASE()
    AND TABLE_NAME = 'course_booking'
    AND INDEX_NAME = 'idx_booking_member'
);
SET @ddl = IF(@idx_exists = 0,
  'ALTER TABLE course_booking ADD INDEX idx_booking_member (member_id, booking_date)',
  'SELECT ''[跳过] 索引 idx_booking_member 已存在'' AS info');
PREPARE s FROM @ddl; EXECUTE s; DEALLOCATE PREPARE s;

-- 3. 回填历史排课记录的 member_id
--    仅当该姓名在会员表中「唯一」时才关联，同名多人的保持 NULL
--    （核销时系统会提示“存在同名会员，请重新选择”，避免张冠李戴）
UPDATE course_booking b
JOIN (
  SELECT name, MIN(id) AS mid
  FROM member
  GROUP BY name
  HAVING COUNT(*) = 1
) u ON u.name = b.member_name
SET b.member_id = u.mid
WHERE b.member_id IS NULL
  AND b.member_name IS NOT NULL
  AND TRIM(b.member_name) <> '';

-- 4. 核验：total=排课总数，linked=已关联会员数，unlinked=未关联的实名记录数
SELECT COUNT(*) AS total,
       SUM(member_id IS NOT NULL) AS linked,
       SUM(member_id IS NULL AND TRIM(member_name) <> '') AS unlinked
FROM course_booking;
