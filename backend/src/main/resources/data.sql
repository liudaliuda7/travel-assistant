-- Demo seed
INSERT INTO sys_user (username, password, nickname, phone, email, role) VALUES
('admin', '123456', '系统管理员', '13800000001', 'admin@travel.com', 'ADMIN'),
('user',  '123456', '游客小白', '13800000002', 'user@travel.com', 'USER'),
('alice', '123456', 'Alice', '13800000003', 'alice@travel.com', 'USER');

INSERT INTO scenic_type (name, description, sort_order) VALUES
('自然风光', '山川湖海，自然奇观', 1),
('人文古迹', '历史建筑、博物馆、遗址', 2),
('主题乐园', '游乐场、亲子乐园', 3),
('海滨度假', '沙滩、海岛、海滨', 4),
('乡村田园', '田园风光、乡村体验', 5);

INSERT INTO scenic_spot (name, type_id, city, address, cover, description, ticket_price, open_time, level, rating, view_count) VALUES
('故宫博物院', 2, '北京', '北京市东城区景山前街4号', 'https://picsum.photos/seed/gugong/600/400', '中国明清两代皇家宫殿，世界文化遗产，珍藏文物百万余件。', 60.00, '08:30-17:00', '5A', 4.9, 1200),
('八达岭长城', 2, '北京', '北京市延庆区八达岭镇', 'https://picsum.photos/seed/gcheng/600/400', '万里长城最具代表性的一段，登高望远，气势磅礴。', 40.00, '07:30-17:30', '5A', 4.8, 980),
('西湖风景区', 1, '杭州', '浙江省杭州市西湖区', 'https://picsum.photos/seed/xihu/600/400', '一湖二塔三岛三堤，人间天堂的代名词。', 0.00, '全天开放', '5A', 4.9, 1500),
('黄山风景区', 1, '黄山', '安徽省黄山市', 'https://picsum.photos/seed/huangshan/600/400', '奇松怪石云海温泉，五岳归来不看山。', 190.00, '06:30-16:30', '5A', 4.9, 870),
('上海迪士尼', 3, '上海', '上海市浦东新区川沙新镇', 'https://picsum.photos/seed/disney/600/400', '中国首座迪士尼度假区，魔法之旅。', 475.00, '09:00-21:00', '5A', 4.7, 760),
('三亚亚龙湾', 4, '三亚', '海南省三亚市吉阳区', 'https://picsum.photos/seed/yalong/600/400', '天下第一湾，洁白沙滩与碧海蓝天。', 0.00, '全天开放', '4A', 4.6, 690),
('张家界国家森林公园', 1, '张家界', '湖南省张家界市武陵源区', 'https://picsum.photos/seed/zjj/600/400', '阿凡达取景地，奇峰云雾如诗如画。', 248.00, '07:00-18:00', '5A', 4.8, 540),
('婺源篁岭', 5, '上饶', '江西省上饶市婺源县江湾镇', 'https://picsum.photos/seed/wuy/600/400', '挂在山崖上的古村，晒秋人家。', 145.00, '07:30-17:30', '4A', 4.5, 320);

INSERT INTO hotel (name, city, address, cover, description, star, price, rating) VALUES
('北京王府井希尔顿酒店', '北京', '王府井东街8号', 'https://picsum.photos/seed/htl1/600/400', '位于市中心，地铁直达，含早餐。', 5, 980.00, 4.8),
('杭州西湖国宾馆', '杭州', '杨公堤18号', 'https://picsum.photos/seed/htl2/600/400', '面朝西湖，国宾接待规格。', 5, 1580.00, 4.9),
('上海外滩茂悦大酒店', '上海', '黄浦路199号', 'https://picsum.photos/seed/htl3/600/400', '俯瞰外滩与陆家嘴。', 5, 1280.00, 4.8),
('三亚海棠湾天房洲际', '三亚', '海棠湾海棠北路', 'https://picsum.photos/seed/htl4/600/400', '私属沙滩，全海景房。', 5, 1880.00, 4.9),
('黄山轩辕国际大酒店', '黄山', '黄山区天都大道', 'https://picsum.photos/seed/htl5/600/400', '徽派风格，景区接驳。', 4, 588.00, 4.5),
('张家界京武铂尔曼酒店', '张家界', '永定区子午西路', 'https://picsum.photos/seed/htl6/600/400', '近天门山，含温泉。', 5, 768.00, 4.7);

