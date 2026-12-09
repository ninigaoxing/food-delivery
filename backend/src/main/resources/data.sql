-- 校园外卖 · 种子数据（与 frontend/user/src/mock/data.ts 同源）
-- 使用 MERGE + 固定主键保证二次启动幂等（规范：不重复 INSERT、不重建表）。

-- 分类
MERGE INTO category (id, name, icon, deleted) KEY (id) VALUES (1, '食堂', '', 0);
MERGE INTO category (id, name, icon, deleted) KEY (id) VALUES (2, '快餐', '', 0);
MERGE INTO category (id, name, icon, deleted) KEY (id) VALUES (3, '奶茶', '', 0);
MERGE INTO category (id, name, icon, deleted) KEY (id) VALUES (4, '面食', '', 0);
MERGE INTO category (id, name, icon, deleted) KEY (id) VALUES (5, '炸鸡', '', 0);
MERGE INTO category (id, name, icon, deleted) KEY (id) VALUES (6, '烧烤', '', 0);
MERGE INTO category (id, name, icon, deleted) KEY (id) VALUES (7, '水果', '', 0);
MERGE INTO category (id, name, icon, deleted) KEY (id) VALUES (8, '超市', '', 0);
MERGE INTO category (id, name, icon, deleted) KEY (id) VALUES (9, '甜品', '', 0);
MERGE INTO category (id, name, icon, deleted) KEY (id) VALUES (10, '全部', '', 0);

-- 商家
MERGE INTO shop (id, name, logo_url, category_id, rating, monthly_sales, min_order_amount_fen, delivery_fee_fen, delivery_minutes, distance_meter, announcement, tags, services, promotions, status, deleted) KEY (id)
VALUES (1, '一食堂麻辣香锅（紫荆店）', '', 1, 4.8, 2136, 2000, 300, 30, 420, '本店食材当日采购，辣度可选；高峰期出餐约 15 分钟，请耐心等待。', '校园好店,准时达', '开发票,准时宝,食品安全', '满20减3,新客立减5', 'OPEN', 0);
MERGE INTO shop (id, name, logo_url, category_id, rating, monthly_sales, min_order_amount_fen, delivery_fee_fen, delivery_minutes, distance_meter, announcement, tags, services, promotions, status, deleted) KEY (id)
VALUES (2, '紫荆奶茶', '', 3, 4.6, 3682, 1200, 200, 25, 260, '全场使用鲜奶，糖度冰量可备注；第二杯半价活动进行中。', '学生优选,免配送费', '开发票,食品安全', '第二杯半价,满15减2', 'OPEN', 0);
MERGE INTO shop (id, name, logo_url, category_id, rating, monthly_sales, min_order_amount_fen, delivery_fee_fen, delivery_minutes, distance_meter, announcement, tags, services, promotions, status, deleted) KEY (id)
VALUES (3, '清真牛肉面', '', 4, 4.7, 1543, 1500, 300, 28, 680, '清汤与红烧两种汤底，面条可选粗细。', '老字号,分量足', '准时宝,食品安全', '满18减4', 'OPEN', 0);
MERGE INTO shop (id, name, logo_url, category_id, rating, monthly_sales, min_order_amount_fen, delivery_fee_fen, delivery_minutes, distance_meter, announcement, tags, services, promotions, status, deleted) KEY (id)
VALUES (4, '学苑炸鸡', '', 5, 4.5, 982, 2500, 400, 35, 1100, '现炸现送，建议 20 分钟内食用口感最佳。', '深夜营业', '开发票', '满30减6', 'OPEN', 0);
MERGE INTO shop (id, name, logo_url, category_id, rating, monthly_sales, min_order_amount_fen, delivery_fee_fen, delivery_minutes, distance_meter, announcement, tags, services, promotions, status, deleted) KEY (id)
VALUES (5, '鲜果时光', '', 7, 4.9, 745, 1800, 200, 40, 1500, '每日凌晨进货，果切现做现发。', '当日鲜', '食品安全', '新客立减5', 'OPEN', 0);

