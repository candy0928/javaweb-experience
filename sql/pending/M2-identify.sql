-- 成员2第二轮：图片最大20MB(20971520字节)、identify_task逻辑删除及观察source_id=identify_result.id已确认。
-- 其余未定接口见成员2文档；仅供组长评审，本轮未执行。
-- 可重复运行只创建缺失表，不清空数据；IF NOT EXISTS不升级已存在结构，结构不符时须人工评审迁移。
-- 不建库、不建物理外键、不修改其他成员表。individual不在本轮范围。
SET NAMES utf8mb4;
USE senzhi;

-- 文件元数据（本轮真实上传入库）
CREATE TABLE IF NOT EXISTS file_info (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  original_name VARCHAR(200) NOT NULL COMMENT '原始文件名，仅展示，不用于拼接存储路径',
  server_name VARCHAR(200) NOT NULL COMMENT 'UUID与实际格式后缀',
  server_path VARCHAR(300) NOT NULL COMMENT '相对于仓库外存储根目录的路径',
  file_type VARCHAR(100) NOT NULL COMMENT '服务端解析的MIME，不信任客户端',
  file_size BIGINT NOT NULL COMMENT '实际读取字节数；本轮图片最大20971520字节',
  media_type VARCHAR(10) NOT NULL DEFAULT 'IMAGE' COMMENT 'IMAGE/AUDIO/DOC；本轮仅IMAGE',
  uploader_id BIGINT NOT NULL COMMENT '上传者sys_user.id，取有效登录态',
  org_id BIGINT NULL DEFAULT NULL COMMENT '单位逻辑引用；本轮个人上传为空',
  access_scope VARCHAR(20) NOT NULL DEFAULT 'PRIVATE' COMMENT 'PUBLIC/AUTH/PRIVATE；本轮仅本人访问',
  sha256 CHAR(64) NOT NULL COMMENT '内容SHA256小写十六进制；非唯一，允许不同用户上传相同内容',
  image_width INT NULL DEFAULT NULL COMMENT '图片实际宽度，像素',
  image_height INT NULL DEFAULT NULL COMMENT '图片实际高度，像素',
  create_by BIGINT NULL DEFAULT NULL COMMENT '服务端记录创建人',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '数据库创建时间',
  update_by BIGINT NULL DEFAULT NULL COMMENT '服务端记录更新人',
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '数据库更新时间',
  deleted TINYINT NOT NULL DEFAULT 0 COMMENT '0正常1逻辑删除；删除行为待确认',
  PRIMARY KEY (id),
  UNIQUE KEY uk_m2_file_path (server_path),
  KEY idx_m2_file_owner (uploader_id, deleted, create_time, id),
  KEY idx_m2_file_hash (sha256)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='文件元数据（本轮真实上传入库）';

-- 文件业务关联（待跨模块确认biz_type）
CREATE TABLE IF NOT EXISTS file_relation (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  file_id BIGINT NOT NULL COMMENT '逻辑引用file_info.id',
  biz_type VARCHAR(30) NOT NULL COMMENT '业务类型；IDENTIFY_TASK/QUESTION_SUPPLEMENT等具体值待确认',
  biz_id BIGINT NOT NULL COMMENT '对应业务对象ID',
  create_by BIGINT NULL DEFAULT NULL COMMENT '服务端记录创建人',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '数据库创建时间',
  update_by BIGINT NULL DEFAULT NULL COMMENT '服务端记录更新人',
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '数据库更新时间',
  deleted TINYINT NOT NULL DEFAULT 0 COMMENT '0正常1逻辑删除；删除行为待确认',
  PRIMARY KEY (id),
  UNIQUE KEY uk_m2_file_biz (file_id, biz_type, biz_id),
  KEY idx_m2_relation_biz (biz_type, biz_id, deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='文件业务关联（待跨模块确认biz_type）';

-- 图片与音频共用识别任务（本轮不创建识别任务）
-- 删除：仅本人且不存在任何identify_result时UPDATE deleted=1；有结果拒绝：已有识别结果，不能删除。
-- 禁止物理删除；结果写入和未来删除均需锁定同一任务行，避免并发穿透。
CREATE TABLE IF NOT EXISTS identify_task (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  task_no VARCHAR(40) NOT NULL COMMENT '服务端业务编号，不复用',
  submitter_id BIGINT NOT NULL COMMENT '提交者sys_user.id',
  task_type VARCHAR(30) NOT NULL COMMENT 'ANIMAL_ID/PLANT_ID/INDIVIDUAL_MATCH/UAV_COUNT/SOUND_ID',
  media_type VARCHAR(10) NOT NULL COMMENT 'IMAGE/AUDIO，与任务类型匹配',
  file_id BIGINT NOT NULL COMMENT '主输入file_info.id',
  call_mode VARCHAR(20) NOT NULL DEFAULT 'SIMULATED' COMMENT 'SIMULATED/REMOTE_API',
  status VARCHAR(20) NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING/PROCESSING/SUCCESS/FAILED',
  request_time DATETIME NULL DEFAULT NULL COMMENT '服务器生成调用开始时间',
  finish_time DATETIME NULL DEFAULT NULL COMMENT '服务器生成结束时间',
  error_reason VARCHAR(500) NULL DEFAULT NULL COMMENT '脱敏失败说明',
  retry_count INT NOT NULL DEFAULT 0 COMMENT '失败重试次数，不得为负',
  org_id BIGINT NULL DEFAULT NULL COMMENT '单位逻辑引用',
  create_by BIGINT NULL DEFAULT NULL COMMENT '服务端记录创建人',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '数据库创建时间',
  update_by BIGINT NULL DEFAULT NULL COMMENT '服务端记录更新人',
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '数据库更新时间',
  deleted TINYINT NOT NULL DEFAULT 0 COMMENT '0正常1逻辑删除；仅本人且无任何识别结果可删除；禁止物理删除',
  PRIMARY KEY (id),
  UNIQUE KEY uk_m2_task_no (task_no),
  KEY idx_m2_task_owner (submitter_id, deleted, create_time, id),
  KEY idx_m2_task_state (status, deleted),
  KEY idx_m2_task_file (file_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='图片与音频共用识别任务（本轮不创建识别任务）';

-- 识别候选结果（只增不覆盖）
CREATE TABLE IF NOT EXISTS identify_result (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键；观察IDENTIFY来源source_id引用本ID',
  task_id BIGINT NOT NULL COMMENT '逻辑引用identify_task.id',
  rank_no INT NOT NULL DEFAULT 1 COMMENT '候选排名，从1开始；重试/批次唯一策略待确认',
  species_id BIGINT NULL DEFAULT NULL COMMENT '成员4物种逻辑引用，不伪造物种ID',
  individual_code VARCHAR(50) NULL DEFAULT NULL COMMENT '个体编号；individual不在本轮交付',
  score DECIMAL(5,4) NULL DEFAULT NULL COMMENT '置信度0至1',
  target_count INT NULL DEFAULT NULL COMMENT '无人机目标数，非负',
  boxes_json TEXT NULL DEFAULT NULL COMMENT 'JSON框坐标，坐标语义待算法接口确认',
  result_source VARCHAR(20) NOT NULL DEFAULT 'SIMULATED' COMMENT 'SIMULATED/MODEL/EXPERT；模拟结果显著标注',
  description VARCHAR(500) NULL DEFAULT NULL COMMENT '结论说明',
  create_by BIGINT NULL DEFAULT NULL COMMENT '服务端记录创建人',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '数据库创建时间',
  update_by BIGINT NULL DEFAULT NULL COMMENT '服务端记录更新人',
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '数据库更新时间',
  deleted TINYINT NOT NULL DEFAULT 0 COMMENT '0正常1逻辑删除；删除行为待确认',
  PRIMARY KEY (id),
  KEY idx_m2_result_task (task_id, rank_no, deleted),
  KEY idx_m2_result_species (species_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='识别候选结果（只增不覆盖）';

-- 专家已完成复核记录，不作为复核申请队列
CREATE TABLE IF NOT EXISTS verification (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  object_type VARCHAR(20) NOT NULL COMMENT 'OBSERVATION/IDENTIFY_TASK；跨模块对象语义待确认',
  object_id BIGINT NOT NULL COMMENT '被复核对象ID',
  expert_id BIGINT NOT NULL COMMENT '拟指专家sys_user.id，待与成员5确认',
  conclusion VARCHAR(20) NOT NULL COMMENT 'CONFIRMED/NEED_SUPPLEMENT/UNCERTAIN',
  opinion VARCHAR(1000) NULL DEFAULT NULL COMMENT '复核意见；需补充材料时业务必填',
  species_id BIGINT NULL DEFAULT NULL COMMENT '确认物种逻辑引用',
  before_snapshot TEXT NULL DEFAULT NULL COMMENT '复核前信息快照，不覆盖机器结果',
  verify_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '服务器生成复核时间',
  create_by BIGINT NULL DEFAULT NULL COMMENT '服务端记录创建人',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '数据库创建时间',
  update_by BIGINT NULL DEFAULT NULL COMMENT '服务端记录更新人',
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '数据库更新时间',
  deleted TINYINT NOT NULL DEFAULT 0 COMMENT '0正常1逻辑删除；删除行为待确认',
  PRIMARY KEY (id),
  KEY idx_m2_verify_object (object_type, object_id, deleted),
  KEY idx_m2_verify_expert (expert_id, verify_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='专家已完成复核记录，不作为复核申请队列';
