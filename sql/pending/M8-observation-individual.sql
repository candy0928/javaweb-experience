-- 仅旧库缺少individual_id时使用。主干d08762e的新库00→01→02已含此字段，无需本脚本。
-- 在当前选定业务库执行；不修改01-schema。MySQL8 / MariaDB均可重复执行。
SET @m8_has_individual = (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='observation' AND column_name='individual_id');
SET @m8_ddl = IF(@m8_has_individual=0, 'ALTER TABLE observation ADD COLUMN individual_id BIGINT NULL COMMENT ''关联成员2个体档案；个人观察单位仍为空'', ADD INDEX idx_observation_individual (individual_id)', 'SELECT 1');
PREPARE m8_stmt FROM @m8_ddl;
EXECUTE m8_stmt;
DEALLOCATE PREPARE m8_stmt;