-- 菜品
MERGE INTO dish (id, shop_id, group_name, name, description, image_url, price_fen, original_price_fen, monthly_sales, praise_rate, sold_out, stock, deleted) KEY (id)
VALUES (101, 1, '热销', '麻辣香锅（中辣）', '中辣', '', 2800, 3200, 862, 96, FALSE, 50, 0);
MERGE INTO dish (id, shop_id, group_name, name, description, image_url, price_fen, original_price_fen, monthly_sales, praise_rate, sold_out, stock, deleted) KEY (id)
VALUES (102, 1, '主食', '米饭', '份', '', 200, 200, 1320, 99, FALSE, 200, 0);
MERGE INTO dish (id, shop_id, group_name, name, description, image_url, price_fen, original_price_fen, monthly_sales, praise_rate, sold_out, stock, deleted) KEY (id)
VALUES (103, 1, '主食', '手工面', '现拉手工面', '', 800, 900, 420, 94, FALSE, 60, 0);
MERGE INTO dish (id, shop_id, group_name, name, description, image_url, price_fen, original_price_fen, monthly_sales, praise_rate, sold_out, stock, deleted) KEY (id)
VALUES (104, 1, '小吃', '小酥肉', '外酥里嫩，约 150g', '', 1200, 1500, 356, 92, FALSE, 30, 0);
MERGE INTO dish (id, shop_id, group_name, name, description, image_url, price_fen, original_price_fen, monthly_sales, praise_rate, sold_out, stock, deleted) KEY (id)
VALUES (105, 1, '小吃', '卤蛋', '卤汁入味', '', 300, 300, 588, 97, TRUE, 0, 0);
MERGE INTO dish (id, shop_id, group_name, name, description, image_url, price_fen, original_price_fen, monthly_sales, praise_rate, sold_out, stock, deleted) KEY (id)
VALUES (106, 1, '饮品', '冰镇酸梅汤', '500ml', '', 600, 800, 733, 95, FALSE, 80, 0);
MERGE INTO dish (id, shop_id, group_name, name, description, image_url, price_fen, original_price_fen, monthly_sales, praise_rate, sold_out, stock, deleted) KEY (id)
VALUES (107, 1, '套餐', '双人畅享套餐', '香锅 + 两份米饭 + 两杯酸梅汤', '', 4800, 5600, 211, 93, FALSE, 20, 0);
MERGE INTO dish (id, shop_id, group_name, name, description, image_url, price_fen, original_price_fen, monthly_sales, praise_rate, sold_out, stock, deleted) KEY (id)
VALUES (201, 2, '热销', '珍珠奶茶', '少糖', '', 1200, 1500, 1862, 98, FALSE, 100, 0);
MERGE INTO dish (id, shop_id, group_name, name, description, image_url, price_fen, original_price_fen, monthly_sales, praise_rate, sold_out, stock, deleted) KEY (id)
VALUES (202, 2, '热销', '芋泥波波', '手捣芋泥，热饮更佳', '', 1500, 1800, 921, 95, FALSE, 60, 0);
MERGE INTO dish (id, shop_id, group_name, name, description, image_url, price_fen, original_price_fen, monthly_sales, praise_rate, sold_out, stock, deleted) KEY (id)
VALUES (203, 2, '饮品', '芝士葡萄', '当季鲜果，芝士奶盖', '', 1800, 2000, 640, 94, FALSE, 40, 0);
MERGE INTO dish (id, shop_id, group_name, name, description, image_url, price_fen, original_price_fen, monthly_sales, praise_rate, sold_out, stock, deleted) KEY (id)
VALUES (204, 2, '饮品', '柠檬水', '大杯 700ml', '', 800, 1000, 512, 91, FALSE, 90, 0);
MERGE INTO dish (id, shop_id, group_name, name, description, image_url, price_fen, original_price_fen, monthly_sales, praise_rate, sold_out, stock, deleted) KEY (id)
VALUES (301, 3, '热销', '清真牛肉面', '红烧汤底，牛肉约 100g', '', 1800, 2000, 1120, 97, FALSE, 70, 0);
MERGE INTO dish (id, shop_id, group_name, name, description, image_url, price_fen, original_price_fen, monthly_sales, praise_rate, sold_out, stock, deleted) KEY (id)
VALUES (302, 3, '主食', '牛肉小炒', '现炒牛肉配青椒', '', 2600, 3000, 320, 93, FALSE, 25, 0);
MERGE INTO dish (id, shop_id, group_name, name, description, image_url, price_fen, original_price_fen, monthly_sales, praise_rate, sold_out, stock, deleted) KEY (id)
VALUES (303, 3, '小吃', '凉拌牛肉', '秘制红油，约 120g', '', 2200, 2400, 208, 90, FALSE, 18, 0);
MERGE INTO dish (id, shop_id, group_name, name, description, image_url, price_fen, original_price_fen, monthly_sales, praise_rate, sold_out, stock, deleted) KEY (id)
VALUES (401, 4, '热销', '炸鸡全家桶', '6 块炸鸡 + 大份薯条 + 可乐', '', 3900, 4600, 512, 94, FALSE, 30, 0);
MERGE INTO dish (id, shop_id, group_name, name, description, image_url, price_fen, original_price_fen, monthly_sales, praise_rate, sold_out, stock, deleted) KEY (id)
VALUES (402, 4, '主食', '香辣鸡腿堡', '现炸鸡腿肉，生菜加倍', '', 1500, 1800, 433, 92, FALSE, 50, 0);
MERGE INTO dish (id, shop_id, group_name, name, description, image_url, price_fen, original_price_fen, monthly_sales, praise_rate, sold_out, stock, deleted) KEY (id)
VALUES (403, 4, '小吃', '薯条（大份）', '现炸薯条，配番茄酱', '', 800, 1000, 688, 90, FALSE, 60, 0);
MERGE INTO dish (id, shop_id, group_name, name, description, image_url, price_fen, original_price_fen, monthly_sales, praise_rate, sold_out, stock, deleted) KEY (id)
VALUES (501, 5, '热销', '果切拼盘', '当日四种鲜果拼盘，约 500g', '', 1500, 1800, 421, 96, FALSE, 40, 0);
MERGE INTO dish (id, shop_id, group_name, name, description, image_url, price_fen, original_price_fen, monthly_sales, praise_rate, sold_out, stock, deleted) KEY (id)
VALUES (502, 5, '热销', '丹东草莓', '一盒约 300g，甜度高', '', 2500, 2900, 186, 98, FALSE, 20, 0);

