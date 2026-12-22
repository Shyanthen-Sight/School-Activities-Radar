-- MySQL dump 10.13  Distrib 8.0.46, for Win64 (x86_64)
--
-- Host: localhost    Database: radar
-- ------------------------------------------------------
-- Server version	8.0.46

/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!50503 SET NAMES utf8mb4 */;
/*!40103 SET @OLD_TIME_ZONE=@@TIME_ZONE */;
/*!40103 SET TIME_ZONE='+00:00' */;
/*!40014 SET @OLD_UNIQUE_CHECKS=@@UNIQUE_CHECKS, UNIQUE_CHECKS=0 */;
/*!40014 SET @OLD_FOREIGN_KEY_CHECKS=@@FOREIGN_KEY_CHECKS, FOREIGN_KEY_CHECKS=0 */;
/*!40101 SET @OLD_SQL_MODE=@@SQL_MODE, SQL_MODE='NO_AUTO_VALUE_ON_ZERO' */;
/*!40111 SET @OLD_SQL_NOTES=@@SQL_NOTES, SQL_NOTES=0 */;

--
-- Current Database: `radar`
--

CREATE DATABASE /*!32312 IF NOT EXISTS*/ `radar` /*!40100 DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci */ /*!80016 DEFAULT ENCRYPTION='N' */;

USE `radar`;

--
-- Table structure for table `activity`
--

DROP TABLE IF EXISTS `activity`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `activity` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '活动标识',
  `title` varchar(200) NOT NULL COMMENT '标题（去重键之一）',
  `source` varchar(30) NOT NULL COMMENT 'mock / web / wisedu',
  `type` varchar(30) NOT NULL COMMENT 'Lecture / Competition / Volunteer',
  `category_code` varchar(20) DEFAULT NULL COMMENT '归入六类',
  `event_time` datetime NOT NULL COMMENT '活动时间（去重键之一）',
  `location` varchar(100) DEFAULT NULL COMMENT '地点',
  `rule_desc` varchar(200) DEFAULT NULL COMMENT '计分规则描述（避免与 score_rule 表同名）',
  `estimated_score` decimal(7,1) DEFAULT '0.0' COMMENT '积分估值',
  `deadline` datetime DEFAULT NULL COMMENT '报名截止',
  `status` tinyint DEFAULT '0' COMMENT '0 待发布，1 已发布，2 已结束',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '入库时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_title_time` (`title`,`event_time`),
  KEY `fk_activity_cat` (`category_code`),
  CONSTRAINT `fk_activity_cat` FOREIGN KEY (`category_code`) REFERENCES `score_category` (`code`)
) ENGINE=InnoDB AUTO_INCREMENT=30 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='活动表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `activity`
--

