# -*- coding: utf-8 -*-
"""从真实明细 CSV 生成 radar 库完整初始化脚本 data.sql。
数据源：12月原始数据.csv（本校真实 Excel 的 12月原始数据 sheet，1865 名学生）
口径：非学生表（类别/账号/活动/规则/订阅/提醒）保留演示数据，
      学生画像与积分流水全部替换为真实数据，使 F07 达标判定口径与画像一致。
演示学号：232154101137（夏飞，本科，合计200.0 达标临界）。
"""
import csv
from pathlib import Path

CSV_PATH = Path(r'C:/Users/Shyanthen/WorkBuddy/spaces/2026_12_21_18-12-23/.sheet-materials/20261222_095440/12月原始数据.csv')
OUT_PATH = Path(r'D:/Desktop/JavaPratical/data.sql')
DEMO_NO = '232154101137'


def esc(s):
    return str(s).replace('\\', '\\\\').replace("'", "''")


def num(v):
    v = (v or '').strip()
    if not v:
        return '0.0'
    try:
        f = float(v)
        return str(int(f)) if f == int(f) else str(round(f, 1))
    except ValueError:
        return '0.0'


def stype(row):
    cat, cls = row[6].strip(), row[4]
    if cat == '研究生':
        return '研究生'
    if '专科起点' in cls:
        return '专升本'
    return '本科'


with open(CSV_PATH, encoding='utf-8-sig', newline='') as f:
    rows = list(csv.reader(f))[1:]

profile_rows = []
record_rows = []
cats = [7, 8, 9, 10, 11, 12]
for r in rows:
    if not r or not r[0].strip():
        continue
    no, name, gender = r[0].strip(), r[1].strip(), r[2].strip()
    major, cls = r[3].strip(), r[4].strip()
    grade = r[5].strip() + '级'
    t = stype(r)
    scores = [num(r[i]) for i in cats]
    profile_rows.append(
        "('%s','%s','%s','%s','%s','%s','%s',%s)" %
        (esc(no), esc(name), esc(gender), esc(major), esc(cls), esc(grade), t, ','.join(scores))
    )
    for code, sc in zip(['DE', 'INT', 'PE', 'AE', 'LE', 'X'], scores):
        if float(sc) != 0:
            record_rows.append("('%s','%s',NULL,%s,'历史成绩导入',1)" % (esc(no), code, sc))

L = []
L.append('-- ============================================================')
L.append('-- 校园活动雷达（二课积分助手）· 初始化数据')
L.append('-- 学生画像与积分流水：本校真实数据（截止 2026.12.15，1865 人）')
L.append('-- 非学生表：类别/账号/活动/规则/订阅/提醒 为功能演示数据')
L.append('-- 由 gen_real_data.py 生成，勿手工编辑；执行前提：schema.sql 已建好 11 张表')
L.append('-- ============================================================')
L.append('USE radar;')
L.append('SET FOREIGN_KEY_CHECKS=0;')
for t in ['audit_log', 'participation', 'notified_record', 'reminder_rule',
          'subscription', 'score_record', 'student_profile', 'activity',
          'score_rule', 'score_category', 'user']:
    L.append('DELETE FROM %s;' % t)
L.append('SET FOREIGN_KEY_CHECKS=1;')
# 重置自增，保证流水 id 从 1 开始，审核/参与记录可稳定引用
for t in ['audit_log', 'participation', 'notified_record', 'reminder_rule',
          'subscription', 'score_record', 'student_profile', 'activity',
          'score_rule', 'score_category', 'user']:
    L.append('ALTER TABLE %s AUTO_INCREMENT=1;' % t)
L.append('')

L.append('-- 1. 积分类别（六类，本校口径）')
L.append("""INSERT INTO score_category (code, name, description, threshold) VALUES
('DE',  '德育',     '思想品德与行为表现',        40.0),
('INT', '智育',     '学业、科研与竞赛活动',      20.0),
('PE',  '体育',     '体育锻炼与体育竞赛',        20.0),
('AE',  '美育',     '艺术与文化活动',            20.0),
('LE',  '劳动教育', '劳动、志愿服务与社会实践',  20.0),
('X',   'X模块',    '拓展类活动',                NULL);""")
L.append('')

L.append('-- 2. 学生画像（本校真实数据，1865 人；六类分为快照，与流水汇总一致）')
B = 100
for i in range(0, len(profile_rows), B):
    chunk = ',\n'.join(profile_rows[i:i + B])
    L.append('INSERT INTO student_profile\n(student_no,name,gender,major,class_name,grade,student_type,de_score,int_score,pe_score,ae_score,le_score,x_score) VALUES\n%s;' % chunk)
L.append('')

L.append('-- 3. 登录用户（BCrypt 哈希；明文 admin123 / user123）')
L.append("""INSERT INTO user (username, password_hash, role, db_account, status) VALUES
('admin',   '$2b$10$c2Nc359fUmHC2PikgA2wo.wGpr8jcI78rouQwIr4a/Yc1Z7HauC32', 'ADMIN', 'radar_admin',  1),
('student', '$2b$10$.AjbVXogfZtJubLMpu1E1uRdUUXveXeNNnhwfElaxvNDFgdqbscA.', 'USER',  'radar_reader', 1);""")
L.append('')