INSERT INTO travel_route (title, cover, city, days, price, description, detail, rating, view_count) VALUES
('北京经典5日游', 'https://picsum.photos/seed/r1/600/400', '北京', 5, 2680.00, '故宫-长城-颐和园-天坛-胡同深度游', 'D1故宫天安门 / D2八达岭长城 / D3颐和园+圆明园 / D4天坛+王府井 / D5胡同+南锣鼓巷', 4.8, 880),
('江南水乡4日游', 'https://picsum.photos/seed/r2/600/400', '杭州', 4, 1980.00, '杭州+乌镇+苏州，烟雨江南', 'D1西湖断桥 / D2乌镇水乡 / D3苏州园林 / D4周庄古镇', 4.7, 720),
('海南环岛6日游', 'https://picsum.photos/seed/r3/600/400', '三亚', 6, 4380.00, '三亚-海口-博鳌-蜈支洲岛', 'D1亚龙湾 / D2蜈支洲岛 / D3天涯海角 / D4博鳌 / D5海口骑楼 / D6返程', 4.6, 560),
('云南风情7日游', 'https://picsum.photos/seed/r4/600/400', '昆明', 7, 3580.00, '昆明-大理-丽江-香格里拉', 'D1石林 / D2大理古城 / D3洱海骑行 / D4丽江古城 / D5玉龙雪山 / D6香格里拉 / D7返程', 4.8, 640),
('张家界凤凰3日游', 'https://picsum.photos/seed/r5/600/400', '张家界', 3, 1480.00, '森林公园+天门山+凤凰古城', 'D1森林公园 / D2天门山 / D3凤凰古城', 4.5, 410);

INSERT INTO food_type (name, description) VALUES
('地方小吃', '当地特色小吃'),
('正餐主食', '当地特色正餐'),
('甜品糕点', '糕点甜品'),
('特色饮品', '茶饮、酒水');

INSERT INTO local_food (name, type_id, city, cover, description, price) VALUES
('北京烤鸭', 2, '北京', 'https://picsum.photos/seed/f1/600/400', '皮脆肉嫩，老字号全聚德、便宜坊代表作。', 198.00),
('西湖醋鱼', 2, '杭州', 'https://picsum.photos/seed/f2/600/400', '酸甜适口，杭帮菜代表。', 88.00),
('生煎包', 1, '上海', 'https://picsum.photos/seed/f3/600/400', '底脆汤鲜，上海早点担当。', 18.00),
('海南鸡饭', 2, '三亚', 'https://picsum.photos/seed/f4/600/400', '文昌鸡配油饭，鲜香入味。', 48.00),
('过桥米线', 2, '昆明', 'https://picsum.photos/seed/f5/600/400', '云南名小吃，汤鲜料足。', 38.00),
('臭豆腐', 1, '长沙', 'https://picsum.photos/seed/f6/600/400', '黑色经典，外焦里嫩。', 15.00),
('桂花糕', 3, '杭州', 'https://picsum.photos/seed/f7/600/400', '桂花飘香，软糯香甜。', 22.00);

INSERT INTO news (title, cover, summary, content, view_count) VALUES
('五一假期出行指南：这些景点值得一去', 'https://picsum.photos/seed/n1/600/400', '盘点全国最火爆的五一旅游目的地', '五一假期临近，本文为您盘点北京、杭州、三亚、张家界等热门目的地的出行攻略...', 320),
('故宫博物院开放夜场参观', 'https://picsum.photos/seed/n2/600/400', '故宫将于本月起开放部分夜场', '为丰富游客体验，故宫博物院将试点开放夜场参观，需提前预约...', 280),
('西湖音乐喷泉重新开放', 'https://picsum.photos/seed/n3/600/400', '杭州西湖音乐喷泉本周末恢复', '历时两个月升级改造，西湖音乐喷泉将以全新姿态与游客见面...', 210),
('海南免税新政策解读', 'https://picsum.photos/seed/n4/600/400', '海南离岛免税额度提升至10万元', '从本月起，海南离岛免税购物额度提升，覆盖更多商品类别...', 410);

INSERT INTO travel_share (user_id, title, cover, city, content, like_count, view_count) VALUES
(2, '北京4日深度游：胡同里的烟火气', 'https://picsum.photos/seed/s1/600/400', '北京', '从故宫到南锣鼓巷，记录在京的四天三夜，附美食地图…', 156, 890),
(3, '西湖骑行一日记', 'https://picsum.photos/seed/s2/600/400', '杭州', '春日西湖，沿苏堤白堤一路骑行，杨柳依依……', 89, 530),
(2, '三亚亚龙湾住宿避坑', 'https://picsum.photos/seed/s3/600/400', '三亚', '亲身踩坑指南，附性价比酒店推荐和打卡顺序……', 200, 1020);