-- 活动 Banner
MERGE INTO promotion (id, title, subtitle, tag_text, button_text, claimed, end_time, deleted) KEY (id)
VALUES (1, '新客立减 5 元', '首单满 15 元可用 · 限紫荆公寓校区', '新人专享', '立即领取', FALSE, '2026-11-03 23:59:59', 0);
MERGE INTO promotion (id, title, subtitle, tag_text, button_text, claimed, end_time, deleted) KEY (id)
VALUES (2, '满 20 减 8', '每日 10:00 限量发放', '天天领', '去领取', FALSE, '2026-10-28 23:59:59', 0);
MERGE INTO promotion (id, title, subtitle, tag_text, button_text, claimed, end_time, deleted) KEY (id)
VALUES (3, '限时秒杀', '奶茶 5 折 · 12:00 开抢', '整点开抢', '提醒我', FALSE, '2026-10-27 23:59:59', 0);

-- 限时优惠
MERGE INTO flash_sale (id, shop_id, shop_name, dish_name, image_url, price_fen, original_price_fen, end_time, deleted) KEY (id)
VALUES (1, 1, '一食堂麻辣香锅（紫荆店）', '麻辣香锅（中辣）', '', 1980, 3200, '2026-10-27 23:59:59', 0);
MERGE INTO flash_sale (id, shop_id, shop_name, dish_name, image_url, price_fen, original_price_fen, end_time, deleted) KEY (id)
VALUES (2, 2, '紫荆奶茶', '珍珠奶茶', '', 800, 1500, '2026-10-27 23:59:59', 0);
MERGE INTO flash_sale (id, shop_id, shop_name, dish_name, image_url, price_fen, original_price_fen, end_time, deleted) KEY (id)
VALUES (3, 3, '清真牛肉面', '清真牛肉面', '', 1280, 2000, '2026-10-27 23:59:59', 0);
MERGE INTO flash_sale (id, shop_id, shop_name, dish_name, image_url, price_fen, original_price_fen, end_time, deleted) KEY (id)
VALUES (4, 4, '学苑炸鸡', '香辣鸡腿堡', '', 990, 1800, '2026-10-27 23:59:59', 0);

-- 优惠券（用户 1）
MERGE INTO coupon (id, user_id, name, threshold_fen, discount_fen, expire_time, deleted) KEY (id)
VALUES (1, 1, '新客立减 5 元', 1500, 500, '2026-11-03 23:59:59', 0);
MERGE INTO coupon (id, user_id, name, threshold_fen, discount_fen, expire_time, deleted) KEY (id)
VALUES (2, 1, '满 20 减 8', 2000, 800, '2026-10-30 23:59:59', 0);
MERGE INTO coupon (id, user_id, name, threshold_fen, discount_fen, expire_time, deleted) KEY (id)
VALUES (3, 1, '奶茶专享 满 30 减 12', 3000, 1200, '2026-10-29 23:59:59', 0);