L.append('-- 4. 活动（三类：Lecture / Competition / Volunteer）')
L.append("""INSERT INTO activity
(title, source, type, category_code, event_time, location, rule_desc, estimated_score, deadline, status) VALUES
('心理健康主题讲座',       'mock','Lecture',    'DE', '2026-12-24 19:00:00','学生活动中心','按时长计分',1.0,'2026-12-23 18:00:00',1),
('人工智能导论专题讲座',   'mock','Lecture',    'INT','2026-12-26 14:00:00','图书馆报告厅','按时长计分，2积分/小时',4.0,'2026-12-25 18:00:00',1),
('校园志愿服务：图书馆整理','mock','Volunteer', 'LE', '2026-12-28 09:00:00','图书馆','按服务小时计分',3.0,'2026-12-27 20:00:00',1),
('校园马拉松志愿者',       'mock','Volunteer',  'PE', '2026-12-30 08:00:00','操场','按服务小时计分',5.0,'2026-12-29 18:00:00',1),
('大学生程序设计竞赛',     'mock','Competition','INT','2027-01-05 09:00:00','信息楼','按级别×奖项计分',8.0,'2026-12-30 18:00:00',1),
('非遗文化体验工作坊',     'mock','Lecture',    'AE', '2027-01-08 15:00:00','艺术中心','按时长计分',2.0,'2027-01-06 18:00:00',1),
('社区劳动实践',           'mock','Volunteer',  'LE', '2027-01-10 08:30:00','校门口','按服务小时计分',4.0,'2027-01-08 18:00:00',0),
('篮球联赛决赛',           'mock','Competition','PE', '2027-01-12 16:00:00','体育馆','按级别×奖项计分',6.0,'2027-01-10 18:00:00',0);""")
L.append('')

L.append('-- 5. 积分规则')
L.append("""INSERT INTO score_rule (category_code, rule_name, calc_type, min_score, max_score, threshold, enabled) VALUES
('DE', '讲座按时长计分',     'BY_HOURS',  0.2, 5.0, 40.0, 1),
('INT','竞赛按级别奖项计分', 'BY_AWARD',  1.0,10.0, 20.0, 1),
('PE', '体育活动按时长计分', 'BY_HOURS',  0.2, 5.0, 20.0, 1),
('AE', '美育活动按参与计分', 'BY_SERVICE',0.2, 5.0, 20.0, 1),
('LE', '志愿服务按小时计分', 'BY_SERVICE',0.2, 8.0, 20.0, 1),
('X',  '拓展活动按参与计分', 'BY_SERVICE',0.2, 5.0, NULL, 1);""")
L.append('')

L.append('-- 6. 积分流水（真实历史成绩，status=1；合计与画像快照一致）')
for i in range(0, len(record_rows), B):
    chunk = ',\n'.join(record_rows[i:i + B])
    L.append('INSERT INTO score_record\n(student_no,category_code,activity_id,score,reason,status) VALUES\n%s;' % chunk)
L.append('')

L.append('-- 7. 审核记录（指向真实流水 id 1、2；admin id=1）')
L.append("""INSERT INTO audit_log (record_id, admin_id, action, comment) VALUES
(1,1,'通过','历史成绩导入核验'),
(2,1,'通过','历史成绩导入核验');""")
L.append('')

L.append('-- 8. 订阅关键词')
L.append("INSERT INTO subscription (user_id, keyword) VALUES (2,'竞赛'),(2,'志愿'),(2,'讲座');")
L.append('')

L.append('-- 9. 参与记录（绑定演示学生与活动）')
L.append("""INSERT INTO participation (activity_id, student_no, earned_score) VALUES
(1,'%s',1.0),
(2,'%s',4.0),
(5,'%s',8.0);""" % (DEMO_NO, DEMO_NO, DEMO_NO))
L.append('')

L.append('-- 10. 提醒规则')
L.append("""INSERT INTO reminder_rule (user_id, category_code, min_score, keyword, enabled) VALUES
(2,'INT',3.0,'竞赛',1),
(2,'LE', 2.0,NULL,  1),
(2,NULL, 4.0,NULL,  1);""")
L.append('')

L.append('-- 11. 已提醒记录')
L.append("""INSERT INTO notified_record (activity_id, user_id, notify_time, notify_date) VALUES
(1,2,'2026-12-22 10:00:00','2026-12-22'),
(3,2,'2026-12-22 10:05:00','2026-12-22'),
(1,2,'2026-12-23 10:00:00','2026-12-23');""")

OUT_PATH.write_text('\n'.join(L), encoding='utf-8')
print('画像行数:', len(profile_rows))
print('流水行数:', len(record_rows))
print('data.sql:', OUT_PATH, '大小:', OUT_PATH.stat().st_size, 'bytes')
