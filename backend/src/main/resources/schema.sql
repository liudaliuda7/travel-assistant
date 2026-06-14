-- H2 schema, MySQL mode
DROP TABLE IF EXISTS sys_user;
CREATE TABLE sys_user (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  username VARCHAR(64) NOT NULL UNIQUE,
  password VARCHAR(128) NOT NULL,
  nickname VARCHAR(64),
  avatar VARCHAR(255),
  phone VARCHAR(32),
  email VARCHAR(128),
  role VARCHAR(16) NOT NULL DEFAULT 'USER',
  status INT NOT NULL DEFAULT 1,
  create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  update_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  deleted INT NOT NULL DEFAULT 0
);

DROP TABLE IF EXISTS scenic_type;
CREATE TABLE scenic_type (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  name VARCHAR(64) NOT NULL,
  description VARCHAR(255),
  sort_order INT DEFAULT 0,
  create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  deleted INT NOT NULL DEFAULT 0
);

DROP TABLE IF EXISTS scenic_spot;
CREATE TABLE scenic_spot (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  name VARCHAR(128) NOT NULL,
  type_id BIGINT,
  city VARCHAR(64),
  address VARCHAR(255),
  latitude DECIMAL(10,6),
  longitude DECIMAL(10,6),
  cover VARCHAR(255),
  description CLOB,
  ticket_price DECIMAL(10,2) DEFAULT 0,
  open_time VARCHAR(64),
  level VARCHAR(16),
  rating DECIMAL(3,1) DEFAULT 4.5,
  view_count INT DEFAULT 0,
  status INT DEFAULT 1,
  create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  deleted INT NOT NULL DEFAULT 0
);

DROP TABLE IF EXISTS hotel;
CREATE TABLE hotel (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  name VARCHAR(128) NOT NULL,
  city VARCHAR(64),
  address VARCHAR(255),
  cover VARCHAR(255),
  description CLOB,
  star INT DEFAULT 4,
  price DECIMAL(10,2) DEFAULT 0,
  rating DECIMAL(3,1) DEFAULT 4.5,
  status INT DEFAULT 1,
  create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  deleted INT NOT NULL DEFAULT 0
);

DROP TABLE IF EXISTS travel_route;
CREATE TABLE travel_route (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  title VARCHAR(128) NOT NULL,
  cover VARCHAR(255),
  city VARCHAR(64),
  days INT DEFAULT 1,
  price DECIMAL(10,2) DEFAULT 0,
  description CLOB,
  detail CLOB,
  rating DECIMAL(3,1) DEFAULT 4.5,
  view_count INT DEFAULT 0,
  status INT DEFAULT 1,
  create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  deleted INT NOT NULL DEFAULT 0
);

DROP TABLE IF EXISTS food_type;
CREATE TABLE food_type (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  name VARCHAR(64) NOT NULL,
  description VARCHAR(255),
  create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  deleted INT NOT NULL DEFAULT 0
);

DROP TABLE IF EXISTS local_food;
CREATE TABLE local_food (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  name VARCHAR(128) NOT NULL,
  type_id BIGINT,
  city VARCHAR(64),
  cover VARCHAR(255),
  description CLOB,
  price DECIMAL(10,2) DEFAULT 0,
  status INT DEFAULT 1,
  create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  deleted INT NOT NULL DEFAULT 0
);

DROP TABLE IF EXISTS news;
CREATE TABLE news (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  title VARCHAR(255) NOT NULL,
  cover VARCHAR(255),
  summary VARCHAR(500),
  content CLOB,
  author VARCHAR(64) DEFAULT '管理员',
  view_count INT DEFAULT 0,
  status INT DEFAULT 1,
  create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  deleted INT NOT NULL DEFAULT 0
);

DROP TABLE IF EXISTS travel_share;
CREATE TABLE travel_share (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT,
  title VARCHAR(255) NOT NULL,
  cover VARCHAR(255),
  city VARCHAR(64),
  content CLOB,
  like_count INT DEFAULT 0,
  view_count INT DEFAULT 0,
  status INT DEFAULT 1,
  audit_status INT DEFAULT 1,
  create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  deleted INT NOT NULL DEFAULT 0
);

