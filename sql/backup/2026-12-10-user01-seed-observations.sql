-- MySQL dump 10.13  Distrib 8.4.13, for macos15 (arm64)
--
-- Host: localhost    Database: senzhi
-- ------------------------------------------------------
-- Server version	8.4.13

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
-- Table structure for table `observation`
--

DROP TABLE IF EXISTS `observation`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `observation` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint NOT NULL,
  `org_id` bigint DEFAULT NULL,
  `task_id` bigint DEFAULT NULL,
  `work_area_id` bigint DEFAULT NULL,
  `survey_site_id` bigint DEFAULT NULL,
  `point_id` bigint DEFAULT NULL,
  `flight_id` bigint DEFAULT NULL,
  `plan_version` int NOT NULL DEFAULT '1',
  `species_id` bigint DEFAULT NULL,
  `individual_id` bigint DEFAULT NULL COMMENT '关联个体库individual.id；历史记录/待鉴定/群体计数可为空',
  `tentative_name` varchar(120) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL,
  `observed_at` datetime NOT NULL,
  `quantity` int NOT NULL,
  `habitat` varchar(300) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL,
  `description` varchar(4000) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL,
  `longitude` decimal(12,6) NOT NULL,
  `latitude` decimal(12,6) NOT NULL,
  `coordinate_system` varchar(40) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL,
  `location_source` varchar(40) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL,
  `source_type` varchar(40) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL,
  `source_id` bigint DEFAULT NULL,
  `public_scope` varchar(40) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL,
  `status` varchar(40) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT 'DRAFT',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted` tinyint NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_m8_obs_source` (`source_type`,`source_id`,`user_id`),
  KEY `idx_m8_obs_task` (`task_id`,`plan_version`,`deleted`,`status`),
  KEY `idx_m8_obs_user` (`user_id`,`deleted`),
  KEY `idx_m8_obs_species` (`species_id`,`deleted`,`status`),
  KEY `idx_m8_obs_individual` (`individual_id`,`deleted`)
) ENGINE=InnoDB AUTO_INCREMENT=24 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `observation`
--
-- WHERE:  user_id=3 AND source_type IN ('FIELD','MANUAL')

