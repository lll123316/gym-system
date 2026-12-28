-- ============================================================
-- 2026-12-25 数据修复与 2026-12-29 补录脚本（可重复执行）
-- 1) 清理重复排课、教练时间冲突、场地名称不一致、同一会员多条未退场
-- 2) 补充 2026-12-29 的课程（14 条）、会员入场（11 条）、散客入场（5 条）、员工排班（7 条）
-- 说明：本脚本仅修正/补录演示与业务数据，不改动 member.remaining_times。
-- ============================================================

-- ---------- 1. 删除完全重复的排课记录（保留较早的一条） ----------
DELETE FROM course_booking WHERE id IN (53,54,55,56,57,58,59,60,61,62,63,64,65,66);

-- ---------- 2. 场地名称与 course_room 保持一致（瑜伽室1号 -> 瑜伽室） ----------
UPDATE course_booking b
JOIN course_room r ON r.id = b.room_id
SET b.room_name = r.name
WHERE b.room_name <> r.name;

-- ---------- 3. 修正 2026-12-23 09:00 孙策同时在三处上课的教练冲突 ----------
-- id=5 私教室 私教课 -> 郑凯文；id=8 瑜伽室 基本防身术 -> 王志明；id=6 拳击房 基本防身术 仍由孙策带课
UPDATE course_booking SET coach_name = '郑凯文' WHERE id = 5 AND coach_name = '孙策';
UPDATE course_booking SET coach_name = '王志明' WHERE id = 8 AND coach_name = '孙策';

-- ---------- 4. 同一会员多条未退场：保留最近一条在场，历史记录补录退场 ----------
UPDATE check_in_record
SET check_out_time = DATE_ADD(check_in_time, INTERVAL 2 HOUR),
    check_out_operator = operator,
    remark = CONCAT(IF(remark = '', '', CONCAT(remark, '；')), '历史补录退场')
WHERE id IN (6, 7, 198, 199, 201) AND check_out_time IS NULL;

-- ---------- 5. 2026-12-29 课程排期（14 条） ----------
-- 5.1 瑜伽室 08:30-09:30 晨间流瑜伽（陈志强） 8 人
INSERT INTO course_booking (room_id, room_name, course_name, coach_name, booking_date, start_time, end_time, member_name, member_id, amount, status, remark)
SELECT 1, '瑜伽室', '晨间流瑜伽', '陈志强', '2026-12-29', '08:30', '09:30', m.name, m.id, 49, '已预约', ''
FROM member m
WHERE m.id = 18 AND NOT EXISTS (
  SELECT 1 FROM course_booking b WHERE b.booking_date = '2026-12-29' AND b.room_id = 1
    AND b.course_name = '晨间流瑜伽' AND b.start_time = '08:30' AND b.member_name = m.name);

INSERT INTO course_booking (room_id, room_name, course_name, coach_name, booking_date, start_time, end_time, member_name, member_id, amount, status, remark)
SELECT 1, '瑜伽室', '晨间流瑜伽', '陈志强', '2026-12-29', '08:30', '09:30', m.name, m.id, 49, '已预约', ''
FROM member m
WHERE m.id = 13 AND NOT EXISTS (
  SELECT 1 FROM course_booking b WHERE b.booking_date = '2026-12-29' AND b.room_id = 1
    AND b.course_name = '晨间流瑜伽' AND b.start_time = '08:30' AND b.member_name = m.name);

INSERT INTO course_booking (room_id, room_name, course_name, coach_name, booking_date, start_time, end_time, member_name, member_id, amount, status, remark)
SELECT 1, '瑜伽室', '晨间流瑜伽', '陈志强', '2026-12-29', '08:30', '09:30', m.name, m.id, 49, '已预约', ''
FROM member m
WHERE m.id = 15 AND NOT EXISTS (
  SELECT 1 FROM course_booking b WHERE b.booking_date = '2026-12-29' AND b.room_id = 1
    AND b.course_name = '晨间流瑜伽' AND b.start_time = '08:30' AND b.member_name = m.name);

