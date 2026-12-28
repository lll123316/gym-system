-- ============================================================
-- 健身房管理系统 · 全面升级迁移脚本（2026-12-26）
-- 可重复执行：建表 IF NOT EXISTS，加列/索引走存储过程判断
-- 执行：mysql --default-character-set=utf8mb4 -u用户名 -p ktv < sql/migrate_20261226_upgrade.sql
-- ============================================================
USE ktv;
SET NAMES utf8mb4;

DROP PROCEDURE IF EXISTS gym_add_col;
DROP PROCEDURE IF EXISTS gym_add_idx;

DELIMITER //
CREATE PROCEDURE gym_add_col(IN tbl VARCHAR(64), IN col VARCHAR(64), IN ddl VARCHAR(512))
BEGIN
  IF NOT EXISTS (SELECT 1 FROM information_schema.columns
                 WHERE BINARY table_schema = BINARY DATABASE() AND BINARY table_name = BINARY tbl AND BINARY column_name = BINARY col) THEN
    SET @s = CONCAT('ALTER TABLE `', tbl, '` ADD COLUMN ', ddl);
    PREPARE st FROM @s; EXECUTE st; DEALLOCATE PREPARE st;
  END IF;
END //
CREATE PROCEDURE gym_add_idx(IN tbl VARCHAR(64), IN idx VARCHAR(64), IN ddl VARCHAR(512))
BEGIN
  IF NOT EXISTS (SELECT 1 FROM information_schema.statistics
                 WHERE BINARY table_schema = BINARY DATABASE() AND BINARY table_name = BINARY tbl AND BINARY index_name = BINARY idx) THEN
    SET @s = CONCAT('ALTER TABLE `', tbl, '` ADD ', ddl);
    PREPARE st FROM @s; EXECUTE st; DEALLOCATE PREPARE st;
  END IF;
END //
DELIMITER ;

-- ---------- 1. 会员扩展字段 ----------
CALL gym_add_col('member', 'gender',   "gender VARCHAR(10) DEFAULT '' COMMENT '性别'");
CALL gym_add_col('member', 'birthday', "birthday DATE DEFAULT NULL COMMENT '生日'");
CALL gym_add_col('member', 'source',   "source VARCHAR(30) DEFAULT '' COMMENT '来源渠道'");

-- ---------- 2. 商品：成本 / 库存 / 预警 ----------
CALL gym_add_col('product', 'cost_price',  "cost_price DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '成本价'");
CALL gym_add_col('product', 'stock',       "stock INT NOT NULL DEFAULT 0 COMMENT '库存'");
CALL gym_add_col('product', 'stock_warn',  "stock_warn INT NOT NULL DEFAULT 10 COMMENT '库存预警值'");

-- ---------- 3. 订单：卡关联 / 优惠 / 退款 ----------
CALL gym_add_col('sale_order', 'card_id',         "card_id INT DEFAULT NULL COMMENT '关联会员卡实例ID'");
CALL gym_add_col('sale_order', 'discount_amount', "discount_amount DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '优惠金额'");
CALL gym_add_col('sale_order', 'coupon_code',     "coupon_code VARCHAR(30) NOT NULL DEFAULT '' COMMENT '优惠券码'");
CALL gym_add_col('sale_order', 'coupon_name',     "coupon_name VARCHAR(100) NOT NULL DEFAULT '' COMMENT '优惠券名称'");
CALL gym_add_col('sale_order', 'refund_amount',   "refund_amount DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '退款金额'");
CALL gym_add_col('sale_order', 'refund_reason',   "refund_reason VARCHAR(255) NOT NULL DEFAULT '' COMMENT '退款原因'");
CALL gym_add_col('sale_order', 'refund_operator', "refund_operator VARCHAR(50) NOT NULL DEFAULT '' COMMENT '退款操作人'");
CALL gym_add_col('sale_order', 'refund_time',     "refund_time DATETIME DEFAULT NULL COMMENT '退款时间'");

-- ---------- 4. 课程容量 / 入场记录关联卡 ----------
CALL gym_add_col('course_booking', 'capacity', "capacity INT NOT NULL DEFAULT 0 COMMENT '场次人数上限（0不限）'");
CALL gym_add_col('check_in_record', 'card_id', "card_id INT DEFAULT NULL COMMENT '本次核销使用的会员卡ID'");