-- 用户：演示账号 13800138000 / 123456（密码为 BCrypt 摘要，禁止在代码或日志中记录明文）
MERGE INTO users (id, username, password_hash, nickname, avatar_url, phone, deleted) KEY (id)
VALUES (1, '13800138000', '$2a$10$En2mzxsFGoLQtCqsRGhDiesFrBsWkMhA/8VPozoOU0aXWQQFvSbui', '李同学', '', '13800138000', 0);

-- 收货地址
MERGE INTO address (id, user_id, receiver, phone, campus, building, detail, tag, is_default, deleted) KEY (id)
VALUES (1, 1, '李同学', '13800138000', 'XX大学', '紫荆6号楼', 'A 座 512 宿舍', '宿舍', TRUE, 0);
MERGE INTO address (id, user_id, receiver, phone, campus, building, detail, tag, is_default, deleted) KEY (id)
VALUES (2, 1, '李同学', '13800138000', 'XX大学', '紫荆3号楼', 'B 座 208 宿舍', '宿舍', FALSE, 0);
MERGE INTO address (id, user_id, receiver, phone, campus, building, detail, tag, is_default, deleted) KEY (id)
VALUES (3, 1, '李同学', '13800138000', 'XX大学', '南区教学楼', '三教 305 教室', '教学楼', FALSE, 0);
MERGE INTO address (id, user_id, receiver, phone, campus, building, detail, tag, is_default, deleted) KEY (id)
VALUES (4, 1, '李同学', '13800138000', 'XX大学', '体育馆北门', '北门快递柜旁', '其他', FALSE, 0);

-- 购物车（初始为空）
MERGE INTO cart (id, user_id, shop_id, deleted) KEY (id) VALUES (1, 1, 0, 0);

-- 演示订单 1：配送中
MERGE INTO orders (id, order_no, user_id, shop_id, shop_name, logo_url, status, goods_amount_fen, delivery_fee_fen, discount_fen, pay_amount_fen, pay_method, order_time, expect_delivery_time, remark, receiver, phone, campus, building, detail, address_tag, rider_name, rider_phone, rider_avatar, deleted) KEY (id)
VALUES (1, 'CE202610130001', 1, 1, '一食堂麻辣香锅（紫荆店）', '', 'DELIVERING', 3800, 300, 500, 3600, '微信支付', '2026-10-13 11:05:00', '2026-10-13 11:35:00', '不要香菜，餐具 1 份', '李同学', '13800138000', 'XX大学', '紫荆6号楼', 'A 座 512 宿舍', '宿舍', '王骑手', '13900139000', '', 0);
MERGE INTO order_item (id, order_id, dish_id, dish_name, image_url, price_fen, quantity, spec_text, deleted) KEY (id) VALUES (1, 1, 101, '麻辣香锅（中辣）', '', 2800, 1, '中辣', 0);
MERGE INTO order_item (id, order_id, dish_id, dish_name, image_url, price_fen, quantity, spec_text, deleted) KEY (id) VALUES (2, 1, 102, '米饭', '', 200, 2, '份', 0);
MERGE INTO order_item (id, order_id, dish_id, dish_name, image_url, price_fen, quantity, spec_text, deleted) KEY (id) VALUES (3, 1, 106, '冰镇酸梅汤', '', 600, 1, '500ml', 0);

-- 演示订单 2：已完成
MERGE INTO orders (id, order_no, user_id, shop_id, shop_name, logo_url, status, goods_amount_fen, delivery_fee_fen, discount_fen, pay_amount_fen, pay_method, order_time, expect_delivery_time, remark, receiver, phone, campus, building, detail, address_tag, rider_name, rider_phone, rider_avatar, deleted) KEY (id)
VALUES (2, 'CE202610120018', 1, 2, '紫荆奶茶', '', 'COMPLETED', 2400, 200, 0, 2600, '支付宝', '2026-10-12 09:20:00', '2026-10-12 09:45:00', '', '李同学', '13800138000', 'XX大学', '紫荆3号楼', 'B 座 208 宿舍', '宿舍', '赵骑手', '13700137000', '', 0);
MERGE INTO order_item (id, order_id, dish_id, dish_name, image_url, price_fen, quantity, spec_text, deleted) KEY (id) VALUES (4, 2, 201, '珍珠奶茶', '', 1200, 2, '少糖', 0);