INSERT INTO course_booking (room_id, room_name, course_name, coach_name, booking_date, start_time, end_time, member_name, member_id, amount, status, remark)
SELECT 1, '瑜伽室', '晨间流瑜伽', '陈志强', '2026-12-29', '08:30', '09:30', m.name, m.id, 49, '已预约', ''
FROM member m
WHERE m.id = 16 AND NOT EXISTS (
  SELECT 1 FROM course_booking b WHERE b.booking_date = '2026-12-29' AND b.room_id = 1
    AND b.course_name = '晨间流瑜伽' AND b.start_time = '08:30' AND b.member_name = m.name);

INSERT INTO course_booking (room_id, room_name, course_name, coach_name, booking_date, start_time, end_time, member_name, member_id, amount, status, remark)
SELECT 1, '瑜伽室', '晨间流瑜伽', '陈志强', '2026-12-29', '08:30', '09:30', m.name, m.id, 49, '已预约', ''
FROM member m
WHERE m.id = 517 AND NOT EXISTS (
  SELECT 1 FROM course_booking b WHERE b.booking_date = '2026-12-29' AND b.room_id = 1
    AND b.course_name = '晨间流瑜伽' AND b.start_time = '08:30' AND b.member_name = m.name);

INSERT INTO course_booking (room_id, room_name, course_name, coach_name, booking_date, start_time, end_time, member_name, member_id, amount, status, remark)
SELECT 1, '瑜伽室', '晨间流瑜伽', '陈志强', '2026-12-29', '08:30', '09:30', m.name, m.id, 49, '已预约', ''
FROM member m
WHERE m.id = 528 AND NOT EXISTS (
  SELECT 1 FROM course_booking b WHERE b.booking_date = '2026-12-29' AND b.room_id = 1
    AND b.course_name = '晨间流瑜伽' AND b.start_time = '08:30' AND b.member_name = m.name);

INSERT INTO course_booking (room_id, room_name, course_name, coach_name, booking_date, start_time, end_time, member_name, member_id, amount, status, remark)
SELECT 1, '瑜伽室', '晨间流瑜伽', '陈志强', '2026-12-29', '08:30', '09:30', m.name, m.id, 49, '已预约', ''
FROM member m
WHERE m.id = 546 AND NOT EXISTS (
  SELECT 1 FROM course_booking b WHERE b.booking_date = '2026-12-29' AND b.room_id = 1
    AND b.course_name = '晨间流瑜伽' AND b.start_time = '08:30' AND b.member_name = m.name);

INSERT INTO course_booking (room_id, room_name, course_name, coach_name, booking_date, start_time, end_time, member_name, member_id, amount, status, remark)
SELECT 1, '瑜伽室', '晨间流瑜伽', '陈志强', '2026-12-29', '08:30', '09:30', m.name, m.id, 49, '已预约', ''
FROM member m
WHERE m.id = 550 AND NOT EXISTS (
  SELECT 1 FROM course_booking b WHERE b.booking_date = '2026-12-29' AND b.room_id = 1
    AND b.course_name = '晨间流瑜伽' AND b.start_time = '08:30' AND b.member_name = m.name);

-- 5.2 私教室 10:30-11:30 增肌私教（1对1）（李文杰） 1 人
INSERT INTO course_booking (room_id, room_name, course_name, coach_name, booking_date, start_time, end_time, member_name, member_id, amount, status, remark)
SELECT 3, '私教室', '增肌私教（1对1）', '李文杰', '2026-12-29', '10:30', '11:30', m.name, m.id, 280, '已预约', ''
FROM member m
WHERE m.id = 591 AND NOT EXISTS (
  SELECT 1 FROM course_booking b WHERE b.booking_date = '2026-12-29' AND b.room_id = 3
    AND b.course_name = '增肌私教（1对1）' AND b.start_time = '10:30' AND b.member_name = m.name);