INSERT INTO ticket_order (order_no, user_id, scenic_id, scenic_name, visit_date, num, unit_price, total_price, contact_name, contact_phone, status) VALUES
('T20250420001', 2, 1, '故宫博物院', '2025-05-01', 2, 60.00, 120.00, '游客小白', '13800000002', 'PAID'),
('T20250420002', 3, 3, '西湖风景区', '2025-05-02', 3, 0.00, 0.00, 'Alice', '13800000003', 'PAID');

INSERT INTO hotel_order (order_no, user_id, hotel_id, hotel_name, check_in, check_out, nights, unit_price, total_price, contact_name, contact_phone, status) VALUES
('H20250420001', 2, 1, '北京王府井希尔顿酒店', '2025-05-01', '2025-05-03', 2, 980.00, 1960.00, '游客小白', '13800000002', 'PAID');

INSERT INTO route_plan (user_id, title, city, start_date, end_date, budget, detail, status, source, audit_status) VALUES
(2, '我的五一北京之旅', '北京', '2025-05-01', '2025-05-05', 3000.00, 'D1 故宫 / D2 长城 / D3 颐和园 / D4 天坛 / D5 王府井购物', 'CONFIRMED', 'MANUAL', 1);

INSERT INTO travel_note (user_id, title, cover, city, content, like_count, view_count, audit_status) VALUES
(2, '杭州三日深度攻略：西湖+灵隐+龙井茶园', 'https://picsum.photos/seed/note1/600/400', '杭州', '第一天：西湖环线骑行，从断桥出发沿白堤、苏堤一路游览，午餐在楼外楼品尝正宗西湖醋鱼。下午三潭印月、花港观鱼。\n\n第二天：灵隐寺+飞来峰，建议早上7点到避开人流。下午去龙井村喝茶，体验手工炒茶。\n\n第三天：西溪湿地半日游，下午河坊街+南宋御街购买伴手礼。\n\n花费参考：住宿约400/晚，餐饮约150/天，门票合计约200元。', 88, 560, 1),
(3, '张家界自由行必读：三天两晚全攻略', 'https://picsum.photos/seed/note2/600/400', '张家界', '张家界国家森林公园两日线路：D1 金鞭溪→袁家界→天子山；D2 十里画廊→黄石寨。天门山单独半天足够。\n\n交通：建议张家界荷花机场落地，打车到武陵源入口约50分钟。\n\n住宿：推荐住武陵源镇，离景区入口步行10分钟，价格200-400/晚。\n\n必带：防滑鞋、雨衣、充电宝。山上信号一般。', 120, 780, 1),
(2, '三亚亲子游攻略：带娃也能玩得尽兴', 'https://picsum.photos/seed/note3/600/400', '三亚', '亚龙湾海滩是遛娃首选，沙细浪小。蜈支洲岛适合大一点的孩子，有浮潜和水上项目。南山寺半天即可，108米海上观音很壮观。\n\n酒店推荐亚龙湾万豪或红树林，都有儿童乐园和泳池。\n\n餐饮：第一市场海鲜加工是必体验项目，人均80-120元吃到撑。\n\n注意事项：防晒霜SPF50+必备，椰子水随处可买约10元/个。', 67, 430, 1),
(3, '云南大理丽江7日环线', 'https://picsum.photos/seed/note4/600/400', '大理', '昆明出发，大理古城→洱海环线→丽江古城→玉龙雪山→香格里拉完整攻略，含每日行程和花费明细...', 45, 310, 0);

INSERT INTO favorite (user_id, target_type, target_id, target_name, target_cover) VALUES
(2, 'SCENIC', 1, '故宫博物院', 'https://picsum.photos/seed/gugong/600/400'),
(2, 'HOTEL', 1, '北京王府井希尔顿酒店', 'https://picsum.photos/seed/htl1/600/400'),
(2, 'ROUTE', 1, '北京经典5日游', 'https://picsum.photos/seed/r1/600/400');

INSERT INTO scenic_comment (scenic_id, user_id, rating, content) VALUES
(1, 2, 5, '太壮观了！故宫的建筑群令人叹为观止，强烈推荐大家来参观。'),
(1, 3, 4, '人很多，建议早点去，珍宝馆特别值得看。'),
(2, 2, 5, '长城真的很雄伟，爬上去虽然累但是风景绝佳！'),
(2, 3, 4, '秋天去的，漫山红叶配长城非常美。'),
(3, 2, 5, '西湖真不愧是天堂，免费的5A景区，太良心了。'),
(3, 3, 5, '断桥残雪虽然没看到雪，但是湖光山色依然醉人。'),
(4, 2, 5, '云海日出太震撼了，不枉此行！'),
(5, 3, 4, '迪士尼乐园很棒，就是排队时间有点长。');