LOCK TABLES `activity` WRITE;
/*!40000 ALTER TABLE `activity` DISABLE KEYS */;
INSERT INTO `activity` VALUES (1,'心理健康主题讲座','mock','Lecture','DE','2026-12-24 19:00:00','学生活动中心','按时长计分',1.0,'2026-12-23 18:00:00',1,'2026-12-21 21:57:36'),(2,'人工智能导论专题讲座','mock','Lecture','INT','2026-12-26 14:00:00','图书馆报告厅','按时长计分，2积分/小时',4.0,'2026-12-25 18:00:00',1,'2026-12-21 21:57:36'),(3,'校园志愿服务：图书馆整理','mock','Volunteer','LE','2026-12-28 09:00:00','图书馆','按服务小时计分',3.0,'2026-12-27 20:00:00',1,'2026-12-21 21:57:36'),(4,'校园马拉松志愿者','mock','Volunteer','PE','2026-12-30 08:00:00','操场','按服务小时计分',5.0,'2026-12-29 18:00:00',1,'2026-12-21 21:57:36'),(5,'大学生程序设计竞赛','mock','Competition','INT','2027-01-05 09:00:00','信息楼','按级别×奖项计分',8.0,'2026-12-30 18:00:00',1,'2026-12-21 21:57:36'),(6,'非遗文化体验工作坊','mock','Lecture','AE','2027-01-08 15:00:00','艺术中心','按时长计分',2.0,'2027-01-06 18:00:00',1,'2026-12-21 21:57:36'),(7,'社区劳动实践','mock','Volunteer','LE','2027-01-10 08:30:00','校门口','按服务小时计分',4.0,'2027-01-08 18:00:00',0,'2026-12-21 21:57:36'),(8,'篮球联赛决赛','mock','Competition','PE','2027-01-12 16:00:00','体育馆','按级别×奖项计分',6.0,'2027-01-10 18:00:00',0,'2026-12-21 21:57:36');
/*!40000 ALTER TABLE `activity` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `audit_log`
--

DROP TABLE IF EXISTS `audit_log`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `audit_log` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '审核记录标识',
  `record_id` bigint NOT NULL COMMENT '被审核流水',
  `admin_id` bigint NOT NULL COMMENT '审核管理员',
  `action` varchar(20) NOT NULL COMMENT '通过或驳回（不启用申诉重提）',
  `comment` varchar(200) DEFAULT NULL COMMENT '审核意见',
  `audit_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '审核时间',
  PRIMARY KEY (`id`),
  KEY `fk_audit_record` (`record_id`),
  KEY `fk_audit_admin` (`admin_id`),
  CONSTRAINT `fk_audit_admin` FOREIGN KEY (`admin_id`) REFERENCES `user` (`id`),
  CONSTRAINT `fk_audit_record` FOREIGN KEY (`record_id`) REFERENCES `score_record` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=17 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='审核记录表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `audit_log`
--

LOCK TABLES `audit_log` WRITE;
/*!40000 ALTER TABLE `audit_log` DISABLE KEYS */;
INSERT INTO `audit_log` VALUES (1,1,1,'通过','材料齐全','2026-12-21 21:57:36'),(2,2,1,'通过','材料齐全','2026-12-21 21:57:36'),(3,9,1,'通过','材料齐全','2026-12-21 21:57:36'),(4,10,1,'驳回','缺少参与证明，请补交','2026-12-21 21:57:36');
/*!40000 ALTER TABLE `audit_log` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `notified_record`
--

DROP TABLE IF EXISTS `notified_record`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `notified_record` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '记录标识',
  `activity_id` bigint NOT NULL COMMENT '被提醒活动',
  `user_id` bigint NOT NULL COMMENT '接收用户',
  `notify_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '提醒时间',
  `notify_date` date NOT NULL COMMENT '提醒日期（供去重唯一键使用）',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_notified` (`activity_id`,`user_id`,`notify_date`),
  KEY `fk_notified_user` (`user_id`),
  CONSTRAINT `fk_notified_activity` FOREIGN KEY (`activity_id`) REFERENCES `activity` (`id`),
  CONSTRAINT `fk_notified_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=9 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='已提醒记录表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `notified_record`
--

LOCK TABLES `notified_record` WRITE;
/*!40000 ALTER TABLE `notified_record` DISABLE KEYS */;
INSERT INTO `notified_record` VALUES (1,1,2,'2026-12-22 10:00:00','2026-12-22'),(2,3,2,'2026-12-22 10:05:00','2026-12-22'),(3,1,2,'2026-12-23 10:00:00','2026-12-23'),(4,2,2,'2026-12-22 09:51:44','2026-12-22'),(5,4,2,'2026-12-22 09:51:44','2026-12-22'),(6,5,2,'2026-12-22 09:51:44','2026-12-22'),(7,7,2,'2026-12-22 09:51:44','2026-12-22'),(8,8,2,'2026-12-22 09:51:44','2026-12-22');
/*!40000 ALTER TABLE `notified_record` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `participation`
--

DROP TABLE IF EXISTS `participation`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `participation` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '记录标识',
  `activity_id` bigint NOT NULL COMMENT '参与活动',
  `student_no` varchar(12) NOT NULL COMMENT '参与学生',
  `join_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '报名时间',
  `earned_score` decimal(7,1) DEFAULT '0.0' COMMENT '实际获得积分',
  PRIMARY KEY (`id`),
  KEY `fk_part_activity` (`activity_id`),
  KEY `fk_part_student` (`student_no`),
  CONSTRAINT `fk_part_activity` FOREIGN KEY (`activity_id`) REFERENCES `activity` (`id`),
  CONSTRAINT `fk_part_student` FOREIGN KEY (`student_no`) REFERENCES `student_profile` (`student_no`)
) ENGINE=InnoDB AUTO_INCREMENT=18 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='参与记录表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `participation`
--

LOCK TABLES `participation` WRITE;
/*!40000 ALTER TABLE `participation` DISABLE KEYS */;
INSERT INTO `participation` VALUES (1,1,'202600010001','2026-12-21 21:57:36',2.0),(2,2,'202600010001','2026-12-21 21:57:36',4.0),(3,3,'202600010001','2026-12-21 21:57:36',3.0),(4,5,'202600010002','2026-12-21 21:57:36',8.0),(5,6,'202600010003','2026-12-21 21:57:36',2.0);
/*!40000 ALTER TABLE `participation` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `reminder_rule`
--

DROP TABLE IF EXISTS `reminder_rule`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `reminder_rule` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '规则标识',
  `user_id` bigint NOT NULL COMMENT '设置用户',
  `category_code` varchar(20) DEFAULT NULL COMMENT '关注类别',
  `min_score` decimal(7,1) DEFAULT '0.0' COMMENT '最低分值',
  `keyword` varchar(100) DEFAULT NULL COMMENT '附加关键词',
  `enabled` tinyint DEFAULT '1' COMMENT '是否启用',
  PRIMARY KEY (`id`),
  KEY `fk_remind_user` (`user_id`),
  KEY `fk_remind_cat` (`category_code`),
  CONSTRAINT `fk_remind_cat` FOREIGN KEY (`category_code`) REFERENCES `score_category` (`code`),
  CONSTRAINT `fk_remind_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=4 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='提醒规则表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `reminder_rule`
--

LOCK TABLES `reminder_rule` WRITE;
/*!40000 ALTER TABLE `reminder_rule` DISABLE KEYS */;
INSERT INTO `reminder_rule` VALUES (1,2,'INT',3.0,'竞赛',1),(2,2,'LE',2.0,NULL,1),(3,2,NULL,4.0,NULL,1);
/*!40000 ALTER TABLE `reminder_rule` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `score_category`
--

DROP TABLE IF EXISTS `score_category`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `score_category` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '类别标识',
  `code` varchar(20) NOT NULL COMMENT 'DE/INT/PE/AE/LE/X',
  `name` varchar(30) NOT NULL COMMENT '德育/智育/体育/美育/劳动教育/X模块',
  `description` varchar(200) DEFAULT NULL COMMENT '类别说明',
  `threshold` decimal(7,1) DEFAULT NULL COMMENT '本科门槛参考值；三套身份门槛硬编码在 ScoreRule 策略类',
  PRIMARY KEY (`id`),
  UNIQUE KEY `code` (`code`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='积分类别表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `score_category`
--

LOCK TABLES `score_category` WRITE;
/*!40000 ALTER TABLE `score_category` DISABLE KEYS */;
INSERT INTO `score_category` VALUES (1,'DE','德育','思想品德与行为表现',40.0),(2,'INT','智育','学业、科研与竞赛活动',20.0),(3,'PE','体育','体育锻炼与体育竞赛',20.0),(4,'AE','美育','艺术与文化活动',20.0),(5,'LE','劳动教育','劳动、志愿服务与社会实践',20.0),(6,'X','X模块','拓展类活动',NULL);
/*!40000 ALTER TABLE `score_category` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `score_record`
--

DROP TABLE IF EXISTS `score_record`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `score_record` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '流水标识',
  `student_no` varchar(12) NOT NULL COMMENT '脱敏学号',
  `category_code` varchar(20) DEFAULT NULL COMMENT '积分类别',
  `activity_id` bigint DEFAULT NULL COMMENT '来源活动，手动录入为空',
  `score` decimal(7,1) NOT NULL COMMENT '积分值',
  `reason` varchar(200) DEFAULT NULL COMMENT '得分事由',
  `status` tinyint DEFAULT '0' COMMENT '0 待审核，1 通过，2 驳回',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '记录时间',
  PRIMARY KEY (`id`),
  KEY `idx_sr_status` (`status`),
  KEY `fk_record_student` (`student_no`),
  KEY `fk_record_cat` (`category_code`),
  KEY `fk_record_activity` (`activity_id`),
  CONSTRAINT `fk_record_activity` FOREIGN KEY (`activity_id`) REFERENCES `activity` (`id`),
  CONSTRAINT `fk_record_cat` FOREIGN KEY (`category_code`) REFERENCES `score_category` (`code`),
  CONSTRAINT `fk_record_student` FOREIGN KEY (`student_no`) REFERENCES `student_profile` (`student_no`)
) ENGINE=InnoDB AUTO_INCREMENT=96 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='积分流水表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `score_record`
--

LOCK TABLES `score_record` WRITE;
/*!40000 ALTER TABLE `score_record` DISABLE KEYS */;
INSERT INTO `score_record` VALUES (1,'202600010001','DE',1,2.0,'心理健康主题讲座',1,'2026-12-21 21:57:36'),(2,'202600010001','INT',2,4.0,'人工智能导论专题讲座',1,'2026-12-21 21:57:36'),(3,'202600010001','LE',3,3.0,'图书馆整理志愿服务',1,'2026-12-21 21:57:36'),(4,'202600010002','INT',5,8.0,'程序设计竞赛一等奖',1,'2026-12-21 21:57:36'),(5,'202600010002','PE',4,5.0,'马拉松志愿服务',1,'2026-12-21 21:57:36'),(6,'202600010003','AE',6,2.0,'非遗文化体验工作坊',1,'2026-12-21 21:57:36'),(7,'202600010004','LE',3,3.0,'图书馆整理志愿服务',1,'2026-12-21 21:57:36'),(8,'202600010005','INT',5,6.0,'程序设计竞赛二等奖',1,'2026-12-21 21:57:36'),(9,'202600010006','DE',1,2.0,'心理健康主题讲座',1,'2026-12-21 21:57:36'),(10,'202600010006','X',NULL,1.0,'拓展活动手动录入',2,'2026-12-21 21:57:36'),(11,'202600010007','LE',7,4.0,'社区劳动实践（待审核）',0,'2026-12-21 21:57:36'),(18,'202600010001','DE',NULL,33.0,'历史成绩导入',1,'2026-12-22 09:44:10'),(19,'202600010001','INT',NULL,46.0,'历史成绩导入',1,'2026-12-22 09:44:10'),(20,'202600010001','PE',NULL,30.0,'历史成绩导入',1,'2026-12-22 09:44:10'),(21,'202600010001','AE',NULL,30.0,'历史成绩导入',1,'2026-12-22 09:44:10'),(22,'202600010001','LE',NULL,32.0,'历史成绩导入',1,'2026-12-22 09:44:10'),(23,'202600010001','X',NULL,30.0,'历史成绩导入',1,'2026-12-22 09:44:10'),(24,'202600010002','DE',NULL,45.0,'历史成绩导入',1,'2026-12-22 09:44:10'),(25,'202600010002','INT',NULL,42.0,'历史成绩导入',1,'2026-12-22 09:44:10'),(26,'202600010002','PE',NULL,20.0,'历史成绩导入',1,'2026-12-22 09:44:10'),(27,'202600010002','AE',NULL,25.0,'历史成绩导入',1,'2026-12-22 09:44:10'),(28,'202600010002','LE',NULL,25.0,'历史成绩导入',1,'2026-12-22 09:44:10'),(29,'202600010002','X',NULL,30.0,'历史成绩导入',1,'2026-12-22 09:44:10'),(30,'202600010003','DE',NULL,45.0,'历史成绩导入',1,'2026-12-22 09:44:10'),(31,'202600010003','INT',NULL,50.0,'历史成绩导入',1,'2026-12-22 09:44:10'),(32,'202600010003','PE',NULL,25.0,'历史成绩导入',1,'2026-12-22 09:44:10'),(33,'202600010003','AE',NULL,23.0,'历史成绩导入',1,'2026-12-22 09:44:10'),(34,'202600010003','LE',NULL,24.8,'历史成绩导入',1,'2026-12-22 09:44:10'),(35,'202600010003','X',NULL,30.0,'历史成绩导入',1,'2026-12-22 09:44:10'),(36,'202600010004','DE',NULL,25.0,'历史成绩导入',1,'2026-12-22 09:44:10'),(37,'202600010004','INT',NULL,20.0,'历史成绩导入',1,'2026-12-22 09:44:10'),(38,'202600010004','PE',NULL,20.0,'历史成绩导入',1,'2026-12-22 09:44:10'),(39,'202600010004','AE',NULL,25.0,'历史成绩导入',1,'2026-12-22 09:44:10'),(40,'202600010004','LE',NULL,22.0,'历史成绩导入',1,'2026-12-22 09:44:10'),(41,'202600010004','X',NULL,15.0,'历史成绩导入',1,'2026-12-22 09:44:10'),(42,'202600010005','DE',NULL,50.0,'历史成绩导入',1,'2026-12-22 09:44:10'),(43,'202600010005','INT',NULL,54.0,'历史成绩导入',1,'2026-12-22 09:44:10'),(44,'202600010005','PE',NULL,30.0,'历史成绩导入',1,'2026-12-22 09:44:10'),(45,'202600010005','AE',NULL,30.0,'历史成绩导入',1,'2026-12-22 09:44:10'),(46,'202600010005','LE',NULL,40.0,'历史成绩导入',1,'2026-12-22 09:44:10'),(47,'202600010005','X',NULL,20.0,'历史成绩导入',1,'2026-12-22 09:44:10'),(48,'202600010006','DE',NULL,38.0,'历史成绩导入',1,'2026-12-22 09:44:10'),(49,'202600010006','INT',NULL,45.0,'历史成绩导入',1,'2026-12-22 09:44:10'),(50,'202600010006','PE',NULL,22.0,'历史成绩导入',1,'2026-12-22 09:44:10'),(51,'202600010006','AE',NULL,24.0,'历史成绩导入',1,'2026-12-22 09:44:10'),(52,'202600010006','LE',NULL,28.0,'历史成绩导入',1,'2026-12-22 09:44:10'),(53,'202600010006','X',NULL,18.0,'历史成绩导入',1,'2026-12-22 09:44:10'),(54,'202600010007','DE',NULL,38.0,'历史成绩导入',1,'2026-12-22 09:44:10'),(55,'202600010007','INT',NULL,30.0,'历史成绩导入',1,'2026-12-22 09:44:10'),(56,'202600010007','PE',NULL,20.0,'历史成绩导入',1,'2026-12-22 09:44:10'),(57,'202600010007','AE',NULL,20.0,'历史成绩导入',1,'2026-12-22 09:44:10'),(58,'202600010007','LE',NULL,22.0,'历史成绩导入',1,'2026-12-22 09:44:10'),(59,'202600010007','X',NULL,10.0,'历史成绩导入',1,'2026-12-22 09:44:10'),(60,'202600010008','DE',NULL,42.0,'历史成绩导入',1,'2026-12-22 09:44:10'),(61,'202600010008','INT',NULL,55.0,'历史成绩导入',1,'2026-12-22 09:44:10'),(62,'202600010008','PE',NULL,28.0,'历史成绩导入',1,'2026-12-22 09:44:10'),(63,'202600010008','AE',NULL,26.0,'历史成绩导入',1,'2026-12-22 09:44:10'),(64,'202600010008','LE',NULL,30.0,'历史成绩导入',1,'2026-12-22 09:44:10'),(65,'202600010008','X',NULL,25.0,'历史成绩导入',1,'2026-12-22 09:44:10'),(66,'202600010009','DE',NULL,30.0,'历史成绩导入',1,'2026-12-22 09:44:10'),(67,'202600010009','INT',NULL,40.0,'历史成绩导入',1,'2026-12-22 09:44:10'),(68,'202600010009','PE',NULL,18.0,'历史成绩导入',1,'2026-12-22 09:44:10'),(69,'202600010009','AE',NULL,22.0,'历史成绩导入',1,'2026-12-22 09:44:10'),(70,'202600010009','LE',NULL,26.0,'历史成绩导入',1,'2026-12-22 09:44:10'),(71,'202600010009','X',NULL,15.0,'历史成绩导入',1,'2026-12-22 09:44:10'),(72,'202600010010','DE',NULL,44.0,'历史成绩导入',1,'2026-12-22 09:44:10'),(73,'202600010010','INT',NULL,48.0,'历史成绩导入',1,'2026-12-22 09:44:10'),(74,'202600010010','PE',NULL,24.0,'历史成绩导入',1,'2026-12-22 09:44:10'),(75,'202600010010','AE',NULL,27.0,'历史成绩导入',1,'2026-12-22 09:44:10'),(76,'202600010010','LE',NULL,32.0,'历史成绩导入',1,'2026-12-22 09:44:10'),(77,'202600010010','X',NULL,28.0,'历史成绩导入',1,'2026-12-22 09:44:10'),(78,'202600010011','DE',NULL,36.0,'历史成绩导入',1,'2026-12-22 09:44:10'),(79,'202600010011','INT',NULL,42.0,'历史成绩导入',1,'2026-12-22 09:44:10'),(80,'202600010011','PE',NULL,21.0,'历史成绩导入',1,'2026-12-22 09:44:10'),(81,'202600010011','AE',NULL,23.0,'历史成绩导入',1,'2026-12-22 09:44:10'),(82,'202600010011','LE',NULL,24.0,'历史成绩导入',1,'2026-12-22 09:44:10'),(83,'202600010011','X',NULL,12.0,'历史成绩导入',1,'2026-12-22 09:44:10'),(84,'202600010012','DE',NULL,41.0,'历史成绩导入',1,'2026-12-22 09:44:10'),(85,'202600010012','INT',NULL,52.0,'历史成绩导入',1,'2026-12-22 09:44:10'),(86,'202600010012','PE',NULL,26.0,'历史成绩导入',1,'2026-12-22 09:44:10'),(87,'202600010012','AE',NULL,29.0,'历史成绩导入',1,'2026-12-22 09:44:10'),(88,'202600010012','LE',NULL,31.0,'历史成绩导入',1,'2026-12-22 09:44:10'),(89,'202600010012','X',NULL,22.0,'历史成绩导入',1,'2026-12-22 09:44:10');
/*!40000 ALTER TABLE `score_record` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `score_rule`
--

DROP TABLE IF EXISTS `score_rule`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `score_rule` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '规则标识',
  `category_code` varchar(20) DEFAULT NULL COMMENT '适用类别',
  `rule_name` varchar(100) NOT NULL COMMENT '规则名称',
  `calc_type` varchar(30) NOT NULL COMMENT 'BY_HOURS / BY_AWARD / BY_SERVICE',
  `min_score` decimal(7,1) DEFAULT '0.0' COMMENT '单次下限',
  `max_score` decimal(7,1) DEFAULT NULL COMMENT '单次上限',
  `threshold` decimal(7,1) DEFAULT NULL COMMENT '规则参考门槛（判定以 ScoreRule 策略为准）',
  `enabled` tinyint DEFAULT '1' COMMENT '是否启用',
  PRIMARY KEY (`id`),
  KEY `fk_rule_cat` (`category_code`),
  CONSTRAINT `fk_rule_cat` FOREIGN KEY (`category_code`) REFERENCES `score_category` (`code`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='积分规则表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `score_rule`
--

LOCK TABLES `score_rule` WRITE;
/*!40000 ALTER TABLE `score_rule` DISABLE KEYS */;
INSERT INTO `score_rule` VALUES (1,'DE','讲座按时长计分','BY_HOURS',0.2,5.0,40.0,1),(2,'INT','竞赛按级别奖项计分','BY_AWARD',1.0,10.0,20.0,1),(3,'PE','体育活动按时长计分','BY_HOURS',0.2,5.0,20.0,1),(4,'AE','美育活动按参与计分','BY_SERVICE',0.2,5.0,20.0,1),(5,'LE','志愿服务按小时计分','BY_SERVICE',0.2,8.0,20.0,1),(6,'X','拓展活动按参与计分','BY_SERVICE',0.2,5.0,NULL,1);
/*!40000 ALTER TABLE `score_rule` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `student_profile`
--

DROP TABLE IF EXISTS `student_profile`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `student_profile` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '记录标识',
  `student_no` varchar(12) NOT NULL COMMENT '脱敏学号',
  `name` varchar(30) DEFAULT NULL COMMENT '脱敏姓名',
  `gender` varchar(4) DEFAULT NULL COMMENT '男 / 女',
  `major` varchar(50) DEFAULT NULL COMMENT '专业',
  `class_name` varchar(50) DEFAULT NULL COMMENT '班级',
  `grade` varchar(20) DEFAULT NULL COMMENT '年级',
  `student_type` varchar(20) NOT NULL COMMENT '本科 / 专升本 / 研究生',
  `de_score` decimal(7,1) DEFAULT '0.0' COMMENT '德育快照分值',
  `int_score` decimal(7,1) DEFAULT '0.0' COMMENT '智育快照分值',
  `pe_score` decimal(7,1) DEFAULT '0.0' COMMENT '体育快照分值',
  `ae_score` decimal(7,1) DEFAULT '0.0' COMMENT '美育快照分值',
  `le_score` decimal(7,1) DEFAULT '0.0' COMMENT '劳动教育快照分值',
  `x_score` decimal(7,1) DEFAULT '0.0' COMMENT 'X 模块快照分值',
  PRIMARY KEY (`id`),
  UNIQUE KEY `student_no` (`student_no`)
) ENGINE=InnoDB AUTO_INCREMENT=13 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='学生画像表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `student_profile`
--

LOCK TABLES `student_profile` WRITE;
/*!40000 ALTER TABLE `student_profile` DISABLE KEYS */;
INSERT INTO `student_profile` VALUES (1,'202600010001','同学A','女','计算机科学与技术','计科1班','2026级','本科',35.0,50.0,30.0,30.0,35.0,30.0),(2,'202600010002','同学B','男','计算机科学与技术','计科1班','2026级','本科',45.0,50.0,25.0,25.0,25.0,30.0),(3,'202600010003','同学C','女','软件工程','软工2班','2026级','本科',45.0,50.0,25.0,25.0,24.8,30.0),(4,'202600010004','同学D','男','大数据管理与应用','大数据1班','2026级','专升本',25.0,20.0,20.0,25.0,25.0,15.0),(5,'202600010005','同学E','女','计算机科学与技术','计科1班','2026级','研究生',50.0,60.0,30.0,30.0,40.0,20.0),(6,'202600010006','同学F','男','软件工程','软工2班','2026级','本科',40.0,45.0,22.0,24.0,28.0,18.0),(7,'202600010007','同学G','女','大数据管理与应用','大数据1班','2026级','本科',38.0,30.0,20.0,20.0,22.0,10.0),(8,'202600010008','同学H','男','计算机科学与技术','计科2班','2026级','本科',42.0,55.0,28.0,26.0,30.0,25.0),(9,'202600010009','同学I','女','软件工程','软工1班','2026级','本科',30.0,40.0,18.0,22.0,26.0,15.0),(10,'202600010010','同学J','男','大数据管理与应用','大数据2班','2026级','本科',44.0,48.0,24.0,27.0,32.0,28.0),(11,'202600010011','同学K','女','计算机科学与技术','计科2班','2026级','本科',36.0,42.0,21.0,23.0,24.0,12.0),(12,'202600010012','同学L','男','软件工程','软工2班','2026级','本科',41.0,52.0,26.0,29.0,31.0,22.0);
/*!40000 ALTER TABLE `student_profile` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `subscription`
--

DROP TABLE IF EXISTS `subscription`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `subscription` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '订阅标识',
  `user_id` bigint NOT NULL COMMENT '订阅用户',
  `keyword` varchar(100) NOT NULL COMMENT '订阅关键词',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `fk_sub_user` (`user_id`),
  CONSTRAINT `fk_sub_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=4 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='订阅表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `subscription`
--

LOCK TABLES `subscription` WRITE;
/*!40000 ALTER TABLE `subscription` DISABLE KEYS */;
INSERT INTO `subscription` VALUES (1,2,'竞赛','2026-12-21 21:57:36'),(2,2,'志愿','2026-12-21 21:57:36'),(3,2,'讲座','2026-12-21 21:57:36');
/*!40000 ALTER TABLE `subscription` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `user`
--

DROP TABLE IF EXISTS `user`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `user` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '用户标识',
  `username` varchar(50) NOT NULL COMMENT '登录用户名',
  `password_hash` varchar(100) NOT NULL COMMENT 'BCrypt 哈希，不存明文',
  `role` varchar(20) NOT NULL COMMENT 'ADMIN / USER',
  `db_account` varchar(50) NOT NULL COMMENT 'radar_admin / radar_reader',
  `status` tinyint DEFAULT '1' COMMENT '1 启用，0 禁用',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `username` (`username`)
) ENGINE=InnoDB AUTO_INCREMENT=3 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='用户表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `user`
--

LOCK TABLES `user` WRITE;
/*!40000 ALTER TABLE `user` DISABLE KEYS */;
INSERT INTO `user` VALUES (1,'admin','$2b$10$c2Nc359fUmHC2PikgA2wo.wGpr8jcI78rouQwIr4a/Yc1Z7HauC32','ADMIN','radar_admin',1,'2026-12-21 21:57:36'),(2,'student','$2b$10$.AjbVXogfZtJubLMpu1E1uRdUUXveXeNNnhwfElaxvNDFgdqbscA.','USER','radar_reader',1,'2026-12-21 21:57:36');
/*!40000 ALTER TABLE `user` ENABLE KEYS */;
UNLOCK TABLES;
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;

-- Dump completed on 2026-12-22 10:00:16