-- 演示订单 3：已取消
MERGE INTO orders (id, order_no, user_id, shop_id, shop_name, logo_url, status, goods_amount_fen, delivery_fee_fen, discount_fen, pay_amount_fen, pay_method, order_time, expect_delivery_time, remark, receiver, phone, campus, building, detail, address_tag, rider_name, rider_phone, rider_avatar, deleted) KEY (id)
VALUES (3, 'CE202610110006', 1, 4, '学苑炸鸡', '', 'CANCELED', 3900, 400, 0, 4300, '未支付', '2026-10-11 18:00:00', '2026-10-11 18:35:00', '', '李同学', '13800138000', 'XX大学', '体育馆北门', '北门快递柜旁', '其他', NULL, NULL, NULL, 0);
MERGE INTO order_item (id, order_id, dish_id, dish_name, image_url, price_fen, quantity, spec_text, deleted) KEY (id) VALUES (5, 3, 401, '炸鸡全家桶', '', 3900, 1, '份', 0);

-- 订单时间轴：订单 1
MERGE INTO order_timeline (id, order_id, node_status, title, node_time, sort_no, deleted) KEY (id) VALUES (1, 1, 'CREATED', '下单成功', '2026-10-13 11:05:00', 1, 0);
MERGE INTO order_timeline (id, order_id, node_status, title, node_time, sort_no, deleted) KEY (id) VALUES (2, 1, 'ACCEPTED', '商家接单', '2026-10-13 11:08:00', 2, 0);
MERGE INTO order_timeline (id, order_id, node_status, title, node_time, sort_no, deleted) KEY (id) VALUES (3, 1, 'RIDER_ACCEPTED', '骑手接单', '2026-10-13 11:15:00', 3, 0);
MERGE INTO order_timeline (id, order_id, node_status, title, node_time, sort_no, deleted) KEY (id) VALUES (4, 1, 'RIDER_PICKED', '骑手取餐', '2026-10-13 11:30:00', 4, 0);
MERGE INTO order_timeline (id, order_id, node_status, title, node_time, sort_no, deleted) KEY (id) VALUES (5, 1, 'DELIVERED', '送达', NULL, 5, 0);

-- 订单时间轴：订单 2
MERGE INTO order_timeline (id, order_id, node_status, title, node_time, sort_no, deleted) KEY (id) VALUES (6, 2, 'CREATED', '下单成功', '2026-10-12 09:20:00', 1, 0);
MERGE INTO order_timeline (id, order_id, node_status, title, node_time, sort_no, deleted) KEY (id) VALUES (7, 2, 'ACCEPTED', '商家接单', '2026-10-12 09:22:00', 2, 0);
MERGE INTO order_timeline (id, order_id, node_status, title, node_time, sort_no, deleted) KEY (id) VALUES (8, 2, 'RIDER_ACCEPTED', '骑手接单', '2026-10-12 09:25:00', 3, 0);
MERGE INTO order_timeline (id, order_id, node_status, title, node_time, sort_no, deleted) KEY (id) VALUES (9, 2, 'RIDER_PICKED', '骑手取餐', '2026-10-12 09:32:00', 4, 0);
MERGE INTO order_timeline (id, order_id, node_status, title, node_time, sort_no, deleted) KEY (id) VALUES (10, 2, 'DELIVERED', '送达', '2026-10-12 09:45:00', 5, 0);

-- 订单时间轴：订单 3
MERGE INTO order_timeline (id, order_id, node_status, title, node_time, sort_no, deleted) KEY (id) VALUES (11, 3, 'CREATED', '下单成功', '2026-10-11 18:00:00', 1, 0);
MERGE INTO order_timeline (id, order_id, node_status, title, node_time, sort_no, deleted) KEY (id) VALUES (12, 3, 'CANCELED', '订单取消', '2026-10-11 18:05:00', 2, 0);

-- 主键自增起点不在此处写死：固定值会与运行期已生成的 id 冲突（重复启动后主键撞车）。
-- 由 IdentitySequenceInitializer 在启动时按 MAX(id) + 1 校正，保证重复启动与既有数据都安全。