LOCK TABLES `observation` WRITE;
/*!40000 ALTER TABLE `observation` DISABLE KEYS */;
INSERT INTO `observation` VALUES (1,3,1,NULL,1,NULL,NULL,NULL,1,10,NULL,'待鉴定','2026-12-01 09:00:00',2,'城市上空','悬停后俯冲捕食，尾羽张开',115.501000,40.519000,'WGS84','SIMULATED','MANUAL',880001,'PUBLIC','APPROVED','2026-12-03 18:06:25','2026-12-06 14:42:20',0),(2,3,1,NULL,1,NULL,NULL,NULL,1,25,NULL,'待鉴定','2026-12-01 09:00:00',3,'校园草坪','地面啄食，颈部黑斑明显',115.501000,40.519000,'WGS84','SIMULATED','MANUAL',880002,'PUBLIC','APPROVED','2026-12-03 18:06:25','2026-12-06 14:42:20',0),(3,3,1,NULL,1,NULL,NULL,NULL,1,5,NULL,'待鉴定','2026-12-01 09:00:00',4,'行道树','羽状复叶，树皮灰褐纵裂',115.501000,40.519000,'WGS84','SIMULATED','MANUAL',880003,'PUBLIC','APPROVED','2026-12-03 18:06:25','2026-12-06 14:42:20',0),(4,3,1,NULL,1,NULL,NULL,NULL,1,NULL,NULL,'待鉴定','2026-12-01 09:00:00',5,'构造林地生境','M8初始化演示记录，非真实专家鉴定，媒体需联调供给',115.501000,40.519000,'WGS84','SIMULATED','MANUAL',880004,'PRIVATE','APPROVED','2026-12-03 18:06:25','2026-12-03 18:06:25',0),(5,3,1,NULL,1,NULL,NULL,NULL,1,NULL,NULL,'待鉴定','2026-12-01 09:00:00',1,'构造林地生境','M8初始化演示记录，非真实专家鉴定，媒体需联调供给',115.501000,40.519000,'WGS84','SIMULATED','MANUAL',880005,'PRIVATE','APPROVED','2026-12-03 18:06:25','2026-12-03 18:06:25',0),(6,3,1,3,1,NULL,NULL,NULL,1,NULL,NULL,'待鉴定','2026-12-01 09:00:00',2,'构造林地生境','M8初始化演示记录，非真实专家鉴定，媒体需联调供给',115.501000,40.519000,'WGS84','SIMULATED','FIELD',880006,'PRIVATE','DRAFT','2026-12-03 18:06:25','2026-12-03 18:06:25',0),(7,3,1,3,1,NULL,NULL,NULL,1,NULL,NULL,'待鉴定','2026-12-01 09:00:00',3,'构造林地生境','M8初始化演示记录，非真实专家鉴定，媒体需联调供给',115.501000,40.519000,'WGS84','SIMULATED','FIELD',880007,'PRIVATE','DRAFT','2026-12-03 18:06:25','2026-12-03 18:06:25',0),(8,3,1,3,1,NULL,NULL,NULL,1,NULL,NULL,'待鉴定','2026-12-01 09:00:00',4,'构造林地生境','M8初始化演示记录，非真实专家鉴定，媒体需联调供给',115.501000,40.519000,'WGS84','SIMULATED','FIELD',880008,'PRIVATE','DRAFT','2026-12-03 18:06:25','2026-12-03 18:06:25',0),(9,3,1,3,1,NULL,NULL,NULL,1,NULL,NULL,'待鉴定','2026-12-01 09:00:00',5,'构造林地生境','M8初始化演示记录，非真实专家鉴定，媒体需联调供给',115.501000,40.519000,'WGS84','SIMULATED','FIELD',880009,'PRIVATE','DRAFT','2026-12-03 18:06:25','2026-12-03 18:06:25',0),(10,3,1,3,1,NULL,NULL,NULL,1,NULL,NULL,'待鉴定','2026-12-01 09:00:00',1,'构造林地生境','M8初始化演示记录，非真实专家鉴定，媒体需联调供给',115.501000,40.519000,'WGS84','SIMULATED','FIELD',880010,'PRIVATE','DRAFT','2026-12-03 18:06:25','2026-12-03 18:06:25',0),(11,3,1,3,1,NULL,NULL,NULL,1,NULL,NULL,'待鉴定','2026-12-01 09:00:00',2,'构造林地生境','M8初始化演示记录，非真实专家鉴定，媒体需联调供给',115.501000,40.519000,'WGS84','SIMULATED','FIELD',880011,'PRIVATE','SUBMITTED','2026-12-03 18:06:25','2026-12-03 18:06:25',0),(12,3,1,3,1,NULL,NULL,NULL,1,NULL,NULL,'待鉴定','2026-12-01 09:00:00',3,'构造林地生境','M8初始化演示记录，非真实专家鉴定，媒体需联调供给',115.501000,40.519000,'WGS84','SIMULATED','FIELD',880012,'PRIVATE','SUBMITTED','2026-12-03 18:06:25','2026-12-03 18:06:25',0),(13,3,1,3,1,NULL,NULL,NULL,1,NULL,NULL,'待鉴定','2026-12-01 09:00:00',4,'构造林地生境','M8初始化演示记录，非真实专家鉴定，媒体需联调供给',115.501000,40.519000,'WGS84','SIMULATED','FIELD',880013,'PRIVATE','SUBMITTED','2026-12-03 18:06:25','2026-12-03 18:06:25',0),(14,3,1,3,1,NULL,NULL,NULL,1,NULL,NULL,'待鉴定','2026-12-01 09:00:00',5,'构造林地生境','M8初始化演示记录，非真实专家鉴定，媒体需联调供给',115.501000,40.519000,'WGS84','SIMULATED','FIELD',880014,'PRIVATE','SUBMITTED','2026-12-03 18:06:25','2026-12-03 18:06:25',0),(15,3,1,3,1,NULL,NULL,NULL,1,NULL,NULL,'待鉴定','2026-12-01 09:00:00',1,'构造林地生境','M8初始化演示记录，非真实专家鉴定，媒体需联调供给',115.501000,40.519000,'WGS84','SIMULATED','FIELD',880015,'PRIVATE','SUBMITTED','2026-12-03 18:06:25','2026-12-03 18:06:25',0),(16,3,1,4,1,NULL,NULL,NULL,1,NULL,NULL,'待鉴定','2026-12-01 09:00:00',2,'构造林地生境','M8初始化演示记录，非真实专家鉴定，媒体需联调供给',115.501000,40.519000,'WGS84','SIMULATED','FIELD',880016,'PRIVATE','SUBMITTED','2026-12-03 18:06:25','2026-12-03 18:06:25',0),(17,3,1,4,1,NULL,NULL,NULL,1,NULL,NULL,'待鉴定','2026-12-01 09:00:00',3,'构造林地生境','M8初始化演示记录，非真实专家鉴定，媒体需联调供给',115.501000,40.519000,'WGS84','SIMULATED','FIELD',880017,'PRIVATE','SUBMITTED','2026-12-03 18:06:25','2026-12-03 18:06:25',0),(18,3,1,4,1,NULL,NULL,NULL,1,NULL,NULL,'待鉴定','2026-12-01 09:00:00',4,'构造林地生境','M8初始化演示记录，非真实专家鉴定，媒体需联调供给',115.501000,40.519000,'WGS84','SIMULATED','FIELD',880018,'PRIVATE','SUBMITTED','2026-12-03 18:06:25','2026-12-03 18:06:25',0),(19,3,1,4,1,NULL,NULL,NULL,1,NULL,NULL,'待鉴定','2026-12-01 09:00:00',5,'构造林地生境','M8初始化演示记录，非真实专家鉴定，媒体需联调供给',115.501000,40.519000,'WGS84','SIMULATED','FIELD',880019,'PRIVATE','SUBMITTED','2026-12-03 18:06:25','2026-12-03 18:06:25',0),(20,3,1,4,1,NULL,NULL,NULL,1,NULL,NULL,'待鉴定','2026-12-01 09:00:00',1,'构造林地生境','M8初始化演示记录，非真实专家鉴定，媒体需联调供给',115.501000,40.519000,'WGS84','SIMULATED','FIELD',880020,'PRIVATE','SUBMITTED','2026-12-03 18:06:25','2026-12-03 18:06:25',0);
/*!40000 ALTER TABLE `observation` ENABLE KEYS */;
UNLOCK TABLES;
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;

-- Dump completed on 2026-12-10 13:02:17