DROP TABLE IF EXISTS ticket_order;
CREATE TABLE ticket_order (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  order_no VARCHAR(64) NOT NULL UNIQUE,
  user_id BIGINT NOT NULL,
  scenic_id BIGINT NOT NULL,
  scenic_name VARCHAR(128),
  visit_date DATE,
  num INT DEFAULT 1,
  unit_price DECIMAL(10,2),
  total_price DECIMAL(10,2),
  contact_name VARCHAR(64),
  contact_phone VARCHAR(32),
  status VARCHAR(16) DEFAULT 'PENDING',
  pay_method VARCHAR(16),
  pay_time TIMESTAMP,
  create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  deleted INT NOT NULL DEFAULT 0
);

DROP TABLE IF EXISTS hotel_order;
CREATE TABLE hotel_order (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  order_no VARCHAR(64) NOT NULL UNIQUE,
  user_id BIGINT NOT NULL,
  hotel_id BIGINT NOT NULL,
  hotel_name VARCHAR(128),
  check_in DATE,
  check_out DATE,
  nights INT DEFAULT 1,
  unit_price DECIMAL(10,2),
  total_price DECIMAL(10,2),
  contact_name VARCHAR(64),
  contact_phone VARCHAR(32),
  status VARCHAR(16) DEFAULT 'PENDING',
  pay_method VARCHAR(16),
  pay_time TIMESTAMP,
  create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  deleted INT NOT NULL DEFAULT 0
);

DROP TABLE IF EXISTS route_plan;
CREATE TABLE route_plan (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT NOT NULL,
  title VARCHAR(128) NOT NULL,
  city VARCHAR(64),
  start_date DATE,
  end_date DATE,
  budget DECIMAL(10,2),
  detail CLOB,
  status VARCHAR(16) DEFAULT 'DRAFT',
  source VARCHAR(16) DEFAULT 'MANUAL',
  audit_status INT DEFAULT 0,
  create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  deleted INT NOT NULL DEFAULT 0
);