-- 5.3 拳击房 15:00-16:00 拳击基础（王志明） 4 人
INSERT INTO course_booking (room_id, room_name, course_name, coach_name, booking_date, start_time, end_time, member_name, member_id, amount, status, remark)
SELECT 2, '拳击房', '拳击基础', '王志明', '2026-12-29', '15:00', '16:00', m.name, m.id, 59, '已预约', ''
FROM member m
WHERE m.id = 516 AND NOT EXISTS (
  SELECT 1 FROM course_booking b WHERE b.booking_date = '2026-12-29' AND b.room_id = 2
    AND b.course_name = '拳击基础' AND b.start_time = '15:00' AND b.member_name = m.name);

INSERT INTO course_booking (room_id, room_name, course_name, coach_name, booking_date, start_time, end_time, member_name, member_id, amount, status, remark)
SELECT 2, '拳击房', '拳击基础', '王志明', '2026-12-29', '15:00', '16:00', m.name, m.id, 59, '已预约', ''
FROM member m
WHERE m.id = 11 AND NOT EXISTS (
  SELECT 1 FROM course_booking b WHERE b.booking_date = '2026-12-29' AND b.room_id = 2
    AND b.course_name = '拳击基础' AND b.start_time = '15:00' AND b.member_name = m.name);

INSERT INTO course_booking (room_id, room_name, course_name, coach_name, booking_date, start_time, end_time, member_name, member_id, amount, status, remark)
SELECT 2, '拳击房', '拳击基础', '王志明', '2026-12-29', '15:00', '16:00', m.name, m.id, 59, '已预约', ''
FROM member m
WHERE m.id = 12 AND NOT EXISTS (
  SELECT 1 FROM course_booking b WHERE b.booking_date = '2026-12-29' AND b.room_id = 2
    AND b.course_name = '拳击基础' AND b.start_time = '15:00' AND b.member_name = m.name);

INSERT INTO course_booking (room_id, room_name, course_name, coach_name, booking_date, start_time, end_time, member_name, member_id, amount, status, remark)
SELECT 2, '拳击房', '拳击基础', '王志明', '2026-12-29', '15:00', '16:00', m.name, m.id, 59, '已预约', ''
FROM member m
WHERE m.id = 14 AND NOT EXISTS (
  SELECT 1 FROM course_booking b WHERE b.booking_date = '2026-12-29' AND b.room_id = 2
    AND b.course_name = '拳击基础' AND b.start_time = '15:00' AND b.member_name = m.name);

-- 5.4 游泳区 16:30-17:30 游泳私教课（法正） 1 人
INSERT INTO course_booking (room_id, room_name, course_name, coach_name, booking_date, start_time, end_time, member_name, member_id, amount, status, remark)
SELECT 7, '游泳区', '游泳私教课', '法正', '2026-12-29', '16:30', '17:30', m.name, m.id, 300, '已预约', ''
FROM member m
WHERE m.id = 595 AND NOT EXISTS (
  SELECT 1 FROM course_booking b WHERE b.booking_date = '2026-12-29' AND b.room_id = 7
    AND b.course_name = '游泳私教课' AND b.start_time = '16:30' AND b.member_name = m.name);

-- ---------- 6. 2026-12-29 会员入场（11 条，均已退场） ----------
INSERT INTO check_in_record (member_id, member_name, member_no, phone, entry_type, card_type, remaining_times, amount, pay_method, operator, check_in_time, check_out_time, check_out_operator, remark)
SELECT m.id, m.name, m.member_no, m.phone, '会员核销', m.card_type, 0, 0, '', 'liu', '2026-12-29 08:05:00', '2026-12-29 09:50:00', 'aaa', ''
FROM member m WHERE m.id = 8
  AND NOT EXISTS (SELECT 1 FROM check_in_record c WHERE c.member_id = 8 AND c.check_in_time = '2026-12-29 08:05:00');