-- ---------- 5. 账号 / 排班关联员工主档 ----------
CALL gym_add_col('sys_user', 'staff_id', "staff_id INT DEFAULT NULL COMMENT '关联员工ID'");
CALL gym_add_col('work_shift', 'staff_id', "staff_id INT DEFAULT NULL COMMENT '关联员工ID'");

-- ---------- 6. 金额字段统一 DECIMAL(10,2) ----------
ALTER TABLE product MODIFY price DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '单价';
ALTER TABLE card_package MODIFY price DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '套餐价格';
ALTER TABLE sale_order MODIFY total_amount DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '订单金额';
ALTER TABLE sale_order_item MODIFY price DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '单价',
    MODIFY subtotal DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '小计';
ALTER TABLE course_booking MODIFY amount DECIMAL(10,2) DEFAULT 0 COMMENT '课程费用';
ALTER TABLE check_in_record MODIFY amount DECIMAL(10,2) DEFAULT 0 COMMENT '本次金额';

-- ---------- 7. 新表 ----------
CREATE TABLE IF NOT EXISTS staff (
    id INT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(50) NOT NULL COMMENT '姓名',
    position VARCHAR(20) NOT NULL DEFAULT '教练' COMMENT '岗位（教练/会籍/前台/店长/保洁）',
    phone VARCHAR(20) DEFAULT '' COMMENT '电话',
    status TINYINT NOT NULL DEFAULT 1 COMMENT '状态（1在职 0离职）',
    user_id INT DEFAULT NULL COMMENT '关联登录账号ID',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uniq_staff_name_pos (name, position)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='员工主档';

CREATE TABLE IF NOT EXISTS member_card (
    id INT AUTO_INCREMENT PRIMARY KEY,
    member_id INT NOT NULL COMMENT '会员ID',
    card_type VARCHAR(20) NOT NULL DEFAULT '' COMMENT '卡类型（月卡/季卡/年卡/次卡/私教课包/储值卡）',
    package_id INT DEFAULT NULL COMMENT '购买套餐ID',
    package_name VARCHAR(100) DEFAULT '' COMMENT '套餐名称',
    total_times INT NOT NULL DEFAULT 0 COMMENT '总次数（0不限/储值卡不适用）',
    remaining_times INT NOT NULL DEFAULT 0 COMMENT '剩余次数',
    balance DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '储值余额',
    start_date DATE DEFAULT NULL COMMENT '生效日期',
    expire_date DATE DEFAULT NULL COMMENT '到期日期（NULL长期有效）',
    status VARCHAR(20) NOT NULL DEFAULT '生效' COMMENT '状态（生效/冻结/已过期/已退）',
    source_order_id INT DEFAULT NULL COMMENT '来源订单ID',
    freeze_date DATE DEFAULT NULL COMMENT '最近冻结日期',
    created_days INT NOT NULL DEFAULT 0 COMMENT '办卡时有效期天数（停卡顺延参考）',
    remark VARCHAR(255) DEFAULT '' COMMENT '备注',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    KEY idx_card_member (member_id),
    KEY idx_card_status (status, expire_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='会员卡实例（支持一人多卡）';

CREATE TABLE IF NOT EXISTS card_flow (
    id INT AUTO_INCREMENT PRIMARY KEY,
    card_id INT DEFAULT NULL COMMENT '会员卡ID',
    member_id INT DEFAULT NULL COMMENT '会员ID',
    flow_type VARCHAR(20) NOT NULL COMMENT '类型（办卡/续费/充值/赠送/入场扣次/课程扣次/消费/退款/冻结/恢复/转卡）',
    amount DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '金额变动',
    times_delta INT NOT NULL DEFAULT 0 COMMENT '次数变动',
    balance_after DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '变动后余额',
    times_after INT NOT NULL DEFAULT 0 COMMENT '变动后剩余次数',
    ref_order_id INT DEFAULT NULL COMMENT '关联订单ID',
    operator VARCHAR(50) DEFAULT '' COMMENT '操作人',
    remark VARCHAR(255) DEFAULT '' COMMENT '备注',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    KEY idx_flow_member (member_id, create_time),
    KEY idx_flow_card (card_id, create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='会员卡流水';

CREATE TABLE IF NOT EXISTS oper_log (
    id INT AUTO_INCREMENT PRIMARY KEY,
    operator VARCHAR(50) DEFAULT '' COMMENT '操作人',
    role VARCHAR(20) DEFAULT '' COMMENT '角色',
    module VARCHAR(30) DEFAULT '' COMMENT '模块',
    action VARCHAR(30) DEFAULT '' COMMENT '动作',
    target VARCHAR(100) DEFAULT '' COMMENT '操作对象',
    detail VARCHAR(500) DEFAULT '' COMMENT '详情',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    KEY idx_log_time (create_time),
    KEY idx_log_module (module)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='操作日志';

CREATE TABLE IF NOT EXISTS crm_lead (
    id INT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(50) NOT NULL COMMENT '姓名',
    phone VARCHAR(20) DEFAULT '' COMMENT '电话',
    gender VARCHAR(10) DEFAULT '' COMMENT '性别',
    source VARCHAR(30) DEFAULT '' COMMENT '来源渠道',
    intention VARCHAR(100) DEFAULT '' COMMENT '意向（想练什么/意向卡种）',
    status VARCHAR(20) NOT NULL DEFAULT '新线索' COMMENT '状态（新线索/已联系/已到店/体验中/已成交/已流失）',
    owner VARCHAR(50) DEFAULT '' COMMENT '归属会籍',
    next_follow_time DATETIME DEFAULT NULL COMMENT '下次跟进时间',
    remark VARCHAR(255) DEFAULT '' COMMENT '备注',
    member_id INT DEFAULT NULL COMMENT '转会员后的会员ID',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    KEY idx_lead_status (status),
    KEY idx_lead_follow (next_follow_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='会籍线索';

CREATE TABLE IF NOT EXISTS crm_follow (
    id INT AUTO_INCREMENT PRIMARY KEY,
    lead_id INT DEFAULT NULL COMMENT '线索ID',
    member_id INT DEFAULT NULL COMMENT '会员ID',
    content VARCHAR(500) NOT NULL COMMENT '跟进内容',
    next_time DATETIME DEFAULT NULL COMMENT '下次跟进时间',
    operator VARCHAR(50) DEFAULT '' COMMENT '跟进人',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    KEY idx_follow_lead (lead_id),
    KEY idx_follow_member (member_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='跟进记录';

CREATE TABLE IF NOT EXISTS member_measure (
    id INT AUTO_INCREMENT PRIMARY KEY,
    member_id INT NOT NULL COMMENT '会员ID',
    measure_date DATE NOT NULL COMMENT '测量日期',
    weight DECIMAL(5,1) DEFAULT NULL COMMENT '体重kg',
    body_fat DECIMAL(4,1) DEFAULT NULL COMMENT '体脂率%',
    height INT DEFAULT NULL COMMENT '身高cm',
    waist DECIMAL(5,1) DEFAULT NULL COMMENT '腰围cm',
    chest DECIMAL(5,1) DEFAULT NULL COMMENT '胸围cm',
    hip DECIMAL(5,1) DEFAULT NULL COMMENT '臀围cm',
    arm DECIMAL(5,1) DEFAULT NULL COMMENT '臂围cm',
    remark VARCHAR(255) DEFAULT '' COMMENT '备注',
    coach VARCHAR(50) DEFAULT '' COMMENT '记录教练',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    KEY idx_measure_member (member_id, measure_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='体测记录';

CREATE TABLE IF NOT EXISTS coupon (
    id INT AUTO_INCREMENT PRIMARY KEY,
    code VARCHAR(30) NOT NULL COMMENT '券码',
    name VARCHAR(100) DEFAULT '' COMMENT '券名称',
    type VARCHAR(10) NOT NULL DEFAULT '满减' COMMENT '类型（满减/折扣）',
    value DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '满减金额或折扣（8.5=8.5折）',
    min_amount DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '最低消费',
    valid_from DATE DEFAULT NULL COMMENT '生效日期',
    valid_to DATE DEFAULT NULL COMMENT '失效日期',
    total_qty INT NOT NULL DEFAULT 100 COMMENT '发放数量',
    used_qty INT NOT NULL DEFAULT 0 COMMENT '已使用',
    status TINYINT NOT NULL DEFAULT 1 COMMENT '状态（1启用 0停用）',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uniq_coupon_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='优惠券';

CREATE TABLE IF NOT EXISTS stock_record (
    id INT AUTO_INCREMENT PRIMARY KEY,
    product_id INT NOT NULL COMMENT '商品ID',
    product_name VARCHAR(100) DEFAULT '' COMMENT '商品名称',
    type VARCHAR(20) NOT NULL COMMENT '类型（入库/出库/盘点/报损/销售/退款回库）',
    change_qty INT NOT NULL DEFAULT 0 COMMENT '库存变动（正入负出）',
    stock_after INT NOT NULL DEFAULT 0 COMMENT '变动后库存',
    operator VARCHAR(50) DEFAULT '' COMMENT '操作人',
    remark VARCHAR(255) DEFAULT '' COMMENT '备注',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    KEY idx_stock_product (product_id, create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='库存流水';

CREATE TABLE IF NOT EXISTS shift_handover (
    id INT AUTO_INCREMENT PRIMARY KEY,
    operator VARCHAR(50) DEFAULT '' COMMENT '交班人',
    start_time DATETIME NOT NULL COMMENT '班次开始',
    end_time DATETIME NOT NULL COMMENT '交班时间',
    order_count INT NOT NULL DEFAULT 0 COMMENT '订单数',
    total_amount DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '收款合计',
    refund_count INT NOT NULL DEFAULT 0 COMMENT '退款笔数',
    refund_amount DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '退款合计',
    net_amount DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '实收合计（收款-退款）',
    cash_amount DECIMAL(10,2) NOT NULL DEFAULT 0,
    wechat_amount DECIMAL(10,2) NOT NULL DEFAULT 0,
    alipay_amount DECIMAL(10,2) NOT NULL DEFAULT 0,
    bank_amount DECIMAL(10,2) NOT NULL DEFAULT 0,
    balance_amount DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '储值余额收款',
    detail VARCHAR(1000) DEFAULT '' COMMENT '分业务类型明细（JSON文本）',
    remark VARCHAR(255) DEFAULT '' COMMENT '备注',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    KEY idx_handover_time (create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='交班日结';

-- ---------- 8. 索引 ----------
CALL gym_add_idx('member', 'uniq_member_no', 'UNIQUE KEY uniq_member_no (member_no)');
CALL gym_add_idx('member', 'idx_member_name', 'INDEX idx_member_name (name)');
CALL gym_add_idx('member', 'idx_member_phone', 'INDEX idx_member_phone (phone)');
CALL gym_add_idx('sale_order', 'idx_order_member_time', 'INDEX idx_order_member_time (member_id, create_time)');
CALL gym_add_idx('sale_order', 'idx_order_time', 'INDEX idx_order_time (create_time)');
CALL gym_add_idx('sale_order', 'idx_order_staff', 'INDEX idx_order_staff (staff_name)');
CALL gym_add_idx('check_in_record', 'idx_checkin_member_time', 'INDEX idx_checkin_member_time (member_id, check_in_time)');
CALL gym_add_idx('check_in_record', 'idx_checkin_out', 'INDEX idx_checkin_out (check_out_time)');
CALL gym_add_idx('course_booking', 'idx_booking_date_time', 'INDEX idx_booking_date_time (booking_date, start_time)');
CALL gym_add_idx('product', 'idx_product_status', 'INDEX idx_product_status (status)');

-- ---------- 9. 历史数据迁移：会员单卡 → 会员卡实例 ----------
INSERT INTO member_card (member_id, card_type, package_id, package_name, total_times, remaining_times, balance, start_date, expire_date, status, created_days, create_time)
SELECT m.id, m.card_type,
       (SELECT p.id FROM card_package p WHERE p.card_type = m.card_type
          AND (CASE WHEN m.card_type IN ('次卡','私教课包') THEN p.times = m.remaining_times ELSE p.times = 0 END)
        ORDER BY p.status DESC, p.id LIMIT 1),
       COALESCE((SELECT p.name FROM card_package p WHERE p.card_type = m.card_type
          AND (CASE WHEN m.card_type IN ('次卡','私教课包') THEN p.times = m.remaining_times ELSE p.times = 0 END)
        ORDER BY p.status DESC, p.id LIMIT 1), m.card_type),
       CASE WHEN m.card_type IN ('次卡','私教课包') THEN GREATEST(m.remaining_times, 0) ELSE 0 END,
       CASE WHEN m.card_type IN ('次卡','私教课包') THEN GREATEST(m.remaining_times, 0) ELSE 0 END,
       0,
       DATE(m.create_time),
       CASE WHEN m.expire_date REGEXP '^[0-9]{4}-[0-9]{1,2}-[0-9]{1,2}$' THEN STR_TO_DATE(m.expire_date, '%Y-%m-%d') ELSE NULL END,
       CASE WHEN m.expire_date REGEXP '^[0-9]{4}-[0-9]{1,2}-[0-9]{1,2}$' AND STR_TO_DATE(m.expire_date, '%Y-%m-%d') < CURDATE()
            THEN '已过期' ELSE '生效' END,
       30,
       m.create_time
FROM member m
WHERE m.card_type <> ''
  AND NOT EXISTS (SELECT 1 FROM member_card c WHERE c.member_id = m.id);

-- ---------- 10. 历史数据迁移：员工主档 ----------
INSERT INTO staff (name, position, status)
SELECT ws.staff_name, ws.position, 1 FROM (
    SELECT staff_name, MAX(position) AS position FROM work_shift
    WHERE staff_name <> '' GROUP BY staff_name
) ws
WHERE NOT EXISTS (SELECT 1 FROM staff s WHERE s.name = ws.staff_name);

UPDATE work_shift ws JOIN staff s ON s.name = ws.staff_name AND s.position = ws.position
SET ws.staff_id = s.id WHERE ws.staff_id IS NULL;

-- ---------- 11. 商品默认库存 / 成本（仅首次初始化） ----------
UPDATE product SET stock = 100 WHERE stock = 0;
UPDATE product SET cost_price = ROUND(price * 0.4, 2) WHERE cost_price = 0;

-- ---------- 12. 演示优惠券 ----------
INSERT IGNORE INTO coupon (code, name, type, value, min_amount, valid_from, valid_to, total_qty, used_qty, status) VALUES
('NEW50',  '新客满200减50', '满减', 50, 200, '2026-01-01', '2027-12-31', 200, 0, 1),
('VIP88',  '会员8.8折券',   '折扣', 8.8, 50, '2026-01-01', '2027-12-31', 100, 0, 1),
('SAVE20', '满100减20',     '满减', 20, 100, '2026-01-01', '2027-12-31', 300, 0, 1);

-- ---------- 13. 演示线索（仅在表为空时插入） ----------
INSERT INTO crm_lead (name, phone, gender, source, intention, status, owner, next_follow_time, remark)
SELECT * FROM (
    SELECT '林晓彤' AS name, '13800009001' AS phone, '女' AS gender, '美团' AS source, '减脂，想了解年卡' AS intention, '新线索' AS status, '诸葛亮' AS owner, DATE_ADD(NOW(), INTERVAL 1 DAY) AS next_follow_time, '' AS remark
    UNION ALL SELECT '周子轩', '13800009002', '男', '抖音', '增肌私教课', '已联系', '诸葛亮', DATE_ADD(NOW(), INTERVAL -1 DAY), '已加微信'
    UNION ALL SELECT '吴雨桐', '13800009003', '女', '转介绍', '瑜伽团课', '已到店', '关羽', DATE_ADD(NOW(), INTERVAL 2 DAY), '体验课待预约'
    UNION ALL SELECT '郑浩然', '13800009004', '男', '门店路过', '拳击课', '体验中', '关羽', NULL, ''
    UNION ALL SELECT '何思思', '13800009005', '女', '线上', '月卡', '新线索', '诸葛亮', DATE_ADD(NOW(), INTERVAL 3 DAY), ''
) t
WHERE NOT EXISTS (SELECT 1 FROM crm_lead LIMIT 1);

DROP PROCEDURE IF EXISTS gym_add_col;
DROP PROCEDURE IF EXISTS gym_add_idx;

-- ---------- 14. 核验 ----------
SELECT 'member_card' AS tbl, COUNT(*) AS rows FROM member_card
UNION ALL SELECT 'staff', COUNT(*) FROM staff
UNION ALL SELECT 'coupon', COUNT(*) FROM coupon
UNION ALL SELECT 'crm_lead', COUNT(*) FROM crm_lead
UNION ALL SELECT 'product_stock', COUNT(*) FROM product WHERE stock > 0;