DROP TABLE IF EXISTS note_like;
CREATE TABLE note_like (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  note_id BIGINT NOT NULL,
  user_id BIGINT NOT NULL,
  create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

DROP TABLE IF EXISTS travel_note;
CREATE TABLE travel_note (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT,
  title VARCHAR(255) NOT NULL,
  cover VARCHAR(255),
  city VARCHAR(64),
  content CLOB,
  like_count INT DEFAULT 0,
  view_count INT DEFAULT 0,
  status INT DEFAULT 1,
  audit_status INT DEFAULT 0,
  create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  deleted INT NOT NULL DEFAULT 0
);

DROP TABLE IF EXISTS favorite;
CREATE TABLE favorite (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT NOT NULL,
  target_type VARCHAR(16) NOT NULL,
  target_id BIGINT NOT NULL,
  target_name VARCHAR(128),
  target_cover VARCHAR(255),
  create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

DROP TABLE IF EXISTS scenic_comment;
CREATE TABLE scenic_comment (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  scenic_id BIGINT NOT NULL,
  user_id BIGINT NOT NULL,
  rating INT NOT NULL DEFAULT 5,
  content VARCHAR(1000),
  create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  deleted INT NOT NULL DEFAULT 0
);

DROP TABLE IF EXISTS planning_room;
CREATE TABLE planning_room (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  room_code VARCHAR(6) NOT NULL UNIQUE,
  room_name VARCHAR(128) NOT NULL,
  owner_id BIGINT NOT NULL,
  max_members INT DEFAULT 10,
  status VARCHAR(16) DEFAULT 'ACTIVE',
  create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  deleted INT NOT NULL DEFAULT 0
);

DROP TABLE IF EXISTS planning_room_member;
CREATE TABLE planning_room_member (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  room_id BIGINT NOT NULL,
  user_id BIGINT NOT NULL,
  role VARCHAR(16) DEFAULT 'MEMBER',
  join_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

DROP TABLE IF EXISTS route_optimization_log;
CREATE TABLE route_optimization_log (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT,
  city VARCHAR(64),
  spot_ids VARCHAR(500),
  optimized_order VARCHAR(500),
  total_distance DECIMAL(10,2),
  total_duration INT,
  create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

DROP TABLE IF EXISTS whiteboard_item;
CREATE TABLE whiteboard_item (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  room_id BIGINT NOT NULL,
  day_index INT NOT NULL,
  time_slot VARCHAR(16) NOT NULL,
  item_type VARCHAR(16) NOT NULL,
  item_id BIGINT NOT NULL,
  item_name VARCHAR(128),
  item_cover VARCHAR(255),
  sort_order INT DEFAULT 0,
  version INT NOT NULL DEFAULT 1,
  added_by BIGINT,
  create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  update_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

DROP TABLE IF EXISTS user_behavior_log;
CREATE TABLE user_behavior_log (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT NOT NULL,
  action_type VARCHAR(16) NOT NULL,
  target_type VARCHAR(16) NOT NULL,
  target_id BIGINT NOT NULL,
  city VARCHAR(64),
  create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

DROP TABLE IF EXISTS user_profile_tag;
CREATE TABLE user_profile_tag (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT NOT NULL UNIQUE,
  city_preference VARCHAR(500),
  type_preference VARCHAR(500),
  budget_level VARCHAR(16),
  avg_budget DECIMAL(10,2),
  travel_style VARCHAR(64),
  update_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

DROP TABLE IF EXISTS recommendation_cache;
CREATE TABLE recommendation_cache (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT NOT NULL,
  rec_type VARCHAR(16) NOT NULL,
  item_list CLOB,
  score_list VARCHAR(1000),
  algorithm VARCHAR(32),
  expire_time TIMESTAMP,
  create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

DROP TABLE IF EXISTS recommendation_feedback;
CREATE TABLE recommendation_feedback (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT NOT NULL,
  target_type VARCHAR(16) NOT NULL,
  target_id BIGINT NOT NULL,
  feedback_type VARCHAR(16) DEFAULT 'DISLIKE',
  create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

DROP TABLE IF EXISTS notification;
CREATE TABLE notification (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT NOT NULL,
  type VARCHAR(32) NOT NULL,
  title VARCHAR(255) NOT NULL,
  content VARCHAR(500),
  biz_id BIGINT,
  biz_type VARCHAR(32),
  is_read INT NOT NULL DEFAULT 0,
  create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  deleted INT NOT NULL DEFAULT 0
);

DROP TABLE IF EXISTS note_comment;
CREATE TABLE note_comment (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  note_id BIGINT NOT NULL,
  user_id BIGINT NOT NULL,
  content VARCHAR(1000) NOT NULL,
  parent_id BIGINT,
  reply_to_user_id BIGINT,
  create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  deleted INT NOT NULL DEFAULT 0
);

DROP TABLE IF EXISTS coupon;
CREATE TABLE coupon (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  name VARCHAR(128) NOT NULL,
  type VARCHAR(16) NOT NULL,
  category VARCHAR(16),
  discount_value DECIMAL(10,2) NOT NULL,
  min_amount DECIMAL(10,2) DEFAULT 0,
  total_count INT NOT NULL DEFAULT 0,
  claimed_count INT NOT NULL DEFAULT 0,
  used_count INT NOT NULL DEFAULT 0,
  per_user_limit INT NOT NULL DEFAULT 1,
  start_time TIMESTAMP,
  end_time TIMESTAMP,
  status INT NOT NULL DEFAULT 1,
  create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  deleted INT NOT NULL DEFAULT 0
);

DROP TABLE IF EXISTS user_coupon;
CREATE TABLE user_coupon (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT NOT NULL,
  coupon_id BIGINT NOT NULL,
  status VARCHAR(16) NOT NULL DEFAULT 'UNUSED',
  used_order_no VARCHAR(64),
  used_order_type VARCHAR(16),
  claim_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  use_time TIMESTAMP
);

DROP TABLE IF EXISTS points_record;
CREATE TABLE points_record (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT NOT NULL,
  points INT NOT NULL,
  type VARCHAR(16) NOT NULL,
  description VARCHAR(255),
  order_no VARCHAR(64),
  create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

DROP TABLE IF EXISTS user_follow;
CREATE TABLE user_follow (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  follower_id BIGINT NOT NULL,
  following_id BIGINT NOT NULL,
  create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  UNIQUE (follower_id, following_id)
);

DROP TABLE IF EXISTS feed_comment;
CREATE TABLE feed_comment (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  feed_type VARCHAR(16) NOT NULL,
  feed_id BIGINT NOT NULL,
  user_id BIGINT NOT NULL,
  content VARCHAR(500) NOT NULL,
  create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  deleted INT NOT NULL DEFAULT 0
);

DROP TABLE IF EXISTS feed_like;
CREATE TABLE feed_like (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  feed_type VARCHAR(16) NOT NULL,
  feed_id BIGINT NOT NULL,
  user_id BIGINT NOT NULL,
  create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  UNIQUE (feed_type, feed_id, user_id)
);

DROP TABLE IF EXISTS i18n_translation;
CREATE TABLE i18n_translation (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  locale VARCHAR(10) NOT NULL,
  message_key VARCHAR(128) NOT NULL,
  message_value TEXT NOT NULL,
  update_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  UNIQUE (locale, message_key)
);

DROP TABLE IF EXISTS payment_record;
CREATE TABLE payment_record (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  payment_no VARCHAR(64) NOT NULL UNIQUE,
  order_no VARCHAR(64) NOT NULL,
  order_type VARCHAR(16) NOT NULL,
  user_id BIGINT NOT NULL,
  amount DECIMAL(10,2) NOT NULL,
  pay_method VARCHAR(16) NOT NULL,
  status VARCHAR(16) NOT NULL DEFAULT 'PENDING',
  trade_no VARCHAR(64),
  callback_time TIMESTAMP,
  callback_content VARCHAR(1000),
  expire_time TIMESTAMP,
  create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  update_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

DROP TABLE IF EXISTS refund_record;
CREATE TABLE refund_record (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  refund_no VARCHAR(64) NOT NULL UNIQUE,
  payment_no VARCHAR(64) NOT NULL,
  order_no VARCHAR(64) NOT NULL,
  order_type VARCHAR(16) NOT NULL,
  user_id BIGINT NOT NULL,
  amount DECIMAL(10,2) NOT NULL,
  reason VARCHAR(255),
  status VARCHAR(16) NOT NULL DEFAULT 'PENDING',
  admin_remark VARCHAR(255),
  refund_trade_no VARCHAR(64),
  create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  process_time TIMESTAMP
);

DROP TABLE IF EXISTS search_log;
CREATE TABLE search_log (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT,
  keyword VARCHAR(128) NOT NULL,
  result_types VARCHAR(128),
  result_count INT DEFAULT 0,
  ip VARCHAR(64),
  create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

DROP TABLE IF EXISTS qa_question;
CREATE TABLE qa_question (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT NOT NULL,
  title VARCHAR(255) NOT NULL,
  content CLOB,
  city VARCHAR(64),
  tags VARCHAR(255),
  view_count INT DEFAULT 0,
  answer_count INT DEFAULT 0,
  accepted_answer_id BIGINT,
  status INT DEFAULT 1,
  ai_answer_enabled INT DEFAULT 1,
  create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  update_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  deleted INT NOT NULL DEFAULT 0
);

DROP TABLE IF EXISTS qa_answer;
CREATE TABLE qa_answer (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  question_id BIGINT NOT NULL,
  user_id BIGINT,
  content CLOB NOT NULL,
  is_ai INT DEFAULT 0,
  like_count INT DEFAULT 0,
  is_accepted INT DEFAULT 0,
  create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  deleted INT NOT NULL DEFAULT 0
);

DROP TABLE IF EXISTS qa_accept_record;
CREATE TABLE qa_accept_record (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  question_id BIGINT NOT NULL,
  answer_id BIGINT NOT NULL,
  user_id BIGINT NOT NULL,
  answerer_id BIGINT NOT NULL,
  points_awarded INT DEFAULT 10,
  create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

DROP TABLE IF EXISTS trip_reminder;
CREATE TABLE trip_reminder (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT NOT NULL,
  plan_id BIGINT NOT NULL,
  reminder_type VARCHAR(32) NOT NULL,
  remind_time TIMESTAMP NOT NULL,
  status VARCHAR(16) DEFAULT 'PENDING',
  sent_time TIMESTAMP,
  create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  deleted INT NOT NULL DEFAULT 0
);

DROP TABLE IF EXISTS reminder_template;
CREATE TABLE reminder_template (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  name VARCHAR(64) NOT NULL,
  type VARCHAR(32) NOT NULL,
  title_template VARCHAR(256) NOT NULL,
  content_template CLOB NOT NULL,
  advance_minutes INT NOT NULL DEFAULT 1440,
  enabled INT DEFAULT 1,
  create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  deleted INT NOT NULL DEFAULT 0
);