INSERT INTO check_in_record (member_id, member_name, member_no, phone, entry_type, card_type, remaining_times, amount, pay_method, operator, check_in_time, check_out_time, check_out_operator, remark)
SELECT m.id, m.name, m.member_no, m.phone, '会员核销', m.card_type, 0, 0, '', 'jie', '2026-12-29 08:10:00', '2026-12-29 09:45:00', 'liu', ''
FROM member m WHERE m.id = 18
  AND NOT EXISTS (SELECT 1 FROM check_in_record c WHERE c.member_id = 18 AND c.check_in_time = '2026-12-29 08:10:00');

INSERT INTO check_in_record (member_id, member_name, member_no, phone, entry_type, card_type, remaining_times, amount, pay_method, operator, check_in_time, check_out_time, check_out_operator, remark)
SELECT m.id, m.name, m.member_no, m.phone, '会员核销', m.card_type, 0, 0, '', 'aaa', '2026-12-29 08:15:00', '2026-12-29 09:50:00', 'jie', ''
FROM member m WHERE m.id = 13
  AND NOT EXISTS (SELECT 1 FROM check_in_record c WHERE c.member_id = 13 AND c.check_in_time = '2026-12-29 08:15:00');

INSERT INTO check_in_record (member_id, member_name, member_no, phone, entry_type, card_type, remaining_times, amount, pay_method, operator, check_in_time, check_out_time, check_out_operator, remark)
SELECT m.id, m.name, m.member_no, m.phone, '会员核销', m.card_type, 0, 0, '', 'liu', '2026-12-29 08:20:00', '2026-12-29 09:55:00', 'aaa', ''
FROM member m WHERE m.id = 15
  AND NOT EXISTS (SELECT 1 FROM check_in_record c WHERE c.member_id = 15 AND c.check_in_time = '2026-12-29 08:20:00');

INSERT INTO check_in_record (member_id, member_name, member_no, phone, entry_type, card_type, remaining_times, amount, pay_method, operator, check_in_time, check_out_time, check_out_operator, remark)
SELECT m.id, m.name, m.member_no, m.phone, '会员核销', m.card_type, 0, 0, '', 'aaa', '2026-12-29 08:25:00', '2026-12-29 10:00:00', 'liu', ''
FROM member m WHERE m.id = 16
  AND NOT EXISTS (SELECT 1 FROM check_in_record c WHERE c.member_id = 16 AND c.check_in_time = '2026-12-29 08:25:00');

INSERT INTO check_in_record (member_id, member_name, member_no, phone, entry_type, card_type, remaining_times, amount, pay_method, operator, check_in_time, check_out_time, check_out_operator, remark)
SELECT m.id, m.name, m.member_no, m.phone, '会员核销', m.card_type, 1, 0, '', 'jie', '2026-12-29 10:15:00', '2026-12-29 11:45:00', 'aaa', ''
FROM member m WHERE m.id = 591
  AND NOT EXISTS (SELECT 1 FROM check_in_record c WHERE c.member_id = 591 AND c.check_in_time = '2026-12-29 10:15:00');

INSERT INTO check_in_record (member_id, member_name, member_no, phone, entry_type, card_type, remaining_times, amount, pay_method, operator, check_in_time, check_out_time, check_out_operator, remark)
SELECT m.id, m.name, m.member_no, m.phone, '会员核销', m.card_type, 0, 0, '', 'liu', '2026-12-29 14:40:00', '2026-12-29 16:10:00', 'jie', ''
FROM member m WHERE m.id = 516
  AND NOT EXISTS (SELECT 1 FROM check_in_record c WHERE c.member_id = 516 AND c.check_in_time = '2026-12-29 14:40:00');

