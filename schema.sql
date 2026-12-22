-- ============================================================
-- 校园活动雷达（二课积分助手）· 建表脚本
-- 对应飞书方案 5.3：11 张表，3NF，主外键完整
-- 二轮审查后的口径：外键写明确目标列、activity.rule_desc 改名、
-- notified_record 按天去重、score_rule.threshold 仅作参考
-- 用法：用 root 登录 MySQL 8.0 后执行本文件
-- ============================================================

CREATE DATABASE IF NOT EXISTS radar
  DEFAULT CHARACTER SET utf8mb4
  COLLATE utf8mb4_0900_ai_ci;
USE radar;

-- 表 1 user（用户表）
CREATE TABLE user (
  id            BIGINT       PRIMARY KEY AUTO_INCREMENT COMMENT '用户标识',
  username      VARCHAR(50)  NOT NULL UNIQUE COMMENT '登录用户名',
  password_hash VARCHAR(100) NOT NULL COMMENT 'BCrypt 哈希，不存明文',
  role          VARCHAR(20)  NOT NULL COMMENT 'ADMIN / USER',
  db_account    VARCHAR(50)  NOT NULL COMMENT 'radar_admin / radar_reader',
  status        TINYINT      DEFAULT 1 COMMENT '1 启用，0 禁用',
  create_time   DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';

-- 表 2 student_profile（学生画像表）
-- 注：方案 5.3 只列基础字段，11.3 要求画像含六类分值，故补六列快照分值。
-- 快照分值用于展示与数据导入；F07 达标判定仍以 score_record(status=1) 汇总为准。
CREATE TABLE student_profile (
  id          BIGINT       PRIMARY KEY AUTO_INCREMENT COMMENT '记录标识',
  student_no  VARCHAR(12)  NOT NULL UNIQUE COMMENT '脱敏学号',
  name        VARCHAR(30)  COMMENT '脱敏姓名',
  gender      VARCHAR(4)   COMMENT '男 / 女',
  major       VARCHAR(50)  COMMENT '专业',
  class_name  VARCHAR(50)  COMMENT '班级',
  grade       VARCHAR(20)  COMMENT '年级',
  student_type VARCHAR(20) NOT NULL COMMENT '本科 / 专升本 / 研究生',
  de_score    DECIMAL(7,1) DEFAULT 0 COMMENT '德育快照分值',
  int_score   DECIMAL(7,1) DEFAULT 0 COMMENT '智育快照分值',
  pe_score    DECIMAL(7,1) DEFAULT 0 COMMENT '体育快照分值',
  ae_score    DECIMAL(7,1) DEFAULT 0 COMMENT '美育快照分值',
  le_score    DECIMAL(7,1) DEFAULT 0 COMMENT '劳动教育快照分值',
  x_score     DECIMAL(7,1) DEFAULT 0 COMMENT 'X 模块快照分值'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='学生画像表';

-- 表 3 score_category（积分类别表）
CREATE TABLE score_category (
  id          BIGINT       PRIMARY KEY AUTO_INCREMENT COMMENT '类别标识',
  code        VARCHAR(20)  NOT NULL UNIQUE COMMENT 'DE/INT/PE/AE/LE/X',
  name        VARCHAR(30)  NOT NULL COMMENT '德育/智育/体育/美育/劳动教育/X模块',
  description VARCHAR(200) COMMENT '类别说明',
  threshold   DECIMAL(7,1) COMMENT '本科门槛参考值；三套身份门槛硬编码在 ScoreRule 策略类'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='积分类别表';

-- 表 4 activity（活动表）
-- 去重键二选一：本次采用 (title,event_time)；增强项 external_id 不启用。
CREATE TABLE activity (
  id              BIGINT       PRIMARY KEY AUTO_INCREMENT COMMENT '活动标识',
  title           VARCHAR(200) NOT NULL COMMENT '标题（去重键之一）',
  source          VARCHAR(30)  NOT NULL COMMENT 'mock / web / wisedu',
  type            VARCHAR(30)  NOT NULL COMMENT 'Lecture / Competition / Volunteer',
  category_code   VARCHAR(20)  COMMENT '归入六类',
  event_time      DATETIME     NOT NULL COMMENT '活动时间（去重键之一）',
  location        VARCHAR(100) COMMENT '地点',
  rule_desc       VARCHAR(200) COMMENT '计分规则描述（避免与 score_rule 表同名）',
  estimated_score DECIMAL(7,1) DEFAULT 0 COMMENT '积分估值',
  deadline        DATETIME     COMMENT '报名截止',
  status          TINYINT      DEFAULT 0 COMMENT '0 待发布，1 已发布，2 已结束',
  create_time     DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '入库时间',
  UNIQUE KEY uk_title_time (title, event_time),
  CONSTRAINT fk_activity_cat FOREIGN KEY (category_code)
    REFERENCES score_category(code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='活动表';

-- 表 5 score_rule（积分规则表）
CREATE TABLE score_rule (
  id            BIGINT       PRIMARY KEY AUTO_INCREMENT COMMENT '规则标识',
  category_code VARCHAR(20)  COMMENT '适用类别',
  rule_name     VARCHAR(100) NOT NULL COMMENT '规则名称',
  calc_type     VARCHAR(30)  NOT NULL COMMENT 'BY_HOURS / BY_AWARD / BY_SERVICE',
  min_score     DECIMAL(7,1) DEFAULT 0 COMMENT '单次下限',
  max_score     DECIMAL(7,1) COMMENT '单次上限',
  threshold     DECIMAL(7,1) COMMENT '规则参考门槛（判定以 ScoreRule 策略为准）',
  enabled       TINYINT      DEFAULT 1 COMMENT '是否启用',
  CONSTRAINT fk_rule_cat FOREIGN KEY (category_code)
    REFERENCES score_category(code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='积分规则表';

-- 表 6 score_record（积分流水表）
CREATE TABLE score_record (
  id            BIGINT       PRIMARY KEY AUTO_INCREMENT COMMENT '流水标识',
  student_no    VARCHAR(12)  NOT NULL COMMENT '脱敏学号',
  category_code VARCHAR(20)  COMMENT '积分类别',
  activity_id   BIGINT       COMMENT '来源活动，手动录入为空',
  score         DECIMAL(7,1) NOT NULL COMMENT '积分值',
  reason        VARCHAR(200) COMMENT '得分事由',
  status        TINYINT      DEFAULT 0 COMMENT '0 待审核，1 通过，2 驳回',
  create_time   DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '记录时间',
  KEY idx_sr_status (status),
  CONSTRAINT fk_record_student FOREIGN KEY (student_no)
    REFERENCES student_profile(student_no),
  CONSTRAINT fk_record_cat FOREIGN KEY (category_code)
    REFERENCES score_category(code),
  CONSTRAINT fk_record_activity FOREIGN KEY (activity_id)
    REFERENCES activity(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='积分流水表';

-- 表 7 audit_log（审核记录表）
CREATE TABLE audit_log (
  id         BIGINT       PRIMARY KEY AUTO_INCREMENT COMMENT '审核记录标识',
  record_id  BIGINT       NOT NULL COMMENT '被审核流水',
  admin_id   BIGINT       NOT NULL COMMENT '审核管理员',
  action     VARCHAR(20)  NOT NULL COMMENT '通过或驳回（不启用申诉重提）',
  comment    VARCHAR(200) COMMENT '审核意见',
  audit_time DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '审核时间',
  CONSTRAINT fk_audit_record FOREIGN KEY (record_id)
    REFERENCES score_record(id),
  CONSTRAINT fk_audit_admin FOREIGN KEY (admin_id)
    REFERENCES user(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='审核记录表';

-- 表 8 subscription（订阅表）
CREATE TABLE subscription (
  id          BIGINT       PRIMARY KEY AUTO_INCREMENT COMMENT '订阅标识',
  user_id     BIGINT       NOT NULL COMMENT '订阅用户',
  keyword     VARCHAR(100) NOT NULL COMMENT '订阅关键词',
  create_time DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  CONSTRAINT fk_sub_user FOREIGN KEY (user_id)
    REFERENCES user(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='订阅表';

-- 表 9 participation（参与记录表）
CREATE TABLE participation (
  id           BIGINT       PRIMARY KEY AUTO_INCREMENT COMMENT '记录标识',
  activity_id  BIGINT       NOT NULL COMMENT '参与活动',
  student_no   VARCHAR(12)  NOT NULL COMMENT '参与学生',
  join_time    DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '报名时间',
  earned_score DECIMAL(7,1) DEFAULT 0 COMMENT '实际获得积分',
  CONSTRAINT fk_part_activity FOREIGN KEY (activity_id)
    REFERENCES activity(id),
  CONSTRAINT fk_part_student FOREIGN KEY (student_no)
    REFERENCES student_profile(student_no)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='参与记录表';

-- 表 10 reminder_rule（提醒规则表）
CREATE TABLE reminder_rule (
  id            BIGINT       PRIMARY KEY AUTO_INCREMENT COMMENT '规则标识',
  user_id       BIGINT       NOT NULL COMMENT '设置用户',
  category_code VARCHAR(20)  COMMENT '关注类别',
  min_score     DECIMAL(7,1) DEFAULT 0 COMMENT '最低分值',
  keyword       VARCHAR(100) COMMENT '附加关键词',
  enabled       TINYINT      DEFAULT 1 COMMENT '是否启用',
  CONSTRAINT fk_remind_user FOREIGN KEY (user_id)
    REFERENCES user(id),
  CONSTRAINT fk_remind_cat FOREIGN KEY (category_code)
    REFERENCES score_category(code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='提醒规则表';

-- 表 11 notified_record（已提醒记录表）
-- 按天去重：同一活动同一用户同一天不重复提醒，跨天可再次提醒。
CREATE TABLE notified_record (
  id          BIGINT       PRIMARY KEY AUTO_INCREMENT COMMENT '记录标识',
  activity_id BIGINT       NOT NULL COMMENT '被提醒活动',
  user_id     BIGINT       NOT NULL COMMENT '接收用户',
  notify_time DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '提醒时间',
  notify_date DATE         NOT NULL COMMENT '提醒日期（供去重唯一键使用）',
  UNIQUE KEY uk_notified (activity_id, user_id, notify_date),
  CONSTRAINT fk_notified_activity FOREIGN KEY (activity_id)
    REFERENCES activity(id),
  CONSTRAINT fk_notified_user FOREIGN KEY (user_id)
    REFERENCES user(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='已提醒记录表';

-- ============================================================
-- 建表完成后再执行：两个数据库账号与表级授权
-- 密码请自己替换，不要提交到 git（真实 config.properties 已被忽略）
-- ============================================================
-- CREATE USER 'radar_admin'@'localhost'  IDENTIFIED BY '换成强密码A';
-- CREATE USER 'radar_reader'@'localhost' IDENTIFIED BY '换成强密码B';
-- GRANT ALL PRIVILEGES ON radar.* TO 'radar_admin'@'localhost';
-- GRANT SELECT ON radar.* TO 'radar_reader'@'localhost';
-- GRANT SELECT, INSERT, UPDATE, DELETE ON radar.subscription    TO 'radar_reader'@'localhost';
-- GRANT SELECT, INSERT, UPDATE, DELETE ON radar.reminder_rule   TO 'radar_reader'@'localhost';
-- FLUSH PRIVILEGES;
