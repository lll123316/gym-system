CREATE DATABASE IF NOT EXISTS `ktv` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
USE `ktv`;

-- 关闭外键检查，保证重复执行脚本时 DROP 表不受外键约束影响（结尾会重新打开）
SET FOREIGN_KEY_CHECKS = 0;

-- ----------------------------
-- 系统用户表（登录账号）
-- ----------------------------
CREATE TABLE sys_user (
    id INT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(50) NOT NULL UNIQUE COMMENT '登录账号',
    password VARCHAR(100) NOT NULL COMMENT '登录密码',
    real_name VARCHAR(50) DEFAULT '' COMMENT '真实姓名',
    role VARCHAR(20) DEFAULT 'staff' COMMENT '角色（admin/staff）',
    status TINYINT DEFAULT 1 COMMENT '状态（1启用 0停用）',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统用户表';

INSERT INTO sys_user (username, password, real_name, role) VALUES
('admin', '123456', '系统管理员', 'admin'),
('front', '123456', '前台小龙女', 'staff');

-- ----------------------------
-- 会员表（remaining_times：次卡/私教课包剩余次数）
-- ----------------------------
CREATE TABLE member (
    id INT AUTO_INCREMENT PRIMARY KEY,
    member_no VARCHAR(50) NOT NULL COMMENT '会员编号',
    name VARCHAR(50) NOT NULL COMMENT '会员姓名',
    phone VARCHAR(20) DEFAULT '' COMMENT '联系电话',
    card_type VARCHAR(20) DEFAULT '' COMMENT '持卡类型（次卡/月卡/季卡/年卡/私教课包）',
    expire_date VARCHAR(20) DEFAULT '' COMMENT '卡到期日期',
    remaining_times INT DEFAULT 0 COMMENT '剩余次数（次卡/私教课包）',
    coach_name VARCHAR(50) DEFAULT '' COMMENT '教练姓名（可不填）',
    consultant_name VARCHAR(50) DEFAULT '' COMMENT '会籍姓名（可不填）',
    remark VARCHAR(255) DEFAULT '' COMMENT '备注',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='会员表';

INSERT INTO member (member_no, name, phone, card_type, expire_date, remaining_times, remark) VALUES
('M0001', '张伟', '13800000001', '年卡', '2027-06-30', 0, '老会员'),
('M0002', '李娜', '13800000002', '月卡', '2027-01-05', 0, ''),
('M0003', '王强', '13800000003', '私教课包', '2027-03-01', 8, '私教课包剩余8节'),
('M0004', '赵敏', '13800000004', '次卡', '2027-02-01', 6, '10次卡剩余6次'),
('M0005', '陈晨', '13800000005', '月卡', '2026-12-31', 0, '当月有效'),
('M0006', '刘洋', '13800000006', '次卡', '2025-12-31', 0, '过期/次数用完演示'),
('M0007', '周杰', '13800000007', '', '', 0, '未办卡');

-- ----------------------------
-- 商品表（hot：是否高频快消商品，前台快捷区优先展示）
-- ----------------------------
CREATE TABLE product (
    id INT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL COMMENT '商品名称',
    price DOUBLE NOT NULL DEFAULT 0 COMMENT '单价',
    unit VARCHAR(10) DEFAULT '件' COMMENT '单位（瓶/罐/条/件）',
    category VARCHAR(20) DEFAULT '饮料' COMMENT '分类（饮料/咖啡/补剂/用品）',
    hot TINYINT DEFAULT 0 COMMENT '是否高频商品（1是 0否）',
    status TINYINT DEFAULT 1 COMMENT '状态（1上架 0下架）'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='商品表';

INSERT INTO product (name, price, unit, category, hot) VALUES
('矿泉水', 3, '瓶', '饮料', 1), ('运动饮料', 8, '瓶', '饮料', 1), ('无糖气泡水', 6, '罐', '饮料', 1),
('美式咖啡', 15, '杯', '咖啡', 0), ('拿铁', 20, '杯', '咖啡', 0), ('卡布奇诺', 20, '杯', '咖啡', 0),
('冷萃咖啡', 22, '杯', '咖啡', 0), ('浓缩咖啡', 12, '杯', '咖啡', 0),
('蛋白粉（单次份）', 25, '份', '补剂', 1), ('肌酸（单次份）', 20, '份', '补剂', 0), ('能量棒', 12, '条', '补剂', 1),
('运动毛巾', 15, '条', '用品', 1), ('防滑手套', 35, '副', '用品', 1), ('瑜伽垫租赁', 10, '次', '用品', 0);

-- ----------------------------
-- 会员卡套餐表（times：次卡/私教课包含的次数，0表示按有效期不限次）
-- ----------------------------
CREATE TABLE card_package (
    id INT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL COMMENT '套餐名称（如：畅练月卡、尊享年卡）',
    card_type VARCHAR(20) DEFAULT '' COMMENT '卡类别（次卡/月卡/季卡/年卡/私教课包）',
    price DOUBLE NOT NULL DEFAULT 0 COMMENT '套餐价格',
    valid_days INT DEFAULT 30 COMMENT '有效天数',
    times INT DEFAULT 0 COMMENT '包含次数（次卡/私教课包，0为不限次）',
    suitable_crowd VARCHAR(50) DEFAULT '' COMMENT '适用人群',
    description VARCHAR(255) DEFAULT '' COMMENT '套餐简介',
    status TINYINT DEFAULT 1 COMMENT '状态（1上架 0下架）'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='会员卡套餐表';

INSERT INTO card_package (name, card_type, price, valid_days, times, suitable_crowd, description) VALUES
('单次体验卡', '次卡', 39, 1, 1, '新客体验', '单次入场，公共区域通用'),
('畅练月卡', '月卡', 299, 30, 0, '健身爱好者', '30天内不限次入场'),
('进阶季卡', '季卡', 799, 90, 0, '规律训练者', '90天内不限次入场，赠体测1次'),
('尊享年卡', '年卡', 2399, 365, 0, '长期会员', '全年不限次入场，赠私教体验课2节'),
('私教课包（10节）', '私教课包', 3000, 180, 10, '塑形/增肌', '一对一私教课10节，180天内有效'),
('10次卡', '次卡', 599, 180, 10, '高频训练者', '10次入场，180天内有效');

-- ----------------------------
-- 套餐明细表（套餐包含的赠品/商品）
-- ----------------------------
CREATE TABLE card_package_item (
    id INT AUTO_INCREMENT PRIMARY KEY,
    package_id INT NOT NULL COMMENT '套餐ID',
    item_name VARCHAR(100) NOT NULL COMMENT '商品名称（冗余显示字段）',
    product_id INT DEFAULT NULL COMMENT '商品ID（引用product.id）',
    qty INT DEFAULT 1 COMMENT '数量',
    CONSTRAINT fk_pkg_item FOREIGN KEY (package_id) REFERENCES card_package(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='套餐明细表';

INSERT INTO card_package_item (package_id, item_name, qty) VALUES
(1, '矿泉水', 1),
(2, '运动毛巾', 1),
(3, '运动毛巾', 1), (3, '运动饮料', 2),
(4, '运动毛巾', 1), (4, '蛋白粉（单次份）', 2),
(5, '运动毛巾', 1),
(6, '运动毛巾', 1);

-- ----------------------------
-- 教室/场地表（仅教练带课且占用独立空间的场地需要排课）
-- ----------------------------
CREATE TABLE course_room (
    id INT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(50) NOT NULL COMMENT '场地名称',
    type VARCHAR(20) DEFAULT '' COMMENT '场地类型（瑜伽室/拳击房/私教室）',
    status TINYINT DEFAULT 1 COMMENT '状态（1启用 0停用）',
    remark VARCHAR(255) DEFAULT '' COMMENT '备注'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='教室/场地表';

INSERT INTO course_room (name, type, remark) VALUES
('瑜伽室1号', '瑜伽室', '团课使用'),
('拳击房', '拳击房', '拳击/搏击课'),
('私教室', '私教室', '一对一私教');

-- ----------------------------
-- 课程/场地预约表
-- 状态：已预约 / 已核销 / 已取消
-- ----------------------------
CREATE TABLE course_booking (
    id INT AUTO_INCREMENT PRIMARY KEY,
    room_id INT NOT NULL COMMENT '教室/场地ID',
    room_name VARCHAR(50) DEFAULT '' COMMENT '场地名称（冗余显示字段）',
    course_name VARCHAR(100) NOT NULL COMMENT '课程名称',
    coach_name VARCHAR(50) NOT NULL COMMENT '教练姓名',
    booking_date VARCHAR(20) NOT NULL COMMENT '上课日期（yyyy-MM-dd）',
    start_time VARCHAR(10) NOT NULL COMMENT '开始时间（HH:mm）',
    end_time VARCHAR(10) NOT NULL COMMENT '结束时间（HH:mm）',
    member_name VARCHAR(50) DEFAULT '' COMMENT '预约会员姓名',
    member_id INT DEFAULT NULL COMMENT '预约会员ID（关联member.id，未建档为空）',
    amount DOUBLE DEFAULT 0 COMMENT '课程费用（可0，购买课包时已收款）',
    status VARCHAR(20) DEFAULT '已预约' COMMENT '状态（已预约/已核销/已取消）',
    remark VARCHAR(255) DEFAULT '' COMMENT '备注',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '登记时间',
    CONSTRAINT fk_course_room FOREIGN KEY (room_id) REFERENCES course_room(id),
    INDEX idx_booking_member (member_id, booking_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='课程/场地预约表';

-- ----------------------------
-- 入场核销记录表（会员签到 / 散客门票入场）
-- ----------------------------
CREATE TABLE check_in_record (
    id INT AUTO_INCREMENT PRIMARY KEY,
    member_id INT DEFAULT NULL COMMENT '会员ID（散客为空）',
    member_name VARCHAR(50) DEFAULT '' COMMENT '会员/散客姓名',
    member_no VARCHAR(50) DEFAULT '' COMMENT '会员编号',
    phone VARCHAR(20) DEFAULT '' COMMENT '联系电话',
    entry_type VARCHAR(20) DEFAULT '会员核销' COMMENT '入场类型（会员核销/散客门票）',
    card_type VARCHAR(20) DEFAULT '' COMMENT '核销时的卡类型',
    remaining_times INT DEFAULT 0 COMMENT '核销后剩余次数',
    amount DOUBLE DEFAULT 0 COMMENT '本次金额（散客门票）',
    pay_method VARCHAR(20) DEFAULT '' COMMENT '支付方式',
    operator VARCHAR(50) DEFAULT '' COMMENT '操作员',
    check_in_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '入场时间',
    check_out_time DATETIME DEFAULT NULL COMMENT '退场时间（为空表示在场）',
    check_out_operator VARCHAR(50) DEFAULT '' COMMENT '退场操作员',
    remark VARCHAR(255) DEFAULT '' COMMENT '备注',
    CONSTRAINT fk_checkin_member FOREIGN KEY (member_id) REFERENCES member(id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='入场核销记录表（含退场记录）';

-- ----------------------------
-- 销售订单表（零售 / 办卡 / 买课 / 散客门票）
-- ----------------------------
CREATE TABLE sale_order (
    id INT AUTO_INCREMENT PRIMARY KEY,
    order_no VARCHAR(50) NOT NULL UNIQUE COMMENT '订单号',
    order_type VARCHAR(20) DEFAULT '商品零售' COMMENT '订单类型（商品零售/办卡/买课/散客门票/综合）',
    member_id INT DEFAULT NULL COMMENT '关联会员ID（可空）',
    member_name VARCHAR(50) DEFAULT '' COMMENT '会员姓名（可空）',
    total_amount DOUBLE NOT NULL DEFAULT 0 COMMENT '订单金额',
    pay_method VARCHAR(20) DEFAULT '微信' COMMENT '支付方式（微信/支付宝/现金/银行卡）',
    status VARCHAR(20) DEFAULT '已支付' COMMENT '状态',
    operator VARCHAR(50) DEFAULT '' COMMENT '收银员',
    staff_name VARCHAR(50) NOT NULL DEFAULT '' COMMENT '教练/会籍姓名（办卡订单）',
    staff_position VARCHAR(20) NOT NULL DEFAULT '' COMMENT '教练/会籍岗位（教练/会籍）',
    remark VARCHAR(255) DEFAULT '' COMMENT '备注',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '下单时间',
    CONSTRAINT fk_order_member FOREIGN KEY (member_id) REFERENCES member(id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='销售订单表';

-- ----------------------------
-- 销售订单明细表
-- item_type：商品 / 会员卡 / 课程 / 门票
-- ----------------------------
CREATE TABLE sale_order_item (
    id INT AUTO_INCREMENT PRIMARY KEY,
    order_id INT NOT NULL COMMENT '订单ID',
    item_type VARCHAR(20) NOT NULL COMMENT '明细类型（商品/会员卡/课程/门票）',
    item_id INT DEFAULT NULL COMMENT '商品ID或套餐ID',
    item_name VARCHAR(100) NOT NULL COMMENT '名称',
    price DOUBLE NOT NULL DEFAULT 0 COMMENT '单价',
    qty INT NOT NULL DEFAULT 1 COMMENT '数量',
    subtotal DOUBLE NOT NULL DEFAULT 0 COMMENT '小计',
    CONSTRAINT fk_order_item FOREIGN KEY (order_id) REFERENCES sale_order(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='销售订单明细表';

-- ----------------------------
-- 排班表（沿用原有前台排班）
-- ----------------------------
CREATE TABLE work_shift (
    id INT AUTO_INCREMENT PRIMARY KEY,
    staff_name VARCHAR(50) NOT NULL COMMENT '员工姓名',
    position VARCHAR(50) DEFAULT '' COMMENT '职位（前台/店长/教练）',
    shift_date DATE NOT NULL COMMENT '值班日期',
    start_time TIME DEFAULT NULL COMMENT '开始时间',
    end_time TIME DEFAULT NULL COMMENT '结束时间',
    status VARCHAR(20) DEFAULT '在岗' COMMENT '状态（在岗/已下班/休息）',
    remark VARCHAR(255) DEFAULT '' COMMENT '备注',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='排班表';

-- ----------------------------
-- 演示数据
-- ----------------------------
INSERT INTO member (member_no, name, phone, card_type, expire_date, remaining_times, remark, create_time) VALUES
('M0008', '刘德华', '13800011008', '年卡', '2027-06-30', 0, '年卡会员', '2026-06-30 11:05:00'),
('M0009', '郭富城', '13900011009', '年卡', '2027-09-30', 0, '老会员', '2026-09-30 14:15:00'),
('M0010', '张学友', '13600011010', '年卡', '2027-12-15', 0, '年卡会员', '2026-12-15 16:30:00'),
('M0011', '黎明', '13500011011', '年卡', '2027-03-31', 0, '转介绍', '2026-03-31 09:40:00'),
('M0012', '周润发', '15800011012', '年卡', '2027-08-31', 0, '年卡会员', '2026-08-31 10:20:00'),
('M0013', '梁朝伟', '15000011013', '年卡', '2027-06-30', 0, '老会员续卡', '2026-06-30 11:05:00'),
('M0014', '吴彦祖', '18600011014', '年卡', '2027-09-30', 0, '年卡会员', '2026-09-30 14:15:00'),
('M0015', '古天乐', '13700011015', '年卡', '2027-12-15', 0, '活动办卡', '2026-12-15 16:30:00'),
('M0016', '张家辉', '15900011016', '年卡', '2027-03-31', 0, '年卡会员', '2026-03-31 09:40:00'),
('M0017', '刘青云', '13800011017', '年卡', '2027-08-31', 0, '年卡会员', '2026-08-31 10:20:00'),
('M0018', '谢霆锋', '13900011018', '年卡', '2027-06-30', 0, '年卡会员', '2026-06-30 11:05:00'),
('M0019', '陈奕迅', '13600011019', '年卡', '2027-09-30', 0, '老会员', '2026-09-30 14:15:00'),
('M0020', '周杰伦', '13500011020', '年卡', '2027-12-15', 0, '年卡会员', '2026-12-15 16:30:00'),
('M0021', '王力宏', '15800011021', '年卡', '2027-03-31', 0, '转介绍', '2026-03-31 09:40:00'),
('M0022', '任贤齐', '15000011022', '年卡', '2027-08-31', 0, '年卡会员', '2026-08-31 10:20:00'),
('M0023', '张信哲', '18600011023', '年卡', '2027-06-30', 0, '老会员续卡', '2026-06-30 11:05:00'),
('M0024', '林志颖', '13700011024', '年卡', '2027-09-30', 0, '年卡会员', '2026-09-30 14:15:00'),
('M0025', '苏有朋', '15900011025', '年卡', '2027-12-15', 0, '活动办卡', '2026-12-15 16:30:00'),
('M0026', '吴奇隆', '13800011026', '年卡', '2027-03-31', 0, '年卡会员', '2026-03-31 09:40:00'),
('M0027', '言承旭', '13900011027', '年卡', '2027-08-31', 0, '年卡会员', '2026-08-31 10:20:00'),
('M0028', '张曼玉', '13600011028', '季卡', '2027-02-28', 0, '', '2026-11-30 11:05:00'),
('M0029', '林青霞', '13500011029', '季卡', '2027-01-31', 0, '老会员', '2026-11-02 14:15:00'),
('M0030', '王祖贤', '15800011030', '季卡', '2027-03-15', 0, '', '2026-12-15 16:30:00'),
('M0031', '关之琳', '15000011031', '季卡', '2027-01-15', 0, '转介绍', '2026-10-17 09:40:00'),
('M0032', '李嘉欣', '18600011032', '季卡', '2027-03-01', 0, '', '2026-12-01 10:20:00'),
('M0033', '周慧敏', '13700011033', '季卡', '2027-02-28', 0, '老会员续卡', '2026-11-30 11:05:00'),
('M0034', '邱淑贞', '15900011034', '季卡', '2027-01-31', 0, '', '2026-11-02 14:15:00'),
('M0035', '张敏', '13800011035', '季卡', '2027-03-15', 0, '活动办卡', '2026-12-15 16:30:00'),
('M0036', '朱茵', '13900011036', '季卡', '2027-01-15', 0, '', '2026-10-17 09:40:00'),
('M0037', '蔡少芬', '13600011037', '季卡', '2027-03-01', 0, '', '2026-12-01 10:20:00'),
('M0038', '袁咏仪', '13500011038', '季卡', '2027-02-28', 0, '', '2026-11-30 11:05:00'),
('M0039', '李若彤', '15800011039', '季卡', '2027-01-31', 0, '老会员', '2026-11-02 14:15:00'),
('M0040', '温碧霞', '15000011040', '季卡', '2027-03-15', 0, '', '2026-12-15 16:30:00'),
('M0041', '赵雅芝', '18600011041', '季卡', '2027-01-15', 0, '转介绍', '2026-10-17 09:40:00'),
('M0042', '米雪', '13700011042', '季卡', '2027-03-01', 0, '', '2026-12-01 10:20:00'),
('M0043', '宣萱', '15900011043', '季卡', '2027-02-28', 0, '老会员续卡', '2026-11-30 11:05:00'),
('M0044', '佘诗曼', '13800011044', '季卡', '2027-01-31', 0, '', '2026-11-02 14:15:00'),
('M0045', '胡杏儿', '13900011045', '季卡', '2027-03-15', 0, '活动办卡', '2026-12-15 16:30:00'),
('M0046', '陈慧琳', '13600011046', '季卡', '2027-01-15', 0, '', '2026-10-17 09:40:00'),
('M0047', '杨千嬅', '13500011047', '季卡', '2027-03-01', 0, '', '2026-12-01 10:20:00'),
('M0048', '蔡依林', '15800011048', '月卡', '2027-01-05', 0, '', '2026-12-06 11:05:00'),
('M0049', '萧亚轩', '15000011049', '月卡', '2026-12-31', 0, '老会员', '2026-12-01 14:15:00'),
('M0050', '王心凌', '18600011050', '月卡', '2027-01-10', 0, '', '2026-12-11 16:30:00'),
('M0051', '张韶涵', '13700011051', '月卡', '2027-01-05', 0, '转介绍', '2026-12-06 09:40:00'),
('M0052', '杨丞琳', '15900011052', '月卡', '2026-12-31', 0, '', '2026-12-01 10:20:00'),
('M0053', '徐若瑄', '13800011053', '月卡', '2027-01-10', 0, '老会员续卡', '2026-12-11 11:05:00'),
('M0054', '林心如', '13900011054', '月卡', '2027-01-05', 0, '', '2026-12-06 14:15:00'),
('M0055', '贾静雯', '13600011055', '月卡', '2026-12-31', 0, '活动办卡', '2026-12-01 16:30:00'),
('M0056', '林志玲', '13500011056', '月卡', '2027-01-10', 0, '', '2026-12-11 09:40:00'),
('M0057', '徐熙媛', '15800011057', '月卡', '2027-01-05', 0, '', '2026-12-06 10:20:00'),
('M0058', '徐熙娣', '15000011058', '月卡', '2026-12-31', 0, '', '2026-12-01 11:05:00'),
('M0059', '舒淇', '18600011059', '月卡', '2027-01-10', 0, '老会员', '2026-12-11 14:15:00'),
('M0060', '莫文蔚', '13700011060', '月卡', '2027-01-05', 0, '', '2026-12-06 16:30:00'),
('M0061', '张柏芝', '15900011061', '月卡', '2026-12-31', 0, '转介绍', '2026-12-01 09:40:00'),
('M0062', '邓紫棋', '13800011062', '月卡', '2027-01-10', 0, '', '2026-12-11 10:20:00'),
('M0063', '容祖儿', '13900011063', '月卡', '2027-01-05', 0, '老会员续卡', '2026-12-06 11:05:00'),
('M0064', '蔡卓妍', '13600011064', '月卡', '2026-12-31', 0, '', '2026-12-01 14:15:00'),
('M0065', '钟欣潼', '13500011065', '月卡', '2027-01-10', 0, '活动办卡', '2026-12-11 16:30:00'),
('M0066', '范晓萱', '15800011066', '月卡', '2027-01-05', 0, '', '2026-12-06 09:40:00'),
('M0067', '范玮琪', '15000011067', '月卡', '2026-12-31', 0, '', '2026-12-01 10:20:00'),
('M0068', '李克勤', '18600011068', '次卡', '2027-04-01', 4, '10次卡', '2026-10-03 11:05:00'),
('M0069', '谭咏麟', '13700011069', '次卡', '2027-03-01', 7, '10次卡', '2026-09-02 14:15:00'),
('M0070', '古巨基', '15900011070', '次卡', '2027-05-15', 10, '10次卡', '2026-11-16 16:30:00'),
('M0071', '张敬轩', '13800011071', '次卡', '2027-02-20', 3, '10次卡', '2026-08-24 09:40:00'),
('M0072', '侧田', '13900011072', '次卡', '2027-06-01', 6, '10次卡', '2026-12-03 10:20:00'),
('M0073', '陈小春', '13600011073', '次卡', '2027-04-01', 9, '10次卡', '2026-10-03 11:05:00'),
('M0074', '郑伊健', '13500011074', '次卡', '2027-03-01', 2, '10次卡', '2026-09-02 14:15:00'),
('M0075', '张智霖', '15800011075', '次卡', '2027-05-15', 5, '10次卡', '2026-11-16 16:30:00'),
('M0076', '林峰', '15000011076', '次卡', '2027-02-20', 8, '10次卡', '2026-08-24 09:40:00'),
('M0077', '黄宗泽', '18600011077', '次卡', '2027-06-01', 1, '10次卡', '2026-12-03 10:20:00'),
('M0078', '吴卓羲', '13700011078', '次卡', '2027-04-01', 4, '10次卡', '2026-10-03 11:05:00'),
('M0079', '马国明', '15900011079', '次卡', '2027-03-01', 7, '10次卡', '2026-09-02 14:15:00'),
('M0080', '陈豪', '13800011080', '次卡', '2027-05-15', 10, '10次卡', '2026-11-16 16:30:00'),
('M0081', '欧阳震华', '13900011081', '次卡', '2027-02-20', 3, '10次卡', '2026-08-24 09:40:00'),
('M0082', '林保怡', '13600011082', '次卡', '2027-06-01', 6, '10次卡', '2026-12-03 10:20:00'),
('M0083', '黄子华', '13500011083', '次卡', '2027-04-01', 9, '10次卡', '2026-10-03 11:05:00'),
('M0084', '许志安', '15800011084', '次卡', '2027-03-01', 2, '10次卡', '2026-09-02 14:15:00'),
('M0085', '苏永康', '15000011085', '次卡', '2027-05-15', 5, '10次卡', '2026-11-16 16:30:00'),
('M0086', '梁汉文', '18600011086', '次卡', '2027-02-20', 8, '10次卡', '2026-08-24 09:40:00'),
('M0087', '郑中基', '13700011087', '次卡', '2027-06-01', 1, '10次卡', '2026-12-03 10:20:00'),
('M0088', '陈晓东', '15900011088', '次卡', '2027-04-01', 4, '10次卡', '2026-10-03 11:05:00'),
('M0089', '孙耀威', '13800011089', '次卡', '2027-03-01', 7, '10次卡', '2026-09-02 14:15:00'),
('M0090', '张卫健', '13900011090', '次卡', '2027-05-15', 10, '10次卡', '2026-11-16 16:30:00'),
('M0091', '江华', '13600011091', '次卡', '2027-02-20', 3, '10次卡', '2026-08-24 09:40:00'),
('M0092', '罗嘉良', '13500011092', '次卡', '2027-06-01', 6, '10次卡', '2026-12-03 10:20:00'),
('M0093', '潘玮柏', '15800011093', '私教课包', '2027-04-01', 2, '增肌训练', '2026-10-03 11:05:00'),
('M0094', '罗志祥', '15000011094', '私教课包', '2027-03-15', 4, '私教课包', '2026-09-16 14:15:00'),
('M0095', '杨宗纬', '18600011095', '私教课包', '2027-05-20', 6, '私教课包', '2026-11-21 16:30:00'),
('M0096', '林宥嘉', '13700011096', '私教课包', '2027-02-28', 8, '私教课包', '2026-09-01 09:40:00'),
('M0097', '萧敬腾', '15900011097', '私教课包', '2027-06-10', 2, '增肌训练', '2026-12-12 10:20:00'),
('M0098', '苏见信', '13800011098', '私教课包', '2027-04-01', 4, '私教课包', '2026-10-03 11:05:00'),
('M0099', '吴克群', '13900011099', '私教课包', '2027-03-15', 6, '私教课包', '2026-09-16 14:15:00'),
('M0100', '光良', '13600011100', '私教课包', '2027-05-20', 8, '私教课包', '2026-11-21 16:30:00'),
('M0101', '品冠', '13500011101', '私教课包', '2027-02-28', 2, '增肌训练', '2026-09-01 09:40:00'),
('M0102', '阿杜', '15800011102', '私教课包', '2027-06-10', 4, '私教课包', '2026-12-12 10:20:00'),
('M0103', '温兆伦', '15000011103', '私教课包', '2027-04-01', 6, '私教课包', '2026-10-03 11:05:00'),
('M0104', '陶大宇', '18600011104', '私教课包', '2027-03-15', 8, '私教课包', '2026-09-16 14:15:00'),
('M0105', '郭晋安', '13700011105', '私教课包', '2027-05-20', 2, '增肌训练', '2026-11-21 16:30:00'),
('M0106', '张兆辉', '15900011106', '私教课包', '2027-02-28', 4, '私教课包', '2026-09-01 09:40:00'),
('M0107', '谢君豪', '13800011107', '私教课包', '2027-06-10', 6, '私教课包', '2026-12-12 10:20:00'),
('M0108', '林家栋', '13900011108', '私教课包', '2027-04-01', 8, '私教课包', '2026-10-03 11:05:00'),
('M0109', '姜皓文', '13600011109', '私教课包', '2027-03-15', 2, '增肌训练', '2026-09-16 14:15:00'),
('M0110', '方中信', '13500011110', '私教课包', '2027-05-20', 4, '私教课包', '2026-11-21 16:30:00'),
('M0111', '陈展鹏', '15800011111', '私教课包', '2027-02-28', 6, '私教课包', '2026-09-01 09:40:00'),
('M0112', '王浩信', '15000011112', '私教课包', '2027-06-10', 8, '私教课包', '2026-12-12 10:20:00'),
('M0113', '周华健', '18600011113', '', '', 0, '未办卡', '2026-11-01 11:05:00'),
('M0114', '李宗盛', '13700011114', '', '', 0, '未办卡', '2026-11-03 14:15:00'),
('M0115', '罗大佑', '15900011115', '', '', 0, '未办卡', '2026-11-05 16:30:00'),
('M0116', '费玉清', '13800011116', '', '', 0, '未办卡', '2026-11-07 09:40:00'),
('M0117', '齐秦', '13900011117', '', '', 0, '未办卡', '2026-11-09 10:20:00'),
('M0118', '张宇', '13600011118', '', '', 0, '未办卡', '2026-11-11 11:05:00'),
('M0119', '赵传', '13500011119', '', '', 0, '未办卡', '2026-11-13 14:15:00'),
('M0120', '伍佰', '15800011120', '', '', 0, '未办卡', '2026-11-15 16:30:00'),
('M0121', '姜育恒', '15000011121', '', '', 0, '未办卡', '2026-11-17 09:40:00'),
('M0122', '王杰', '18600011122', '', '', 0, '未办卡', '2026-11-19 10:20:00'),
('M0123', '童安格', '13700011123', '', '', 0, '未办卡', '2026-11-21 11:05:00'),
('M0124', '周治平', '15900011124', '', '', 0, '未办卡', '2026-11-23 14:15:00'),
('M0125', '黄品源', '13800011125', '', '', 0, '未办卡', '2026-11-25 16:30:00'),
('M0126', '郑智化', '13900011126', '', '', 0, '未办卡', '2026-11-27 09:40:00'),
('M0127', '孟庭苇', '13600011127', '', '', 0, '未办卡', '2026-11-29 10:20:00');

-- ----------------------------
-- 二、员工账号表 sys_user: 30 条（教练14 / 保洁7 / 会籍9）
-- ----------------------------
INSERT IGNORE INTO sys_user (username, password, real_name, role, status, create_time) VALUES
('coach01', '123456', '陈志强', 'staff', 1, '2026-11-02 08:00:00'),
('coach02', '123456', '林建华', 'staff', 1, '2026-11-06 09:17:29'),
('coach03', '123456', '黄国栋', 'staff', 1, '2026-11-10 10:34:58'),
('coach04', '123456', '王志明', 'staff', 1, '2026-11-14 11:51:27'),
('coach05', '123456', '吴建军', 'staff', 1, '2026-11-18 12:08:56'),
('coach06', '123456', '张国豪', 'staff', 1, '2026-11-22 13:25:25'),
('coach07', '123456', '刘天佑', 'staff', 1, '2026-11-26 14:42:54'),
('coach08', '123456', '李文杰', 'staff', 1, '2026-11-30 15:59:23'),
('coach09', '123456', '周世豪', 'staff', 1, '2026-12-04 16:16:52'),
('coach10', '123456', '郑凯文', 'staff', 1, '2026-12-08 08:33:21'),
('coach11', '123456', '孙立群', 'staff', 1, '2026-12-12 09:50:50'),
('coach12', '123456', '赵铁柱', 'staff', 1, '2026-12-16 10:07:19'),
('coach13', '123456', '何俊杰', 'staff', 1, '2026-11-05 11:24:48'),
('coach14', '123456', '罗志强', 'staff', 1, '2026-11-09 12:41:17'),
('clean01', '123456', '王秀英', 'staff', 1, '2026-11-16 08:00:00'),
('clean02', '123456', '李桂兰', 'staff', 1, '2026-11-20 09:17:29'),
('clean03', '123456', '张凤霞', 'staff', 1, '2026-11-24 10:34:58'),
('clean04', '123456', '刘玉梅', 'staff', 1, '2026-11-28 11:51:27'),
('clean05', '123456', '陈秀珍', 'staff', 1, '2026-12-02 12:08:56'),
('clean06', '123456', '杨春花', 'staff', 1, '2026-12-06 13:25:25'),
('clean07', '123456', '赵淑芬', 'staff', 1, '2026-12-10 14:42:54'),
('sales01', '123456', '周子豪', 'staff', 1, '2026-11-23 08:00:00'),
('sales02', '123456', '吴亚楠', 'staff', 1, '2026-11-27 09:17:29'),
('sales03', '123456', '林晓峰', 'staff', 1, '2026-12-01 10:34:58'),
('sales04', '123456', '黄志远', 'staff', 1, '2026-12-05 11:51:27'),
('sales05', '123456', '徐若曦', 'staff', 1, '2026-12-09 12:08:56'),
('sales06', '123456', '张伟伦', 'staff', 1, '2026-12-13 13:25:25'),
('sales07', '123456', '李嘉豪', 'staff', 1, '2026-11-02 14:42:54'),
('sales08', '123456', '王倩', 'staff', 1, '2026-11-06 15:59:23'),
('sales09', '123456', '陈美玲', 'staff', 1, '2026-11-10 16:16:52');

-- ----------------------------
-- 三、销售订单表 sale_order: 200 条
--    20 个日期 x 10 单: 商品零售6 / 办卡1 / 买课1 / 散客门票1 / 综合1
--    会员名沿用 member 姓名; 散客单 member_id 为 NULL, member_name 为空
--    收银员 liu 80 / jie 80 / aaa 20 / admin 20
-- ----------------------------
INSERT INTO sale_order (order_no, order_type, member_id, member_name, total_amount, pay_method, status, operator, remark, create_time) VALUES
('SO20261105001', '商品零售', (SELECT id FROM member WHERE member_no = 'M0008' ORDER BY id LIMIT 1), '刘德华', 3, '微信', '已支付', 'liu', '', '2026-11-05 09:15:23'),
('SO20261105002', '商品零售', (SELECT id FROM member WHERE member_no = 'M0009' ORDER BY id LIMIT 1), '郭富城', 8, '微信', '已支付', 'jie', '', '2026-11-05 10:32:41'),
('SO20261105003', '商品零售', (SELECT id FROM member WHERE member_no = 'M0010' ORDER BY id LIMIT 1), '张学友', 15, '支付宝', '已支付', 'aaa', '零售', '2026-11-05 11:47:08'),
('SO20261105004', '商品零售', (SELECT id FROM member WHERE member_no = 'M0011' ORDER BY id LIMIT 1), '黎明', 6, '微信', '已支付', 'liu', '', '2026-11-05 13:20:55'),
('SO20261105005', '商品零售', (SELECT id FROM member WHERE member_no = 'M0012' ORDER BY id LIMIT 1), '周润发', 25, '现金', '已支付', 'jie', '', '2026-11-05 15:05:17'),
('SO20261105006', '商品零售', (SELECT id FROM member WHERE member_no = 'M0013' ORDER BY id LIMIT 1), '梁朝伟', 12, '微信', '已支付', 'liu', '零售', '2026-11-05 16:44:02'),
('SO20261105007', '办卡', (SELECT id FROM member WHERE member_no = 'M0014' ORDER BY id LIMIT 1), '吴彦祖', 299, '银行卡', '已支付', 'admin', '办卡', '2026-11-05 18:12:39'),
('SO20261105008', '买课', (SELECT id FROM member WHERE member_no = 'M0015' ORDER BY id LIMIT 1), '古天乐', 3000, '微信', '已支付', 'jie', '私教课包', '2026-11-05 19:38:26'),
('SO20261105009', '散客门票', NULL, '', 39, '支付宝', '已支付', 'liu', '散客前台购票', '2026-11-05 20:15:50'),
('SO20261105010', '综合', (SELECT id FROM member WHERE member_no = 'M0017' ORDER BY id LIMIT 1), '刘青云', 315, '微信', '已支付', 'jie', '综合订单', '2026-11-05 21:03:11'),
('SO20261108001', '商品零售', (SELECT id FROM member WHERE member_no = 'M0018' ORDER BY id LIMIT 1), '谢霆锋', 3, '微信', '已支付', 'jie', '', '2026-11-08 09:15:23'),
('SO20261108002', '商品零售', (SELECT id FROM member WHERE member_no = 'M0019' ORDER BY id LIMIT 1), '陈奕迅', 8, '微信', '已支付', 'aaa', '', '2026-11-08 10:32:41'),
('SO20261108003', '商品零售', (SELECT id FROM member WHERE member_no = 'M0020' ORDER BY id LIMIT 1), '周杰伦', 15, '支付宝', '已支付', 'liu', '零售', '2026-11-08 11:47:08'),
('SO20261108004', '商品零售', (SELECT id FROM member WHERE member_no = 'M0021' ORDER BY id LIMIT 1), '王力宏', 6, '微信', '已支付', 'jie', '', '2026-11-08 13:20:55'),
('SO20261108005', '商品零售', (SELECT id FROM member WHERE member_no = 'M0022' ORDER BY id LIMIT 1), '任贤齐', 25, '现金', '已支付', 'liu', '', '2026-11-08 15:05:17'),
('SO20261108006', '商品零售', (SELECT id FROM member WHERE member_no = 'M0023' ORDER BY id LIMIT 1), '张信哲', 12, '微信', '已支付', 'admin', '零售', '2026-11-08 16:44:02'),
('SO20261108007', '办卡', (SELECT id FROM member WHERE member_no = 'M0024' ORDER BY id LIMIT 1), '林志颖', 799, '银行卡', '已支付', 'jie', '', '2026-11-08 18:12:39'),
('SO20261108008', '买课', (SELECT id FROM member WHERE member_no = 'M0025' ORDER BY id LIMIT 1), '苏有朋', 3000, '微信', '已支付', 'liu', '私教课包', '2026-11-08 19:38:26'),
('SO20261108009', '散客门票', NULL, '', 49, '支付宝', '已支付', 'jie', '散客前台购票', '2026-11-08 20:15:50'),
('SO20261108010', '综合', (SELECT id FROM member WHERE member_no = 'M0027' ORDER BY id LIMIT 1), '言承旭', 640, '微信', '已支付', 'liu', '综合订单', '2026-11-08 21:03:11'),
('SO20261111001', '商品零售', (SELECT id FROM member WHERE member_no = 'M0028' ORDER BY id LIMIT 1), '张曼玉', 3, '微信', '已支付', 'aaa', '', '2026-11-11 09:15:23'),
('SO20261111002', '商品零售', (SELECT id FROM member WHERE member_no = 'M0029' ORDER BY id LIMIT 1), '林青霞', 8, '微信', '已支付', 'liu', '', '2026-11-11 10:32:41'),
('SO20261111003', '商品零售', (SELECT id FROM member WHERE member_no = 'M0030' ORDER BY id LIMIT 1), '王祖贤', 15, '支付宝', '已支付', 'jie', '零售', '2026-11-11 11:47:08'),
('SO20261111004', '商品零售', (SELECT id FROM member WHERE member_no = 'M0031' ORDER BY id LIMIT 1), '关之琳', 6, '微信', '已支付', 'liu', '', '2026-11-11 13:20:55'),
('SO20261111005', '商品零售', (SELECT id FROM member WHERE member_no = 'M0032' ORDER BY id LIMIT 1), '李嘉欣', 25, '现金', '已支付', 'admin', '', '2026-11-11 15:05:17'),
('SO20261111006', '商品零售', (SELECT id FROM member WHERE member_no = 'M0033' ORDER BY id LIMIT 1), '周慧敏', 12, '微信', '已支付', 'jie', '零售', '2026-11-11 16:44:02'),
('SO20261111007', '办卡', (SELECT id FROM member WHERE member_no = 'M0034' ORDER BY id LIMIT 1), '邱淑贞', 2399, '银行卡', '已支付', 'liu', '', '2026-11-11 18:12:39'),
('SO20261111008', '买课', (SELECT id FROM member WHERE member_no = 'M0035' ORDER BY id LIMIT 1), '张敏', 3000, '微信', '已支付', 'jie', '私教课包', '2026-11-11 19:38:26'),
('SO20261111009', '散客门票', NULL, '', 59, '支付宝', '已支付', 'liu', '散客前台购票', '2026-11-11 20:15:50'),
('SO20261111010', '综合', (SELECT id FROM member WHERE member_no = 'M0037' ORDER BY id LIMIT 1), '蔡少芬', 2438, '微信', '已支付', 'jie', '综合订单', '2026-11-11 21:03:11'),
('SO20261114001', '商品零售', (SELECT id FROM member WHERE member_no = 'M0038' ORDER BY id LIMIT 1), '袁咏仪', 3, '微信', '已支付', 'liu', '', '2026-11-14 09:15:23'),
('SO20261114002', '商品零售', (SELECT id FROM member WHERE member_no = 'M0039' ORDER BY id LIMIT 1), '李若彤', 8, '微信', '已支付', 'jie', '', '2026-11-14 10:32:41'),
('SO20261114003', '商品零售', (SELECT id FROM member WHERE member_no = 'M0040' ORDER BY id LIMIT 1), '温碧霞', 15, '支付宝', '已支付', 'liu', '零售', '2026-11-14 11:47:08'),
('SO20261114004', '商品零售', (SELECT id FROM member WHERE member_no = 'M0041' ORDER BY id LIMIT 1), '赵雅芝', 6, '微信', '已支付', 'admin', '', '2026-11-14 13:20:55'),
('SO20261114005', '商品零售', (SELECT id FROM member WHERE member_no = 'M0042' ORDER BY id LIMIT 1), '米雪', 25, '现金', '已支付', 'jie', '', '2026-11-14 15:05:17'),
('SO20261114006', '商品零售', (SELECT id FROM member WHERE member_no = 'M0043' ORDER BY id LIMIT 1), '宣萱', 12, '微信', '已支付', 'liu', '零售', '2026-11-14 16:44:02'),
('SO20261114007', '办卡', (SELECT id FROM member WHERE member_no = 'M0044' ORDER BY id LIMIT 1), '佘诗曼', 599, '银行卡', '已支付', 'jie', '办卡', '2026-11-14 18:12:39'),
('SO20261114008', '买课', (SELECT id FROM member WHERE member_no = 'M0045' ORDER BY id LIMIT 1), '胡杏儿', 3000, '微信', '已支付', 'liu', '私教课包', '2026-11-14 19:38:26'),
('SO20261114009', '散客门票', NULL, '', 39, '支付宝', '已支付', 'jie', '散客前台购票', '2026-11-14 20:15:50'),
('SO20261114010', '综合', (SELECT id FROM member WHERE member_no = 'M0047' ORDER BY id LIMIT 1), '杨千嬅', 308, '微信', '已支付', 'aaa', '综合订单', '2026-11-14 21:03:11'),
('SO20261117001', '商品零售', (SELECT id FROM member WHERE member_no = 'M0048' ORDER BY id LIMIT 1), '蔡依林', 3, '微信', '已支付', 'jie', '', '2026-11-17 09:15:23'),
('SO20261117002', '商品零售', (SELECT id FROM member WHERE member_no = 'M0049' ORDER BY id LIMIT 1), '萧亚轩', 8, '微信', '已支付', 'liu', '', '2026-11-17 10:32:41'),
('SO20261117003', '商品零售', (SELECT id FROM member WHERE member_no = 'M0050' ORDER BY id LIMIT 1), '王心凌', 15, '支付宝', '已支付', 'admin', '零售', '2026-11-17 11:47:08'),
('SO20261117004', '商品零售', (SELECT id FROM member WHERE member_no = 'M0051' ORDER BY id LIMIT 1), '张韶涵', 6, '微信', '已支付', 'jie', '', '2026-11-17 13:20:55'),
('SO20261117005', '商品零售', (SELECT id FROM member WHERE member_no = 'M0052' ORDER BY id LIMIT 1), '杨丞琳', 25, '现金', '已支付', 'liu', '', '2026-11-17 15:05:17'),
('SO20261117006', '商品零售', (SELECT id FROM member WHERE member_no = 'M0053' ORDER BY id LIMIT 1), '徐若瑄', 12, '微信', '已支付', 'jie', '零售', '2026-11-17 16:44:02'),
('SO20261117007', '办卡', (SELECT id FROM member WHERE member_no = 'M0054' ORDER BY id LIMIT 1), '林心如', 39, '银行卡', '已支付', 'liu', '', '2026-11-17 18:12:39'),
('SO20261117008', '买课', (SELECT id FROM member WHERE member_no = 'M0055' ORDER BY id LIMIT 1), '贾静雯', 3000, '微信', '已支付', 'jie', '私教课包', '2026-11-17 19:38:26'),
('SO20261117009', '散客门票', NULL, '', 49, '支付宝', '已支付', 'aaa', '散客前台购票', '2026-11-17 20:15:50'),
('SO20261117010', '综合', (SELECT id FROM member WHERE member_no = 'M0057' ORDER BY id LIMIT 1), '徐熙媛', 77, '微信', '已支付', 'liu', '综合订单', '2026-11-17 21:03:11'),
('SO20261120001', '商品零售', (SELECT id FROM member WHERE member_no = 'M0058' ORDER BY id LIMIT 1), '徐熙娣', 3, '微信', '已支付', 'liu', '', '2026-11-20 09:15:23'),
('SO20261120002', '商品零售', (SELECT id FROM member WHERE member_no = 'M0059' ORDER BY id LIMIT 1), '舒淇', 8, '微信', '已支付', 'admin', '', '2026-11-20 10:32:41'),
('SO20261120003', '商品零售', (SELECT id FROM member WHERE member_no = 'M0060' ORDER BY id LIMIT 1), '莫文蔚', 15, '支付宝', '已支付', 'jie', '零售', '2026-11-20 11:47:08'),
('SO20261120004', '商品零售', (SELECT id FROM member WHERE member_no = 'M0061' ORDER BY id LIMIT 1), '张柏芝', 6, '微信', '已支付', 'liu', '', '2026-11-20 13:20:55'),
('SO20261120005', '商品零售', (SELECT id FROM member WHERE member_no = 'M0062' ORDER BY id LIMIT 1), '邓紫棋', 25, '现金', '已支付', 'jie', '', '2026-11-20 15:05:17'),
('SO20261120006', '商品零售', (SELECT id FROM member WHERE member_no = 'M0063' ORDER BY id LIMIT 1), '容祖儿', 12, '微信', '已支付', 'liu', '零售', '2026-11-20 16:44:02'),
('SO20261120007', '办卡', (SELECT id FROM member WHERE member_no = 'M0064' ORDER BY id LIMIT 1), '蔡卓妍', 299, '银行卡', '已支付', 'jie', '', '2026-11-20 18:12:39'),
('SO20261120008', '买课', (SELECT id FROM member WHERE member_no = 'M0065' ORDER BY id LIMIT 1), '钟欣潼', 3000, '微信', '已支付', 'aaa', '私教课包', '2026-11-20 19:38:26'),
('SO20261120009', '散客门票', NULL, '', 59, '支付宝', '已支付', 'liu', '散客前台购票', '2026-11-20 20:15:50'),
('SO20261120010', '综合', (SELECT id FROM member WHERE member_no = 'M0067' ORDER BY id LIMIT 1), '范玮琪', 315, '微信', '已支付', 'jie', '综合订单', '2026-11-20 21:03:11'),
('SO20261123001', '商品零售', (SELECT id FROM member WHERE member_no = 'M0068' ORDER BY id LIMIT 1), '李克勤', 3, '微信', '已支付', 'admin', '', '2026-11-23 09:15:23'),
('SO20261123002', '商品零售', (SELECT id FROM member WHERE member_no = 'M0069' ORDER BY id LIMIT 1), '谭咏麟', 8, '微信', '已支付', 'jie', '', '2026-11-23 10:32:41'),
('SO20261123003', '商品零售', (SELECT id FROM member WHERE member_no = 'M0070' ORDER BY id LIMIT 1), '古巨基', 15, '支付宝', '已支付', 'liu', '零售', '2026-11-23 11:47:08'),
('SO20261123004', '商品零售', (SELECT id FROM member WHERE member_no = 'M0071' ORDER BY id LIMIT 1), '张敬轩', 6, '微信', '已支付', 'jie', '', '2026-11-23 13:20:55'),
('SO20261123005', '商品零售', (SELECT id FROM member WHERE member_no = 'M0072' ORDER BY id LIMIT 1), '侧田', 25, '现金', '已支付', 'liu', '', '2026-11-23 15:05:17'),
('SO20261123006', '商品零售', (SELECT id FROM member WHERE member_no = 'M0073' ORDER BY id LIMIT 1), '陈小春', 12, '微信', '已支付', 'jie', '零售', '2026-11-23 16:44:02'),
('SO20261123007', '办卡', (SELECT id FROM member WHERE member_no = 'M0074' ORDER BY id LIMIT 1), '郑伊健', 799, '银行卡', '已支付', 'aaa', '办卡', '2026-11-23 18:12:39'),
('SO20261123008', '买课', (SELECT id FROM member WHERE member_no = 'M0075' ORDER BY id LIMIT 1), '张智霖', 3000, '微信', '已支付', 'liu', '私教课包', '2026-11-23 19:38:26'),
('SO20261123009', '散客门票', NULL, '', 39, '支付宝', '已支付', 'jie', '散客前台购票', '2026-11-23 20:15:50'),
('SO20261123010', '综合', (SELECT id FROM member WHERE member_no = 'M0077' ORDER BY id LIMIT 1), '黄宗泽', 640, '微信', '已支付', 'liu', '综合订单', '2026-11-23 21:03:11'),
('SO20261126001', '商品零售', (SELECT id FROM member WHERE member_no = 'M0078' ORDER BY id LIMIT 1), '吴卓羲', 3, '微信', '已支付', 'jie', '', '2026-11-26 09:15:23'),
('SO20261126002', '商品零售', (SELECT id FROM member WHERE member_no = 'M0079' ORDER BY id LIMIT 1), '马国明', 8, '微信', '已支付', 'liu', '', '2026-11-26 10:32:41'),
('SO20261126003', '商品零售', (SELECT id FROM member WHERE member_no = 'M0080' ORDER BY id LIMIT 1), '陈豪', 15, '支付宝', '已支付', 'jie', '零售', '2026-11-26 11:47:08'),
('SO20261126004', '商品零售', (SELECT id FROM member WHERE member_no = 'M0081' ORDER BY id LIMIT 1), '欧阳震华', 6, '微信', '已支付', 'liu', '', '2026-11-26 13:20:55'),
('SO20261126005', '商品零售', (SELECT id FROM member WHERE member_no = 'M0082' ORDER BY id LIMIT 1), '林保怡', 25, '现金', '已支付', 'jie', '', '2026-11-26 15:05:17'),
('SO20261126006', '商品零售', (SELECT id FROM member WHERE member_no = 'M0083' ORDER BY id LIMIT 1), '黄子华', 12, '微信', '已支付', 'aaa', '零售', '2026-11-26 16:44:02'),
('SO20261126007', '办卡', (SELECT id FROM member WHERE member_no = 'M0084' ORDER BY id LIMIT 1), '许志安', 2399, '银行卡', '已支付', 'liu', '', '2026-11-26 18:12:39'),
('SO20261126008', '买课', (SELECT id FROM member WHERE member_no = 'M0085' ORDER BY id LIMIT 1), '苏永康', 3000, '微信', '已支付', 'jie', '私教课包', '2026-11-26 19:38:26'),
('SO20261126009', '散客门票', NULL, '', 49, '支付宝', '已支付', 'liu', '散客前台购票', '2026-11-26 20:15:50'),
('SO20261126010', '综合', (SELECT id FROM member WHERE member_no = 'M0087' ORDER BY id LIMIT 1), '郑中基', 2438, '微信', '已支付', 'admin', '综合订单', '2026-11-26 21:03:11'),
('SO20261129001', '商品零售', (SELECT id FROM member WHERE member_no = 'M0088' ORDER BY id LIMIT 1), '陈晓东', 3, '微信', '已支付', 'liu', '', '2026-11-29 09:15:23'),
('SO20261129002', '商品零售', (SELECT id FROM member WHERE member_no = 'M0089' ORDER BY id LIMIT 1), '孙耀威', 8, '微信', '已支付', 'jie', '', '2026-11-29 10:32:41'),
('SO20261129003', '商品零售', (SELECT id FROM member WHERE member_no = 'M0090' ORDER BY id LIMIT 1), '张卫健', 15, '支付宝', '已支付', 'liu', '零售', '2026-11-29 11:47:08'),
('SO20261129004', '商品零售', (SELECT id FROM member WHERE member_no = 'M0091' ORDER BY id LIMIT 1), '江华', 6, '微信', '已支付', 'jie', '', '2026-11-29 13:20:55'),
('SO20261129005', '商品零售', (SELECT id FROM member WHERE member_no = 'M0092' ORDER BY id LIMIT 1), '罗嘉良', 25, '现金', '已支付', 'aaa', '', '2026-11-29 15:05:17'),
('SO20261129006', '商品零售', (SELECT id FROM member WHERE member_no = 'M0093' ORDER BY id LIMIT 1), '潘玮柏', 12, '微信', '已支付', 'liu', '零售', '2026-11-29 16:44:02'),
('SO20261129007', '办卡', (SELECT id FROM member WHERE member_no = 'M0094' ORDER BY id LIMIT 1), '罗志祥', 599, '银行卡', '已支付', 'jie', '', '2026-11-29 18:12:39'),
('SO20261129008', '买课', (SELECT id FROM member WHERE member_no = 'M0095' ORDER BY id LIMIT 1), '杨宗纬', 3000, '微信', '已支付', 'liu', '私教课包', '2026-11-29 19:38:26'),
('SO20261129009', '散客门票', NULL, '', 59, '支付宝', '已支付', 'admin', '散客前台购票', '2026-11-29 20:15:50'),
('SO20261129010', '综合', (SELECT id FROM member WHERE member_no = 'M0097' ORDER BY id LIMIT 1), '萧敬腾', 308, '微信', '已支付', 'jie', '综合订单', '2026-11-29 21:03:11'),
('SO20261202001', '商品零售', (SELECT id FROM member WHERE member_no = 'M0098' ORDER BY id LIMIT 1), '苏见信', 3, '微信', '已支付', 'jie', '', '2026-12-02 09:15:23'),
('SO20261202002', '商品零售', (SELECT id FROM member WHERE member_no = 'M0099' ORDER BY id LIMIT 1), '吴克群', 8, '微信', '已支付', 'liu', '', '2026-12-02 10:32:41'),
('SO20261202003', '商品零售', (SELECT id FROM member WHERE member_no = 'M0100' ORDER BY id LIMIT 1), '光良', 15, '支付宝', '已支付', 'jie', '零售', '2026-12-02 11:47:08'),
('SO20261202004', '商品零售', (SELECT id FROM member WHERE member_no = 'M0101' ORDER BY id LIMIT 1), '品冠', 6, '微信', '已支付', 'aaa', '', '2026-12-02 13:20:55'),
('SO20261202005', '商品零售', (SELECT id FROM member WHERE member_no = 'M0102' ORDER BY id LIMIT 1), '阿杜', 25, '现金', '已支付', 'liu', '', '2026-12-02 15:05:17'),
('SO20261202006', '商品零售', (SELECT id FROM member WHERE member_no = 'M0103' ORDER BY id LIMIT 1), '温兆伦', 12, '微信', '已支付', 'jie', '零售', '2026-12-02 16:44:02'),
('SO20261202007', '办卡', (SELECT id FROM member WHERE member_no = 'M0104' ORDER BY id LIMIT 1), '陶大宇', 39, '银行卡', '已支付', 'liu', '办卡', '2026-12-02 18:12:39'),
('SO20261202008', '买课', (SELECT id FROM member WHERE member_no = 'M0105' ORDER BY id LIMIT 1), '郭晋安', 3000, '微信', '已支付', 'admin', '私教课包', '2026-12-02 19:38:26'),
('SO20261202009', '散客门票', NULL, '', 39, '支付宝', '已支付', 'jie', '散客前台购票', '2026-12-02 20:15:50'),
('SO20261202010', '综合', (SELECT id FROM member WHERE member_no = 'M0107' ORDER BY id LIMIT 1), '谢君豪', 77, '微信', '已支付', 'liu', '综合订单', '2026-12-02 21:03:11'),
('SO20261205001', '商品零售', (SELECT id FROM member WHERE member_no = 'M0108' ORDER BY id LIMIT 1), '林家栋', 3, '微信', '已支付', 'liu', '', '2026-12-05 09:15:23'),
('SO20261205002', '商品零售', (SELECT id FROM member WHERE member_no = 'M0109' ORDER BY id LIMIT 1), '姜皓文', 8, '微信', '已支付', 'jie', '', '2026-12-05 10:32:41'),
('SO20261205003', '商品零售', (SELECT id FROM member WHERE member_no = 'M0110' ORDER BY id LIMIT 1), '方中信', 15, '支付宝', '已支付', 'aaa', '零售', '2026-12-05 11:47:08'),
('SO20261205004', '商品零售', (SELECT id FROM member WHERE member_no = 'M0111' ORDER BY id LIMIT 1), '陈展鹏', 6, '微信', '已支付', 'liu', '', '2026-12-05 13:20:55'),
('SO20261205005', '商品零售', (SELECT id FROM member WHERE member_no = 'M0112' ORDER BY id LIMIT 1), '王浩信', 25, '现金', '已支付', 'jie', '', '2026-12-05 15:05:17'),
('SO20261205006', '商品零售', (SELECT id FROM member WHERE member_no = 'M0113' ORDER BY id LIMIT 1), '周华健', 12, '微信', '已支付', 'liu', '零售', '2026-12-05 16:44:02'),
('SO20261205007', '办卡', (SELECT id FROM member WHERE member_no = 'M0114' ORDER BY id LIMIT 1), '李宗盛', 299, '银行卡', '已支付', 'admin', '', '2026-12-05 18:12:39'),
('SO20261205008', '买课', (SELECT id FROM member WHERE member_no = 'M0115' ORDER BY id LIMIT 1), '罗大佑', 3000, '微信', '已支付', 'jie', '私教课包', '2026-12-05 19:38:26'),
('SO20261205009', '散客门票', NULL, '', 49, '支付宝', '已支付', 'liu', '散客前台购票', '2026-12-05 20:15:50'),
('SO20261205010', '综合', (SELECT id FROM member WHERE member_no = 'M0117' ORDER BY id LIMIT 1), '齐秦', 315, '微信', '已支付', 'jie', '综合订单', '2026-12-05 21:03:11'),
('SO20261208001', '商品零售', (SELECT id FROM member WHERE member_no = 'M0118' ORDER BY id LIMIT 1), '张宇', 3, '微信', '已支付', 'jie', '', '2026-12-08 09:15:23'),
('SO20261208002', '商品零售', (SELECT id FROM member WHERE member_no = 'M0119' ORDER BY id LIMIT 1), '赵传', 8, '微信', '已支付', 'aaa', '', '2026-12-08 10:32:41'),
('SO20261208003', '商品零售', (SELECT id FROM member WHERE member_no = 'M0120' ORDER BY id LIMIT 1), '伍佰', 15, '支付宝', '已支付', 'liu', '零售', '2026-12-08 11:47:08'),
('SO20261208004', '商品零售', (SELECT id FROM member WHERE member_no = 'M0121' ORDER BY id LIMIT 1), '姜育恒', 6, '微信', '已支付', 'jie', '', '2026-12-08 13:20:55'),
('SO20261208005', '商品零售', (SELECT id FROM member WHERE member_no = 'M0122' ORDER BY id LIMIT 1), '王杰', 25, '现金', '已支付', 'liu', '', '2026-12-08 15:05:17'),
('SO20261208006', '商品零售', (SELECT id FROM member WHERE member_no = 'M0123' ORDER BY id LIMIT 1), '童安格', 12, '微信', '已支付', 'admin', '零售', '2026-12-08 16:44:02'),
('SO20261208007', '办卡', (SELECT id FROM member WHERE member_no = 'M0124' ORDER BY id LIMIT 1), '周治平', 799, '银行卡', '已支付', 'jie', '', '2026-12-08 18:12:39'),
('SO20261208008', '买课', (SELECT id FROM member WHERE member_no = 'M0125' ORDER BY id LIMIT 1), '黄品源', 3000, '微信', '已支付', 'liu', '私教课包', '2026-12-08 19:38:26'),
('SO20261208009', '散客门票', NULL, '', 59, '支付宝', '已支付', 'jie', '散客前台购票', '2026-12-08 20:15:50'),
('SO20261208010', '综合', (SELECT id FROM member WHERE member_no = 'M0127' ORDER BY id LIMIT 1), '孟庭苇', 640, '微信', '已支付', 'liu', '综合订单', '2026-12-08 21:03:11'),
('SO20261211001', '商品零售', (SELECT id FROM member WHERE member_no = 'M0008' ORDER BY id LIMIT 1), '刘德华', 3, '微信', '已支付', 'aaa', '', '2026-12-11 09:15:23'),
('SO20261211002', '商品零售', (SELECT id FROM member WHERE member_no = 'M0009' ORDER BY id LIMIT 1), '郭富城', 8, '微信', '已支付', 'liu', '', '2026-12-11 10:32:41'),
('SO20261211003', '商品零售', (SELECT id FROM member WHERE member_no = 'M0010' ORDER BY id LIMIT 1), '张学友', 15, '支付宝', '已支付', 'jie', '零售', '2026-12-11 11:47:08'),
('SO20261211004', '商品零售', (SELECT id FROM member WHERE member_no = 'M0011' ORDER BY id LIMIT 1), '黎明', 6, '微信', '已支付', 'liu', '', '2026-12-11 13:20:55'),
('SO20261211005', '商品零售', (SELECT id FROM member WHERE member_no = 'M0012' ORDER BY id LIMIT 1), '周润发', 25, '现金', '已支付', 'admin', '', '2026-12-11 15:05:17'),
('SO20261211006', '商品零售', (SELECT id FROM member WHERE member_no = 'M0013' ORDER BY id LIMIT 1), '梁朝伟', 12, '微信', '已支付', 'jie', '零售', '2026-12-11 16:44:02'),
('SO20261211007', '办卡', (SELECT id FROM member WHERE member_no = 'M0014' ORDER BY id LIMIT 1), '吴彦祖', 2399, '银行卡', '已支付', 'liu', '办卡', '2026-12-11 18:12:39'),
('SO20261211008', '买课', (SELECT id FROM member WHERE member_no = 'M0015' ORDER BY id LIMIT 1), '古天乐', 3000, '微信', '已支付', 'jie', '私教课包', '2026-12-11 19:38:26'),
('SO20261211009', '散客门票', NULL, '', 39, '支付宝', '已支付', 'liu', '散客前台购票', '2026-12-11 20:15:50'),
('SO20261211010', '综合', (SELECT id FROM member WHERE member_no = 'M0017' ORDER BY id LIMIT 1), '刘青云', 2438, '微信', '已支付', 'jie', '综合订单', '2026-12-11 21:03:11'),
('SO20261214001', '商品零售', (SELECT id FROM member WHERE member_no = 'M0018' ORDER BY id LIMIT 1), '谢霆锋', 3, '微信', '已支付', 'liu', '', '2026-12-14 09:15:23'),
('SO20261214002', '商品零售', (SELECT id FROM member WHERE member_no = 'M0019' ORDER BY id LIMIT 1), '陈奕迅', 8, '微信', '已支付', 'jie', '', '2026-12-14 10:32:41'),
('SO20261214003', '商品零售', (SELECT id FROM member WHERE member_no = 'M0020' ORDER BY id LIMIT 1), '周杰伦', 15, '支付宝', '已支付', 'liu', '零售', '2026-12-14 11:47:08'),
('SO20261214004', '商品零售', (SELECT id FROM member WHERE member_no = 'M0021' ORDER BY id LIMIT 1), '王力宏', 6, '微信', '已支付', 'admin', '', '2026-12-14 13:20:55'),
('SO20261214005', '商品零售', (SELECT id FROM member WHERE member_no = 'M0022' ORDER BY id LIMIT 1), '任贤齐', 25, '现金', '已支付', 'jie', '', '2026-12-14 15:05:17'),
('SO20261214006', '商品零售', (SELECT id FROM member WHERE member_no = 'M0023' ORDER BY id LIMIT 1), '张信哲', 12, '微信', '已支付', 'liu', '零售', '2026-12-14 16:44:02'),
('SO20261214007', '办卡', (SELECT id FROM member WHERE member_no = 'M0024' ORDER BY id LIMIT 1), '林志颖', 599, '银行卡', '已支付', 'jie', '', '2026-12-14 18:12:39'),
('SO20261214008', '买课', (SELECT id FROM member WHERE member_no = 'M0025' ORDER BY id LIMIT 1), '苏有朋', 3000, '微信', '已支付', 'liu', '私教课包', '2026-12-14 19:38:26'),
('SO20261214009', '散客门票', NULL, '', 49, '支付宝', '已支付', 'jie', '散客前台购票', '2026-12-14 20:15:50'),
('SO20261214010', '综合', (SELECT id FROM member WHERE member_no = 'M0027' ORDER BY id LIMIT 1), '言承旭', 308, '微信', '已支付', 'aaa', '综合订单', '2026-12-14 21:03:11'),
('SO20261216001', '商品零售', (SELECT id FROM member WHERE member_no = 'M0028' ORDER BY id LIMIT 1), '张曼玉', 3, '微信', '已支付', 'jie', '', '2026-12-16 09:15:23'),
('SO20261216002', '商品零售', (SELECT id FROM member WHERE member_no = 'M0029' ORDER BY id LIMIT 1), '林青霞', 8, '微信', '已支付', 'liu', '', '2026-12-16 10:32:41'),
('SO20261216003', '商品零售', (SELECT id FROM member WHERE member_no = 'M0030' ORDER BY id LIMIT 1), '王祖贤', 15, '支付宝', '已支付', 'admin', '零售', '2026-12-16 11:47:08'),
('SO20261216004', '商品零售', (SELECT id FROM member WHERE member_no = 'M0031' ORDER BY id LIMIT 1), '关之琳', 6, '微信', '已支付', 'jie', '', '2026-12-16 13:20:55'),
('SO20261216005', '商品零售', (SELECT id FROM member WHERE member_no = 'M0032' ORDER BY id LIMIT 1), '李嘉欣', 25, '现金', '已支付', 'liu', '', '2026-12-16 15:05:17'),
('SO20261216006', '商品零售', (SELECT id FROM member WHERE member_no = 'M0033' ORDER BY id LIMIT 1), '周慧敏', 12, '微信', '已支付', 'jie', '零售', '2026-12-16 16:44:02'),
('SO20261216007', '办卡', (SELECT id FROM member WHERE member_no = 'M0034' ORDER BY id LIMIT 1), '邱淑贞', 39, '银行卡', '已支付', 'liu', '', '2026-12-16 18:12:39'),
('SO20261216008', '买课', (SELECT id FROM member WHERE member_no = 'M0035' ORDER BY id LIMIT 1), '张敏', 3000, '微信', '已支付', 'jie', '私教课包', '2026-12-16 19:38:26'),
('SO20261216009', '散客门票', NULL, '', 59, '支付宝', '已支付', 'aaa', '散客前台购票', '2026-12-16 20:15:50'),
('SO20261216010', '综合', (SELECT id FROM member WHERE member_no = 'M0037' ORDER BY id LIMIT 1), '蔡少芬', 77, '微信', '已支付', 'liu', '综合订单', '2026-12-16 21:03:11'),
('SO20261218001', '商品零售', (SELECT id FROM member WHERE member_no = 'M0038' ORDER BY id LIMIT 1), '袁咏仪', 3, '微信', '已支付', 'liu', '', '2026-12-18 09:15:23'),
('SO20261218002', '商品零售', (SELECT id FROM member WHERE member_no = 'M0039' ORDER BY id LIMIT 1), '李若彤', 8, '微信', '已支付', 'admin', '', '2026-12-18 10:32:41'),
('SO20261218003', '商品零售', (SELECT id FROM member WHERE member_no = 'M0040' ORDER BY id LIMIT 1), '温碧霞', 15, '支付宝', '已支付', 'jie', '零售', '2026-12-18 11:47:08'),
('SO20261218004', '商品零售', (SELECT id FROM member WHERE member_no = 'M0041' ORDER BY id LIMIT 1), '赵雅芝', 6, '微信', '已支付', 'liu', '', '2026-12-18 13:20:55'),
('SO20261218005', '商品零售', (SELECT id FROM member WHERE member_no = 'M0042' ORDER BY id LIMIT 1), '米雪', 25, '现金', '已支付', 'jie', '', '2026-12-18 15:05:17'),
('SO20261218006', '商品零售', (SELECT id FROM member WHERE member_no = 'M0043' ORDER BY id LIMIT 1), '宣萱', 12, '微信', '已支付', 'liu', '零售', '2026-12-18 16:44:02'),
('SO20261218007', '办卡', (SELECT id FROM member WHERE member_no = 'M0044' ORDER BY id LIMIT 1), '佘诗曼', 299, '银行卡', '已支付', 'jie', '办卡', '2026-12-18 18:12:39'),
('SO20261218008', '买课', (SELECT id FROM member WHERE member_no = 'M0045' ORDER BY id LIMIT 1), '胡杏儿', 3000, '微信', '已支付', 'aaa', '私教课包', '2026-12-18 19:38:26'),
('SO20261218009', '散客门票', NULL, '', 39, '支付宝', '已支付', 'liu', '散客前台购票', '2026-12-18 20:15:50'),
('SO20261218010', '综合', (SELECT id FROM member WHERE member_no = 'M0047' ORDER BY id LIMIT 1), '杨千嬅', 315, '微信', '已支付', 'jie', '综合订单', '2026-12-18 21:03:11'),
('SO20261220001', '商品零售', (SELECT id FROM member WHERE member_no = 'M0048' ORDER BY id LIMIT 1), '蔡依林', 3, '微信', '已支付', 'admin', '', '2026-12-20 09:15:23'),
('SO20261220002', '商品零售', (SELECT id FROM member WHERE member_no = 'M0049' ORDER BY id LIMIT 1), '萧亚轩', 8, '微信', '已支付', 'jie', '', '2026-12-20 10:32:41'),
('SO20261220003', '商品零售', (SELECT id FROM member WHERE member_no = 'M0050' ORDER BY id LIMIT 1), '王心凌', 15, '支付宝', '已支付', 'liu', '零售', '2026-12-20 11:47:08'),
('SO20261220004', '商品零售', (SELECT id FROM member WHERE member_no = 'M0051' ORDER BY id LIMIT 1), '张韶涵', 6, '微信', '已支付', 'jie', '', '2026-12-20 13:20:55'),
('SO20261220005', '商品零售', (SELECT id FROM member WHERE member_no = 'M0052' ORDER BY id LIMIT 1), '杨丞琳', 25, '现金', '已支付', 'liu', '', '2026-12-20 15:05:17'),
('SO20261220006', '商品零售', (SELECT id FROM member WHERE member_no = 'M0053' ORDER BY id LIMIT 1), '徐若瑄', 12, '微信', '已支付', 'jie', '零售', '2026-12-20 16:44:02'),
('SO20261220007', '办卡', (SELECT id FROM member WHERE member_no = 'M0054' ORDER BY id LIMIT 1), '林心如', 799, '银行卡', '已支付', 'aaa', '', '2026-12-20 18:12:39'),
('SO20261220008', '买课', (SELECT id FROM member WHERE member_no = 'M0055' ORDER BY id LIMIT 1), '贾静雯', 3000, '微信', '已支付', 'liu', '私教课包', '2026-12-20 19:38:26'),
('SO20261220009', '散客门票', NULL, '', 49, '支付宝', '已支付', 'jie', '散客前台购票', '2026-12-20 20:15:50'),
('SO20261220010', '综合', (SELECT id FROM member WHERE member_no = 'M0057' ORDER BY id LIMIT 1), '徐熙媛', 640, '微信', '已支付', 'liu', '综合订单', '2026-12-20 21:03:11'),
('SO20261222001', '商品零售', (SELECT id FROM member WHERE member_no = 'M0058' ORDER BY id LIMIT 1), '徐熙娣', 3, '微信', '已支付', 'jie', '', '2026-12-22 09:15:23'),
('SO20261222002', '商品零售', (SELECT id FROM member WHERE member_no = 'M0059' ORDER BY id LIMIT 1), '舒淇', 8, '微信', '已支付', 'liu', '', '2026-12-22 10:32:41'),
('SO20261222003', '商品零售', (SELECT id FROM member WHERE member_no = 'M0060' ORDER BY id LIMIT 1), '莫文蔚', 15, '支付宝', '已支付', 'jie', '零售', '2026-12-22 11:47:08'),
('SO20261222004', '商品零售', (SELECT id FROM member WHERE member_no = 'M0061' ORDER BY id LIMIT 1), '张柏芝', 6, '微信', '已支付', 'liu', '', '2026-12-22 13:20:55'),
('SO20261222005', '商品零售', (SELECT id FROM member WHERE member_no = 'M0062' ORDER BY id LIMIT 1), '邓紫棋', 25, '现金', '已支付', 'jie', '', '2026-12-22 15:05:17'),
('SO20261222006', '商品零售', (SELECT id FROM member WHERE member_no = 'M0063' ORDER BY id LIMIT 1), '容祖儿', 12, '微信', '已支付', 'aaa', '零售', '2026-12-22 16:44:02'),
('SO20261222007', '办卡', (SELECT id FROM member WHERE member_no = 'M0064' ORDER BY id LIMIT 1), '蔡卓妍', 2399, '银行卡', '已支付', 'liu', '', '2026-12-22 18:12:39'),
('SO20261222008', '买课', (SELECT id FROM member WHERE member_no = 'M0065' ORDER BY id LIMIT 1), '钟欣潼', 3000, '微信', '已支付', 'jie', '私教课包', '2026-12-22 19:38:26'),
('SO20261222009', '散客门票', NULL, '', 59, '支付宝', '已支付', 'liu', '散客前台购票', '2026-12-22 20:15:50'),
('SO20261222010', '综合', (SELECT id FROM member WHERE member_no = 'M0067' ORDER BY id LIMIT 1), '范玮琪', 2438, '微信', '已支付', 'admin', '综合订单', '2026-12-22 21:03:11'),
('SO20261223001', '商品零售', (SELECT id FROM member WHERE member_no = 'M0068' ORDER BY id LIMIT 1), '李克勤', 3, '微信', '已支付', 'liu', '', '2026-12-23 09:15:23'),
('SO20261223002', '商品零售', (SELECT id FROM member WHERE member_no = 'M0069' ORDER BY id LIMIT 1), '谭咏麟', 8, '微信', '已支付', 'jie', '', '2026-12-23 10:32:41'),
('SO20261223003', '商品零售', (SELECT id FROM member WHERE member_no = 'M0070' ORDER BY id LIMIT 1), '古巨基', 15, '支付宝', '已支付', 'liu', '零售', '2026-12-23 11:47:08'),
('SO20261223004', '商品零售', (SELECT id FROM member WHERE member_no = 'M0071' ORDER BY id LIMIT 1), '张敬轩', 6, '微信', '已支付', 'jie', '', '2026-12-23 13:20:55'),
('SO20261223005', '商品零售', (SELECT id FROM member WHERE member_no = 'M0072' ORDER BY id LIMIT 1), '侧田', 25, '现金', '已支付', 'aaa', '', '2026-12-23 15:05:17'),
('SO20261223006', '商品零售', (SELECT id FROM member WHERE member_no = 'M0073' ORDER BY id LIMIT 1), '陈小春', 12, '微信', '已支付', 'liu', '零售', '2026-12-23 16:44:02'),
('SO20261223007', '办卡', (SELECT id FROM member WHERE member_no = 'M0074' ORDER BY id LIMIT 1), '郑伊健', 599, '银行卡', '已支付', 'jie', '办卡', '2026-12-23 18:12:39'),
('SO20261223008', '买课', (SELECT id FROM member WHERE member_no = 'M0075' ORDER BY id LIMIT 1), '张智霖', 3000, '微信', '已支付', 'liu', '私教课包', '2026-12-23 19:38:26'),
('SO20261223009', '散客门票', NULL, '', 39, '支付宝', '已支付', 'admin', '散客前台购票', '2026-12-23 20:15:50'),
('SO20261223010', '综合', (SELECT id FROM member WHERE member_no = 'M0077' ORDER BY id LIMIT 1), '黄宗泽', 308, '微信', '已支付', 'jie', '综合订单', '2026-12-23 21:03:11'),
('SO20261224001', '商品零售', (SELECT id FROM member WHERE member_no = 'M0078' ORDER BY id LIMIT 1), '吴卓羲', 3, '微信', '已支付', 'jie', '', '2026-12-24 09:15:23'),
('SO20261224002', '商品零售', (SELECT id FROM member WHERE member_no = 'M0079' ORDER BY id LIMIT 1), '马国明', 8, '微信', '已支付', 'liu', '', '2026-12-24 10:32:41'),
('SO20261224003', '商品零售', (SELECT id FROM member WHERE member_no = 'M0080' ORDER BY id LIMIT 1), '陈豪', 15, '支付宝', '已支付', 'jie', '零售', '2026-12-24 11:47:08'),
('SO20261224004', '商品零售', (SELECT id FROM member WHERE member_no = 'M0081' ORDER BY id LIMIT 1), '欧阳震华', 6, '微信', '已支付', 'aaa', '', '2026-12-24 13:20:55'),
('SO20261224005', '商品零售', (SELECT id FROM member WHERE member_no = 'M0082' ORDER BY id LIMIT 1), '林保怡', 25, '现金', '已支付', 'liu', '', '2026-12-24 15:05:17'),
('SO20261224006', '商品零售', (SELECT id FROM member WHERE member_no = 'M0083' ORDER BY id LIMIT 1), '黄子华', 12, '微信', '已支付', 'jie', '零售', '2026-12-24 16:44:02'),
('SO20261224007', '办卡', (SELECT id FROM member WHERE member_no = 'M0084' ORDER BY id LIMIT 1), '许志安', 39, '银行卡', '已支付', 'liu', '', '2026-12-24 18:12:39'),
('SO20261224008', '买课', (SELECT id FROM member WHERE member_no = 'M0085' ORDER BY id LIMIT 1), '苏永康', 3000, '微信', '已支付', 'admin', '私教课包', '2026-12-24 19:38:26'),
('SO20261224009', '散客门票', NULL, '', 49, '支付宝', '已支付', 'jie', '散客前台购票', '2026-12-24 20:15:50'),
('SO20261224010', '综合', (SELECT id FROM member WHERE member_no = 'M0087' ORDER BY id LIMIT 1), '郑中基', 77, '微信', '已支付', 'liu', '综合订单', '2026-12-24 21:03:11');

-- ----------------------------
-- 四、入场核销记录表 check_in_record: 120 条
--    会员核销 70 条（最后 8 条 check_out_time 为 NULL, 表示在场）
--    散客门票 50 条（水浒传人物, member_id 为 NULL）
-- ----------------------------
INSERT INTO check_in_record (member_id, member_name, member_no, phone, entry_type, card_type, remaining_times, amount, pay_method, operator, check_in_time, check_out_time, check_out_operator, remark) VALUES
((SELECT id FROM member WHERE member_no = 'M0008' ORDER BY id LIMIT 1), '刘德华', 'M0008', '13800011008', '会员核销', '年卡', 0, 0, '', 'liu', '2026-12-01 08:12:00', '2026-12-01 09:40:00', 'liu', ''),
((SELECT id FROM member WHERE member_no = 'M0009' ORDER BY id LIMIT 1), '郭富城', 'M0009', '13900011009', '会员核销', '年卡', 0, 0, '', 'jie', '2026-12-02 10:35:00', '2026-12-02 12:05:00', 'jie', ''),
((SELECT id FROM member WHERE member_no = 'M0010' ORDER BY id LIMIT 1), '张学友', 'M0010', '13600011010', '会员核销', '年卡', 0, 0, '', 'aaa', '2026-12-03 13:50:00', '2026-12-03 15:20:00', 'aaa', ''),
((SELECT id FROM member WHERE member_no = 'M0011' ORDER BY id LIMIT 1), '黎明', 'M0011', '13500011011', '会员核销', '年卡', 0, 0, '', 'liu', '2026-12-05 17:05:00', '2026-12-05 18:30:00', 'liu', ''),
((SELECT id FROM member WHERE member_no = 'M0012' ORDER BY id LIMIT 1), '周润发', 'M0012', '15800011012', '会员核销', '年卡', 0, 0, '', 'jie', '2026-12-06 19:22:00', '2026-12-06 20:50:00', 'jie', ''),
((SELECT id FROM member WHERE member_no = 'M0013' ORDER BY id LIMIT 1), '梁朝伟', 'M0013', '15000011013', '会员核销', '年卡', 0, 0, '', 'aaa', '2026-12-08 08:12:00', '2026-12-08 09:40:00', 'aaa', ''),
((SELECT id FROM member WHERE member_no = 'M0014' ORDER BY id LIMIT 1), '吴彦祖', 'M0014', '18600011014', '会员核销', '年卡', 0, 0, '', 'liu', '2026-12-09 10:35:00', '2026-12-09 12:05:00', 'liu', ''),
((SELECT id FROM member WHERE member_no = 'M0015' ORDER BY id LIMIT 1), '古天乐', 'M0015', '13700011015', '会员核销', '年卡', 0, 0, '', 'jie', '2026-12-10 13:50:00', '2026-12-10 15:20:00', 'jie', ''),
((SELECT id FROM member WHERE member_no = 'M0016' ORDER BY id LIMIT 1), '张家辉', 'M0016', '15900011016', '会员核销', '年卡', 0, 0, '', 'aaa', '2026-12-12 17:05:00', '2026-12-12 18:30:00', 'aaa', ''),
((SELECT id FROM member WHERE member_no = 'M0017' ORDER BY id LIMIT 1), '刘青云', 'M0017', '13800011017', '会员核销', '年卡', 0, 0, '', 'liu', '2026-12-13 19:22:00', '2026-12-13 20:50:00', 'liu', ''),
((SELECT id FROM member WHERE member_no = 'M0018' ORDER BY id LIMIT 1), '谢霆锋', 'M0018', '13900011018', '会员核销', '年卡', 0, 0, '', 'jie', '2026-12-15 08:12:00', '2026-12-15 09:40:00', 'jie', ''),
((SELECT id FROM member WHERE member_no = 'M0019' ORDER BY id LIMIT 1), '陈奕迅', 'M0019', '13600011019', '会员核销', '年卡', 0, 0, '', 'aaa', '2026-12-16 10:35:00', '2026-12-16 12:05:00', 'aaa', ''),
((SELECT id FROM member WHERE member_no = 'M0020' ORDER BY id LIMIT 1), '周杰伦', 'M0020', '13500011020', '会员核销', '年卡', 0, 0, '', 'liu', '2026-12-17 13:50:00', '2026-12-17 15:20:00', 'liu', ''),
((SELECT id FROM member WHERE member_no = 'M0021' ORDER BY id LIMIT 1), '王力宏', 'M0021', '15800011021', '会员核销', '年卡', 0, 0, '', 'jie', '2026-12-19 17:05:00', '2026-12-19 18:30:00', 'jie', ''),
((SELECT id FROM member WHERE member_no = 'M0022' ORDER BY id LIMIT 1), '任贤齐', 'M0022', '15000011022', '会员核销', '年卡', 0, 0, '', 'aaa', '2026-12-01 19:22:00', '2026-12-01 20:50:00', 'aaa', ''),
((SELECT id FROM member WHERE member_no = 'M0023' ORDER BY id LIMIT 1), '张信哲', 'M0023', '18600011023', '会员核销', '年卡', 0, 0, '', 'liu', '2026-12-02 08:12:00', '2026-12-02 09:40:00', 'liu', ''),
((SELECT id FROM member WHERE member_no = 'M0024' ORDER BY id LIMIT 1), '林志颖', 'M0024', '13700011024', '会员核销', '年卡', 0, 0, '', 'jie', '2026-12-03 10:35:00', '2026-12-03 12:05:00', 'jie', ''),
((SELECT id FROM member WHERE member_no = 'M0025' ORDER BY id LIMIT 1), '苏有朋', 'M0025', '15900011025', '会员核销', '年卡', 0, 0, '', 'aaa', '2026-12-05 13:50:00', '2026-12-05 15:20:00', 'aaa', ''),
((SELECT id FROM member WHERE member_no = 'M0026' ORDER BY id LIMIT 1), '吴奇隆', 'M0026', '13800011026', '会员核销', '年卡', 0, 0, '', 'liu', '2026-12-06 17:05:00', '2026-12-06 18:30:00', 'liu', ''),
((SELECT id FROM member WHERE member_no = 'M0027' ORDER BY id LIMIT 1), '言承旭', 'M0027', '13900011027', '会员核销', '年卡', 0, 0, '', 'jie', '2026-12-08 19:22:00', '2026-12-08 20:50:00', 'jie', ''),
((SELECT id FROM member WHERE member_no = 'M0028' ORDER BY id LIMIT 1), '张曼玉', 'M0028', '13600011028', '会员核销', '季卡', 0, 0, '', 'aaa', '2026-12-09 08:12:00', '2026-12-09 09:40:00', 'aaa', ''),
((SELECT id FROM member WHERE member_no = 'M0029' ORDER BY id LIMIT 1), '林青霞', 'M0029', '13500011029', '会员核销', '季卡', 0, 0, '', 'liu', '2026-12-10 10:35:00', '2026-12-10 12:05:00', 'liu', ''),
((SELECT id FROM member WHERE member_no = 'M0030' ORDER BY id LIMIT 1), '王祖贤', 'M0030', '15800011030', '会员核销', '季卡', 0, 0, '', 'jie', '2026-12-12 13:50:00', '2026-12-12 15:20:00', 'jie', ''),
((SELECT id FROM member WHERE member_no = 'M0031' ORDER BY id LIMIT 1), '关之琳', 'M0031', '15000011031', '会员核销', '季卡', 0, 0, '', 'aaa', '2026-12-13 17:05:00', '2026-12-13 18:30:00', 'aaa', ''),
((SELECT id FROM member WHERE member_no = 'M0032' ORDER BY id LIMIT 1), '李嘉欣', 'M0032', '18600011032', '会员核销', '季卡', 0, 0, '', 'liu', '2026-12-15 19:22:00', '2026-12-15 20:50:00', 'liu', ''),
((SELECT id FROM member WHERE member_no = 'M0033' ORDER BY id LIMIT 1), '周慧敏', 'M0033', '13700011033', '会员核销', '季卡', 0, 0, '', 'jie', '2026-12-16 08:12:00', '2026-12-16 09:40:00', 'jie', ''),
((SELECT id FROM member WHERE member_no = 'M0034' ORDER BY id LIMIT 1), '邱淑贞', 'M0034', '15900011034', '会员核销', '季卡', 0, 0, '', 'aaa', '2026-12-17 10:35:00', '2026-12-17 12:05:00', 'aaa', ''),
((SELECT id FROM member WHERE member_no = 'M0035' ORDER BY id LIMIT 1), '张敏', 'M0035', '13800011035', '会员核销', '季卡', 0, 0, '', 'liu', '2026-12-19 13:50:00', '2026-12-19 15:20:00', 'liu', ''),
((SELECT id FROM member WHERE member_no = 'M0036' ORDER BY id LIMIT 1), '朱茵', 'M0036', '13900011036', '会员核销', '季卡', 0, 0, '', 'jie', '2026-12-01 17:05:00', '2026-12-01 18:30:00', 'jie', ''),
((SELECT id FROM member WHERE member_no = 'M0037' ORDER BY id LIMIT 1), '蔡少芬', 'M0037', '13600011037', '会员核销', '季卡', 0, 0, '', 'aaa', '2026-12-02 19:22:00', '2026-12-02 20:50:00', 'aaa', ''),
((SELECT id FROM member WHERE member_no = 'M0038' ORDER BY id LIMIT 1), '袁咏仪', 'M0038', '13500011038', '会员核销', '季卡', 0, 0, '', 'liu', '2026-12-03 08:12:00', '2026-12-03 09:40:00', 'liu', ''),
((SELECT id FROM member WHERE member_no = 'M0039' ORDER BY id LIMIT 1), '李若彤', 'M0039', '15800011039', '会员核销', '季卡', 0, 0, '', 'jie', '2026-12-05 10:35:00', '2026-12-05 12:05:00', 'jie', ''),
((SELECT id FROM member WHERE member_no = 'M0040' ORDER BY id LIMIT 1), '温碧霞', 'M0040', '15000011040', '会员核销', '季卡', 0, 0, '', 'aaa', '2026-12-06 13:50:00', '2026-12-06 15:20:00', 'aaa', ''),
((SELECT id FROM member WHERE member_no = 'M0041' ORDER BY id LIMIT 1), '赵雅芝', 'M0041', '18600011041', '会员核销', '季卡', 0, 0, '', 'liu', '2026-12-08 17:05:00', '2026-12-08 18:30:00', 'liu', ''),
((SELECT id FROM member WHERE member_no = 'M0042' ORDER BY id LIMIT 1), '米雪', 'M0042', '13700011042', '会员核销', '季卡', 0, 0, '', 'jie', '2026-12-09 19:22:00', '2026-12-09 20:50:00', 'jie', ''),
((SELECT id FROM member WHERE member_no = 'M0043' ORDER BY id LIMIT 1), '宣萱', 'M0043', '15900011043', '会员核销', '季卡', 0, 0, '', 'aaa', '2026-12-10 08:12:00', '2026-12-10 09:40:00', 'aaa', ''),
((SELECT id FROM member WHERE member_no = 'M0044' ORDER BY id LIMIT 1), '佘诗曼', 'M0044', '13800011044', '会员核销', '季卡', 0, 0, '', 'liu', '2026-12-12 10:35:00', '2026-12-12 12:05:00', 'liu', ''),
((SELECT id FROM member WHERE member_no = 'M0045' ORDER BY id LIMIT 1), '胡杏儿', 'M0045', '13900011045', '会员核销', '季卡', 0, 0, '', 'jie', '2026-12-13 13:50:00', '2026-12-13 15:20:00', 'jie', ''),
((SELECT id FROM member WHERE member_no = 'M0046' ORDER BY id LIMIT 1), '陈慧琳', 'M0046', '13600011046', '会员核销', '季卡', 0, 0, '', 'aaa', '2026-12-15 17:05:00', '2026-12-15 18:30:00', 'aaa', ''),
((SELECT id FROM member WHERE member_no = 'M0047' ORDER BY id LIMIT 1), '杨千嬅', 'M0047', '13500011047', '会员核销', '季卡', 0, 0, '', 'liu', '2026-12-16 19:22:00', '2026-12-16 20:50:00', 'liu', ''),
((SELECT id FROM member WHERE member_no = 'M0048' ORDER BY id LIMIT 1), '蔡依林', 'M0048', '15800011048', '会员核销', '月卡', 0, 0, '', 'jie', '2026-12-17 08:12:00', '2026-12-17 09:40:00', 'jie', ''),
((SELECT id FROM member WHERE member_no = 'M0049' ORDER BY id LIMIT 1), '萧亚轩', 'M0049', '15000011049', '会员核销', '月卡', 0, 0, '', 'aaa', '2026-12-19 10:35:00', '2026-12-19 12:05:00', 'aaa', ''),
((SELECT id FROM member WHERE member_no = 'M0050' ORDER BY id LIMIT 1), '王心凌', 'M0050', '18600011050', '会员核销', '月卡', 0, 0, '', 'liu', '2026-12-01 13:50:00', '2026-12-01 15:20:00', 'liu', ''),
((SELECT id FROM member WHERE member_no = 'M0051' ORDER BY id LIMIT 1), '张韶涵', 'M0051', '13700011051', '会员核销', '月卡', 0, 0, '', 'jie', '2026-12-02 17:05:00', '2026-12-02 18:30:00', 'jie', ''),
((SELECT id FROM member WHERE member_no = 'M0052' ORDER BY id LIMIT 1), '杨丞琳', 'M0052', '15900011052', '会员核销', '月卡', 0, 0, '', 'aaa', '2026-12-03 19:22:00', '2026-12-03 20:50:00', 'aaa', ''),
((SELECT id FROM member WHERE member_no = 'M0053' ORDER BY id LIMIT 1), '徐若瑄', 'M0053', '13800011053', '会员核销', '月卡', 0, 0, '', 'liu', '2026-12-05 08:12:00', '2026-12-05 09:40:00', 'liu', ''),
((SELECT id FROM member WHERE member_no = 'M0054' ORDER BY id LIMIT 1), '林心如', 'M0054', '13900011054', '会员核销', '月卡', 0, 0, '', 'jie', '2026-12-06 10:35:00', '2026-12-06 12:05:00', 'jie', ''),
((SELECT id FROM member WHERE member_no = 'M0055' ORDER BY id LIMIT 1), '贾静雯', 'M0055', '13600011055', '会员核销', '月卡', 0, 0, '', 'aaa', '2026-12-08 13:50:00', '2026-12-08 15:20:00', 'aaa', ''),
((SELECT id FROM member WHERE member_no = 'M0056' ORDER BY id LIMIT 1), '林志玲', 'M0056', '13500011056', '会员核销', '月卡', 0, 0, '', 'liu', '2026-12-09 17:05:00', '2026-12-09 18:30:00', 'liu', ''),
((SELECT id FROM member WHERE member_no = 'M0057' ORDER BY id LIMIT 1), '徐熙媛', 'M0057', '15800011057', '会员核销', '月卡', 0, 0, '', 'jie', '2026-12-10 19:22:00', '2026-12-10 20:50:00', 'jie', ''),
((SELECT id FROM member WHERE member_no = 'M0058' ORDER BY id LIMIT 1), '徐熙娣', 'M0058', '15000011058', '会员核销', '月卡', 0, 0, '', 'aaa', '2026-12-12 08:12:00', '2026-12-12 09:40:00', 'aaa', ''),
((SELECT id FROM member WHERE member_no = 'M0059' ORDER BY id LIMIT 1), '舒淇', 'M0059', '18600011059', '会员核销', '月卡', 0, 0, '', 'liu', '2026-12-13 10:35:00', '2026-12-13 12:05:00', 'liu', ''),
((SELECT id FROM member WHERE member_no = 'M0060' ORDER BY id LIMIT 1), '莫文蔚', 'M0060', '13700011060', '会员核销', '月卡', 0, 0, '', 'jie', '2026-12-15 13:50:00', '2026-12-15 15:20:00', 'jie', ''),
((SELECT id FROM member WHERE member_no = 'M0061' ORDER BY id LIMIT 1), '张柏芝', 'M0061', '15900011061', '会员核销', '月卡', 0, 0, '', 'aaa', '2026-12-16 17:05:00', '2026-12-16 18:30:00', 'aaa', ''),
((SELECT id FROM member WHERE member_no = 'M0062' ORDER BY id LIMIT 1), '邓紫棋', 'M0062', '13800011062', '会员核销', '月卡', 0, 0, '', 'liu', '2026-12-17 19:22:00', '2026-12-17 20:50:00', 'liu', ''),
((SELECT id FROM member WHERE member_no = 'M0063' ORDER BY id LIMIT 1), '容祖儿', 'M0063', '13900011063', '会员核销', '月卡', 0, 0, '', 'jie', '2026-12-19 08:12:00', '2026-12-19 09:40:00', 'jie', ''),
((SELECT id FROM member WHERE member_no = 'M0064' ORDER BY id LIMIT 1), '蔡卓妍', 'M0064', '13600011064', '会员核销', '月卡', 0, 0, '', 'aaa', '2026-12-01 10:35:00', '2026-12-01 12:05:00', 'aaa', ''),
((SELECT id FROM member WHERE member_no = 'M0065' ORDER BY id LIMIT 1), '钟欣潼', 'M0065', '13500011065', '会员核销', '月卡', 0, 0, '', 'liu', '2026-12-02 13:50:00', '2026-12-02 15:20:00', 'liu', ''),
((SELECT id FROM member WHERE member_no = 'M0066' ORDER BY id LIMIT 1), '范晓萱', 'M0066', '15800011066', '会员核销', '月卡', 0, 0, '', 'jie', '2026-12-03 17:05:00', '2026-12-03 18:30:00', 'jie', ''),
((SELECT id FROM member WHERE member_no = 'M0067' ORDER BY id LIMIT 1), '范玮琪', 'M0067', '15000011067', '会员核销', '月卡', 0, 0, '', 'aaa', '2026-12-05 19:22:00', '2026-12-05 20:50:00', 'aaa', ''),
((SELECT id FROM member WHERE member_no = 'M0068' ORDER BY id LIMIT 1), '李克勤', 'M0068', '18600011068', '会员核销', '次卡', 4, 0, '', 'liu', '2026-12-06 08:12:00', '2026-12-06 09:40:00', 'liu', ''),
((SELECT id FROM member WHERE member_no = 'M0069' ORDER BY id LIMIT 1), '谭咏麟', 'M0069', '13700011069', '会员核销', '次卡', 7, 0, '', 'jie', '2026-12-08 10:35:00', '2026-12-08 12:05:00', 'jie', ''),
((SELECT id FROM member WHERE member_no = 'M0070' ORDER BY id LIMIT 1), '古巨基', 'M0070', '15900011070', '会员核销', '次卡', 10, 0, '', 'aaa', '2026-12-09 13:50:00', NULL, '', '在场'),
((SELECT id FROM member WHERE member_no = 'M0071' ORDER BY id LIMIT 1), '张敬轩', 'M0071', '13800011071', '会员核销', '次卡', 3, 0, '', 'liu', '2026-12-10 17:05:00', NULL, '', '在场'),
((SELECT id FROM member WHERE member_no = 'M0072' ORDER BY id LIMIT 1), '侧田', 'M0072', '13900011072', '会员核销', '次卡', 6, 0, '', 'jie', '2026-12-12 19:22:00', NULL, '', '在场'),
((SELECT id FROM member WHERE member_no = 'M0073' ORDER BY id LIMIT 1), '陈小春', 'M0073', '13600011073', '会员核销', '次卡', 9, 0, '', 'aaa', '2026-12-13 08:12:00', NULL, '', '在场'),
((SELECT id FROM member WHERE member_no = 'M0074' ORDER BY id LIMIT 1), '郑伊健', 'M0074', '13500011074', '会员核销', '次卡', 2, 0, '', 'liu', '2026-12-15 10:35:00', NULL, '', '在场'),
((SELECT id FROM member WHERE member_no = 'M0075' ORDER BY id LIMIT 1), '张智霖', 'M0075', '15800011075', '会员核销', '次卡', 5, 0, '', 'jie', '2026-12-16 13:50:00', NULL, '', '在场'),
((SELECT id FROM member WHERE member_no = 'M0076' ORDER BY id LIMIT 1), '林峰', 'M0076', '15000011076', '会员核销', '次卡', 8, 0, '', 'aaa', '2026-12-17 17:05:00', NULL, '', '在场'),
((SELECT id FROM member WHERE member_no = 'M0077' ORDER BY id LIMIT 1), '黄宗泽', 'M0077', '18600011077', '会员核销', '次卡', 1, 0, '', 'liu', '2026-12-19 19:22:00', NULL, '', '在场'),
(NULL, '宋江', '', '', '散客门票', '', 0, 39, '微信', 'liu', '2026-12-06 09:20:00', '2026-12-06 11:00:00', 'liu', ''),
(NULL, '卢俊义', '', '', '散客门票', '', 0, 39, '支付宝', 'jie', '2026-12-08 12:40:00', '2026-12-08 14:15:00', 'jie', ''),
(NULL, '吴用', '', '', '散客门票', '', 0, 49, '微信', 'aaa', '2026-12-09 16:10:00', '2026-12-09 17:35:00', 'aaa', ''),
(NULL, '公孙胜', '', '', '散客门票', '', 0, 59, '现金', 'liu', '2026-12-10 19:45:00', '2026-12-10 21:00:00', 'liu', ''),
(NULL, '关胜', '', '', '散客门票', '', 0, 39, '银行卡', 'jie', '2026-12-12 09:20:00', '2026-12-12 11:00:00', 'jie', ''),
(NULL, '林冲', '', '', '散客门票', '', 0, 39, '微信', 'aaa', '2026-12-13 12:40:00', '2026-12-13 14:15:00', 'aaa', ''),
(NULL, '秦明', '', '', '散客门票', '', 0, 39, '支付宝', 'liu', '2026-12-15 16:10:00', '2026-12-15 17:35:00', 'liu', ''),
(NULL, '呼延灼', '', '', '散客门票', '', 0, 49, '微信', 'jie', '2026-12-16 19:45:00', '2026-12-16 21:00:00', 'jie', ''),
(NULL, '花荣', '', '', '散客门票', '', 0, 59, '现金', 'aaa', '2026-12-17 09:20:00', '2026-12-17 11:00:00', 'aaa', ''),
(NULL, '柴进', '', '', '散客门票', '', 0, 39, '银行卡', 'liu', '2026-12-19 12:40:00', '2026-12-19 14:15:00', 'liu', '体验客户'),
(NULL, '李应', '', '', '散客门票', '', 0, 39, '微信', 'jie', '2026-12-01 16:10:00', '2026-12-01 17:35:00', 'jie', ''),
(NULL, '朱仝', '', '', '散客门票', '', 0, 39, '支付宝', 'aaa', '2026-12-02 19:45:00', '2026-12-02 21:00:00', 'aaa', ''),
(NULL, '鲁智深', '', '', '散客门票', '', 0, 49, '微信', 'liu', '2026-12-03 09:20:00', '2026-12-03 11:00:00', 'liu', ''),
(NULL, '武松', '', '', '散客门票', '', 0, 59, '现金', 'jie', '2026-12-05 12:40:00', '2026-12-05 14:15:00', 'jie', ''),
(NULL, '董平', '', '', '散客门票', '', 0, 39, '银行卡', 'aaa', '2026-12-06 16:10:00', '2026-12-06 17:35:00', 'aaa', ''),
(NULL, '张清', '', '', '散客门票', '', 0, 39, '微信', 'liu', '2026-12-08 19:45:00', '2026-12-08 21:00:00', 'liu', ''),
(NULL, '杨志', '', '', '散客门票', '', 0, 39, '支付宝', 'jie', '2026-12-09 09:20:00', '2026-12-09 11:00:00', 'jie', ''),
(NULL, '徐宁', '', '', '散客门票', '', 0, 49, '微信', 'aaa', '2026-12-10 12:40:00', '2026-12-10 14:15:00', 'aaa', ''),
(NULL, '索超', '', '', '散客门票', '', 0, 59, '现金', 'liu', '2026-12-12 16:10:00', '2026-12-12 17:35:00', 'liu', ''),
(NULL, '戴宗', '', '', '散客门票', '', 0, 39, '银行卡', 'jie', '2026-12-13 19:45:00', '2026-12-13 21:00:00', 'jie', '体验客户'),
(NULL, '刘唐', '', '', '散客门票', '', 0, 39, '微信', 'aaa', '2026-12-15 09:20:00', '2026-12-15 11:00:00', 'aaa', ''),
(NULL, '李逵', '', '', '散客门票', '', 0, 39, '支付宝', 'liu', '2026-12-16 12:40:00', '2026-12-16 14:15:00', 'liu', ''),
(NULL, '史进', '', '', '散客门票', '', 0, 49, '微信', 'jie', '2026-12-17 16:10:00', '2026-12-17 17:35:00', 'jie', ''),
(NULL, '穆弘', '', '', '散客门票', '', 0, 59, '现金', 'aaa', '2026-12-19 19:45:00', '2026-12-19 21:00:00', 'aaa', ''),
(NULL, '雷横', '', '', '散客门票', '', 0, 39, '银行卡', 'liu', '2026-12-01 09:20:00', '2026-12-01 11:00:00', 'liu', ''),
(NULL, '李俊', '', '', '散客门票', '', 0, 39, '微信', 'jie', '2026-12-02 12:40:00', '2026-12-02 14:15:00', 'jie', ''),
(NULL, '阮小二', '', '', '散客门票', '', 0, 39, '支付宝', 'aaa', '2026-12-03 16:10:00', '2026-12-03 17:35:00', 'aaa', ''),
(NULL, '张横', '', '', '散客门票', '', 0, 49, '微信', 'liu', '2026-12-05 19:45:00', '2026-12-05 21:00:00', 'liu', ''),
(NULL, '阮小五', '', '', '散客门票', '', 0, 59, '现金', 'jie', '2026-12-06 09:20:00', '2026-12-06 11:00:00', 'jie', ''),
(NULL, '张顺', '', '', '散客门票', '', 0, 39, '银行卡', 'aaa', '2026-12-08 12:40:00', '2026-12-08 14:15:00', 'aaa', '体验客户'),
(NULL, '阮小七', '', '', '散客门票', '', 0, 39, '微信', 'liu', '2026-12-09 16:10:00', '2026-12-09 17:35:00', 'liu', ''),
(NULL, '杨雄', '', '', '散客门票', '', 0, 39, '支付宝', 'jie', '2026-12-10 19:45:00', '2026-12-10 21:00:00', 'jie', ''),
(NULL, '石秀', '', '', '散客门票', '', 0, 49, '微信', 'aaa', '2026-12-12 09:20:00', '2026-12-12 11:00:00', 'aaa', ''),
(NULL, '解珍', '', '', '散客门票', '', 0, 59, '现金', 'liu', '2026-12-13 12:40:00', '2026-12-13 14:15:00', 'liu', ''),
(NULL, '解宝', '', '', '散客门票', '', 0, 39, '银行卡', 'jie', '2026-12-15 16:10:00', '2026-12-15 17:35:00', 'jie', ''),
(NULL, '燕青', '', '', '散客门票', '', 0, 39, '微信', 'aaa', '2026-12-16 19:45:00', '2026-12-16 21:00:00', 'aaa', ''),
(NULL, '朱武', '', '', '散客门票', '', 0, 39, '支付宝', 'liu', '2026-12-17 09:20:00', '2026-12-17 11:00:00', 'liu', ''),
(NULL, '黄信', '', '', '散客门票', '', 0, 49, '微信', 'jie', '2026-12-19 12:40:00', '2026-12-19 14:15:00', 'jie', ''),
(NULL, '孙立', '', '', '散客门票', '', 0, 59, '现金', 'aaa', '2026-12-01 16:10:00', '2026-12-01 17:35:00', 'aaa', ''),
(NULL, '宣赞', '', '', '散客门票', '', 0, 39, '银行卡', 'liu', '2026-12-02 19:45:00', '2026-12-02 21:00:00', 'liu', '体验客户'),
(NULL, '郝思文', '', '', '散客门票', '', 0, 39, '微信', 'jie', '2026-12-03 09:20:00', '2026-12-03 11:00:00', 'jie', ''),
(NULL, '韩滔', '', '', '散客门票', '', 0, 39, '支付宝', 'aaa', '2026-12-05 12:40:00', '2026-12-05 14:15:00', 'aaa', ''),
(NULL, '彭玘', '', '', '散客门票', '', 0, 49, '微信', 'liu', '2026-12-06 16:10:00', '2026-12-06 17:35:00', 'liu', ''),
(NULL, '单廷圭', '', '', '散客门票', '', 0, 59, '现金', 'jie', '2026-12-08 19:45:00', '2026-12-08 21:00:00', 'jie', ''),
(NULL, '魏定国', '', '', '散客门票', '', 0, 39, '银行卡', 'aaa', '2026-12-09 09:20:00', '2026-12-09 11:00:00', 'aaa', ''),
(NULL, '萧让', '', '', '散客门票', '', 0, 39, '微信', 'liu', '2026-12-10 12:40:00', '2026-12-10 14:15:00', 'liu', ''),
(NULL, '裴宣', '', '', '散客门票', '', 0, 39, '支付宝', 'jie', '2026-12-12 16:10:00', '2026-12-12 17:35:00', 'jie', ''),
(NULL, '欧鹏', '', '', '散客门票', '', 0, 49, '微信', 'aaa', '2026-12-13 19:45:00', '2026-12-13 21:00:00', 'aaa', ''),
(NULL, '邓飞', '', '', '散客门票', '', 0, 59, '现金', 'liu', '2026-12-15 09:20:00', '2026-12-15 11:00:00', 'liu', ''),
(NULL, '燕顺', '', '', '散客门票', '', 0, 39, '银行卡', 'jie', '2026-12-16 12:40:00', '2026-12-16 14:15:00', 'jie', '体验客户');

-- ----------------------------
-- 五、课程/场地排课 course_booking: 14 条
-- ----------------------------
INSERT INTO course_booking (room_id, room_name, course_name, coach_name, booking_date, start_time, end_time, member_name, amount, status, remark, create_time) VALUES
((SELECT id FROM course_room WHERE name = '瑜伽室1号' ORDER BY id LIMIT 1), '瑜伽室1号', '哈他瑜伽', '陈志强', '2026-12-25', '09:00', '10:00', '蔡依林', 49, '已预约', '团课', '2026-12-24 20:30:00'),
((SELECT id FROM course_room WHERE name = '瑜伽室1号' ORDER BY id LIMIT 1), '瑜伽室1号', '流瑜伽', '林建华', '2026-12-25', '18:30', '19:30', '张曼玉', 49, '已预约', '', '2026-12-24 20:30:00'),
((SELECT id FROM course_room WHERE name = '瑜伽室1号' ORDER BY id LIMIT 1), '瑜伽室1号', '阴瑜伽', '黄国栋', '2026-12-26', '10:00', '11:00', '王祖贤', 49, '已预约', '', '2026-12-24 09:12:00'),
((SELECT id FROM course_room WHERE name = '瑜伽室1号' ORDER BY id LIMIT 1), '瑜伽室1号', '阿斯汤加瑜伽', '赵铁柱', '2026-12-27', '07:30', '08:30', '王心凌', 49, '已预约', '早课', '2026-12-24 09:13:00'),
((SELECT id FROM course_room WHERE name = '拳击房' ORDER BY id LIMIT 1), '拳击房', '拳击基础', '王志明', '2026-12-25', '14:00', '15:00', '谢霆锋', 59, '已预约', '', '2026-12-24 20:30:00'),
((SELECT id FROM course_room WHERE name = '拳击房' ORDER BY id LIMIT 1), '拳击房', '搏击塑形', '吴建军', '2026-12-26', '19:00', '20:00', '郭富城', 59, '已预约', '', '2026-12-24 09:15:00'),
((SELECT id FROM course_room WHERE name = '拳击房' ORDER BY id LIMIT 1), '拳击房', '泰拳体验', '张国豪', '2026-12-20', '16:00', '17:00', '周润发', 59, '已核销', '已上课', '2026-12-19 20:30:00'),
((SELECT id FROM course_room WHERE name = '拳击房' ORDER BY id LIMIT 1), '拳击房', '拳击提高', '刘天佑', '2026-12-18', '20:00', '21:00', '陈奕迅', 59, '已取消', '会员改期', '2026-12-17 20:30:00'),
((SELECT id FROM course_room WHERE name = '私教室' ORDER BY id LIMIT 1), '私教室', '增肌私教（1对1）', '李文杰', '2026-12-25', '11:00', '12:00', '周杰伦', 280, '已预约', '已购课包', '2026-12-24 20:30:00'),
((SELECT id FROM course_room WHERE name = '私教室' ORDER BY id LIMIT 1), '私教室', '减脂私教（1对1）', '周世豪', '2026-12-26', '15:00', '16:00', '萧亚轩', 280, '已预约', '', '2026-12-24 09:19:00'),
((SELECT id FROM course_room WHERE name = '私教室' ORDER BY id LIMIT 1), '私教室', '普拉提私教', '郑凯文', '2026-12-23', '19:30', '20:30', '刘德华', 300, '已核销', '', '2026-12-22 20:30:00'),
((SELECT id FROM course_room WHERE name = '私教室' ORDER BY id LIMIT 1), '私教室', '体态矫正私教', '孙立群', '2026-12-22', '10:00', '11:00', '张学友', 300, '已核销', '', '2026-12-21 20:30:00'),
((SELECT id FROM course_room WHERE name = '私教室' ORDER BY id LIMIT 1), '私教室', '产后修复私教', '林建华', '2026-12-28', '14:00', '15:00', '杨丞琳', 300, '已预约', '', '2026-12-24 09:22:00'),
((SELECT id FROM course_room WHERE name = '瑜伽室1号' ORDER BY id LIMIT 1), '瑜伽室1号', '肩颈理疗瑜伽', '黄国栋', '2026-12-29', '19:00', '20:00', '林青霞', 49, '已预约', '', '2026-12-24 09:23:00');

COMMIT;
-- ============================================================
-- 以下为 2026-12-26 全量升级迁移（可重复执行）：多卡/储值/库存/优惠券/CRM/日志/交班
-- ============================================================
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