INSERT INTO check_in_record (member_id, member_name, member_no, phone, entry_type, card_type, remaining_times, amount, pay_method, operator, check_in_time, check_out_time, check_out_operator, remark)
SELECT m.id, m.name, m.member_no, m.phone, '会员核销', m.card_type, 0, 0, '', 'aaa', '2026-12-29 14:45:00', '2026-12-29 16:05:00', 'liu', ''
FROM member m WHERE m.id = 11
  AND NOT EXISTS (SELECT 1 FROM check_in_record c WHERE c.member_id = 11 AND c.check_in_time = '2026-12-29 14:45:00');

INSERT INTO check_in_record (member_id, member_name, member_no, phone, entry_type, card_type, remaining_times, amount, pay_method, operator, check_in_time, check_out_time, check_out_operator, remark)
SELECT m.id, m.name, m.member_no, m.phone, '会员核销', m.card_type, 0, 0, '', 'jie', '2026-12-29 14:50:00', '2026-12-29 16:15:00', 'aaa', ''
FROM member m WHERE m.id = 14
  AND NOT EXISTS (SELECT 1 FROM check_in_record c WHERE c.member_id = 14 AND c.check_in_time = '2026-12-29 14:50:00');

INSERT INTO check_in_record (member_id, member_name, member_no, phone, entry_type, card_type, remaining_times, amount, pay_method, operator, check_in_time, check_out_time, check_out_operator, remark)
SELECT m.id, m.name, m.member_no, m.phone, '会员核销', m.card_type, 1, 0, '', 'liu', '2026-12-29 16:20:00', '2026-12-29 17:50:00', 'aaa', ''
FROM member m WHERE m.id = 595
  AND NOT EXISTS (SELECT 1 FROM check_in_record c WHERE c.member_id = 595 AND c.check_in_time = '2026-12-29 16:20:00');

INSERT INTO check_in_record (member_id, member_name, member_no, phone, entry_type, card_type, remaining_times, amount, pay_method, operator, check_in_time, check_out_time, check_out_operator, remark)
SELECT m.id, m.name, m.member_no, m.phone, '会员核销', m.card_type, 0, 0, '', 'aaa', '2026-12-29 18:45:00', '2026-12-29 20:10:00', 'jie', ''
FROM member m WHERE m.id = 527
  AND NOT EXISTS (SELECT 1 FROM check_in_record c WHERE c.member_id = 527 AND c.check_in_time = '2026-12-29 18:45:00');

-- ---------- 7. 2026-12-29 散客入场（5 条，均已退场） ----------
INSERT INTO check_in_record (member_id, member_name, member_no, phone, entry_type, card_type, remaining_times, amount, pay_method, operator, check_in_time, check_out_time, check_out_operator, remark)
SELECT NULL, '狄龙', NULL, '13900001001', '散客门票', '', 0, 39, '微信', 'liu', '2026-12-29 09:10:00', '2026-12-29 10:30:00', 'jie', ''
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM check_in_record c WHERE c.entry_type = '散客门票' AND c.member_name = '狄龙' AND c.check_in_time = '2026-12-29 09:10:00');

INSERT INTO check_in_record (member_id, member_name, member_no, phone, entry_type, card_type, remaining_times, amount, pay_method, operator, check_in_time, check_out_time, check_out_operator, remark)
SELECT NULL, '姜大卫', NULL, '13900001002', '散客门票', '', 0, 39, '支付宝', 'jie', '2026-12-29 10:05:00', '2026-12-29 11:35:00', 'aaa', ''
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM check_in_record c WHERE c.entry_type = '散客门票' AND c.member_name = '姜大卫' AND c.check_in_time = '2026-12-29 10:05:00');

