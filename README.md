# 校园活动雷达（二课积分助手）

Java 后端课程设计项目：双端 CLI（学生端 / 管理端）+ MySQL 真库 + 外置配置 fat jar。
核心功能包括活动发布与报名、积分审核、学生画像、达标判定、订阅提醒、图表统计和用户管理。

## 1. 环境

- JDK 17 及以上（pom 中 `maven.compiler.release=17`）
- Maven 3.9+
- MySQL 8.0+
- 数据库名：`radar`，字符集 `utf8mb4`

## 2. 数据库初始化

在 MySQL 执行：

```sql
CREATE DATABASE IF NOT EXISTS radar
  DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE radar;
SOURCE schema.sql;
SOURCE data.sql;
```

创建程序使用的两个数据库账号：

```sql
CREATE USER IF NOT EXISTS 'radar_reader'@'localhost' IDENTIFIED BY '只读账号密码';
GRANT SELECT ON radar.* TO 'radar_reader'@'localhost';
GRANT SELECT, INSERT, UPDATE, DELETE ON radar.subscription TO 'radar_reader'@'localhost';
GRANT SELECT, INSERT, UPDATE, DELETE ON radar.reminder_rule TO 'radar_reader'@'localhost';

CREATE USER IF NOT EXISTS 'radar_admin'@'localhost' IDENTIFIED BY '管理账号密码';
GRANT SELECT, INSERT, UPDATE, DELETE ON radar.* TO 'radar_admin'@'localhost';

FLUSH PRIVILEGES;
```

说明：

- `radar_reader`：只读账号，用于登录校验、学生端查询、图表统计。
- `radar_admin`：业务写账号，用于报名、审核、发布活动、数据同步等。
- 应用内管理员 / 学生账号来自 `user` 表，与上述数据库账号不是同一层概念。

## 3. 外置配置

复制示例配置并填写：

```bash
cp config.properties.example config.properties
```

`config.properties` 已在 `.gitignore` 中，不会提交。关键项：

```properties
db.url=jdbc:mysql://localhost:3306/radar?useSSL=false&serverTimezone=Asia/Shanghai&characterEncoding=utf8&allowPublicKeyRetrieval=true
db.user=数据库用户名
db.password=数据库密码
db.radar_reader.user=radar_reader
db.radar_reader.password=只读账号密码
db.radar_admin.user=radar_admin
db.radar_admin.password=管理账号密码
```

`config.properties` 必须放在**运行目录**下，fat jar 不会把它打进包里。

## 4. 构建与运行

```bash
mvn clean package
java -jar target/campus-radar-1.0.0.jar
```

也可直接运行项目根目录的：

```bat
rebuild-and-run.bat
```

测试：

```bash
mvn test
```

## 5. 登录账号

- 管理员：`admin` / `admin123`
- 学生：用户名 = 学号，密码 = 学号后 6 位

学生登录后只能查询自己的档案、流水、订阅和提醒数据。

## 6. 菜单概览

学生端：

1. 全部活动
2. 报名参与活动
3. 我的订阅
4. 订阅匹配
5. 新活动提醒
6. 提醒规则设置
7. 我的达标档案
8. 我的数据图表（我的分 vs 同年级同身份平均分）
0. 退出登录

管理端：

1. 全部活动
2. 按积分排序
3. 发布活动
4. 删除活动
5. 学生画像
6. 按学号查询
7. 积分规则
8. 积分审核
9. 分类统计
10. 图表统计
11. 订阅管理
12. 用户管理
13. 数据源切换
0. 退出登录

## 7. 数据口径

项目中有两套口径，界面已分别标注：

- **画像快照口径**：`student_profile` 表中的六类分，用于管理端图表和用户端“我的数据图表”。
- **审核流水口径**：`score_record` 中 `status=1` 的审核通过流水，用于“我的达标档案”和达标判定。

用户端“我的数据图表”只统计**同年级 + 同身份**学生的平均分；本科 / 专升本 / 研究生分开计算，研究生只统计不判定。

## 8. 工程结构

```text
src/main/java/com/campus/radar/
├── auth/      认证与登录结果
├── dao/       数据库访问
├── entity/    活动实体与工厂
├── fetch/     数据源采集
├── model/     学生画像实体
├── service/   业务服务与达标规则
├── util/      数据库连接工具
└── view/      CLI 界面
```

测试数据来自真实 Excel 导入：1865 名学生，7336 条审核通过流水。