INSERT INTO check_in_record (member_id, member_name, member_no, phone, entry_type, card_type, remaining_times, amount, pay_method, operator, check_in_time, check_out_time, check_out_operator, remark)
SELECT NULL, '郑少秋', NULL, '13900001003', '散客门票', '', 0, 59, '现金', 'aaa', '2026-12-29 14:25:00', '2026-12-29 15:55:00', 'liu', ''
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM check_in_record c WHERE c.entry_type = '散客门票' AND c.member_name = '郑少秋' AND c.check_in_time = '2026-12-29 14:25:00');

INSERT INTO check_in_record (member_id, member_name, member_no, phone, entry_type, card_type, remaining_times, amount, pay_method, operator, check_in_time, check_out_time, check_out_operator, remark)
SELECT NULL, '石修', NULL, '13900001004', '散客门票', '', 0, 39, '微信', 'jie', '2026-12-29 16:05:00', '2026-12-29 17:20:00', 'liu', ''
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM check_in_record c WHERE c.entry_type = '散客门票' AND c.member_name = '石修' AND c.check_in_time = '2026-12-29 16:05:00');

INSERT INTO check_in_record (member_id, member_name, member_no, phone, entry_type, card_type, remaining_times, amount, pay_method, operator, check_in_time, check_out_time, check_out_operator, remark)
SELECT NULL, '刘松仁', NULL, '13900001005', '散客门票', '', 0, 50, '银行卡', 'liu', '2026-12-29 19:05:00', '2026-12-29 20:30:00', 'aaa', ''
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM check_in_record c WHERE c.entry_type = '散客门票' AND c.member_name = '刘松仁' AND c.check_in_time = '2026-12-29 19:05:00');

-- ---------- 8. 2026-12-29 员工排班（7 条，覆盖当天授课教练与前台/保洁） ----------
INSERT INTO work_shift (staff_name, position, shift_date, start_time, end_time, status, remark)
SELECT '陈志强', '教练', '2026-12-29', '08:00:00', '12:00:00', '在岗', '早班·团课'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM work_shift w WHERE w.shift_date = '2026-12-29' AND w.staff_name = '陈志强');

INSERT INTO work_shift (staff_name, position, shift_date, start_time, end_time, status, remark)
SELECT '李文杰', '教练', '2026-12-29', '10:00:00', '18:00:00', '在岗', '白班·私教'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM work_shift w WHERE w.shift_date = '2026-12-29' AND w.staff_name = '李文杰');

INSERT INTO work_shift (staff_name, position, shift_date, start_time, end_time, status, remark)
SELECT '王志明', '教练', '2026-12-29', '13:00:00', '20:00:00', '在岗', '晚班·搏击'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM work_shift w WHERE w.shift_date = '2026-12-29' AND w.staff_name = '王志明');

INSERT INTO work_shift (staff_name, position, shift_date, start_time, end_time, status, remark)
SELECT '法正', '教练', '2026-12-29', '15:00:00', '19:00:00', '在岗', '晚班·私教'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM work_shift w WHERE w.shift_date = '2026-12-29' AND w.staff_name = '法正');

INSERT INTO work_shift (staff_name, position, shift_date, start_time, end_time, status, remark)
SELECT '黄国栋', '教练', '2026-12-29', '14:00:00', '21:00:00', '在岗', '晚班·瑜伽'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM work_shift w WHERE w.shift_date = '2026-12-29' AND w.staff_name = '黄国栋');

INSERT INTO work_shift (staff_name, position, shift_date, start_time, end_time, status, remark)
SELECT '庞统', '会籍', '2026-12-29', '09:00:00', '18:00:00', '在岗', '日常接待'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM work_shift w WHERE w.shift_date = '2026-12-29' AND w.staff_name = '庞统');

INSERT INTO work_shift (staff_name, position, shift_date, start_time, end_time, status, remark)
SELECT '蔡文姬', '保洁', '2026-12-29', '07:00:00', '15:00:00', '在岗', '早班'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM work_shift w WHERE w.shift_date = '2026-12-29' AND w.staff_name = '蔡文姬');
