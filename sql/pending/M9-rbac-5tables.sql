-- 2026-12-07：RBAC 五表化（人员 / 身份 / 权限 + 人员-身份 / 身份-权限）
-- 目标：把 sys_role.perm_flags 里的逗号串拆成 sys_func + sys_role_func；旧列保留但不再使用。
-- 2026-12-10：建表与种子已并入 sql/01-schema.sql、sql/02-init-data.sql；
--             本脚本仅保留给“已建好的旧库”补表补数据，新库无需再执行。


-- 1. 权限（功能点）字典
CREATE TABLE IF NOT EXISTS sys_func (
    id          BIGINT NOT NULL AUTO_INCREMENT,
    func_code   VARCHAR(50)  NOT NULL COMMENT '权限码，如 IDENTIFY',
    func_name   VARCHAR(50)  NOT NULL COMMENT '中文名，如 识图',
    module      VARCHAR(30)  NULL COMMENT '所属模块',
    remark      VARCHAR(200) NULL,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_func_code (func_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='权限（功能点）字典';

-- 2. 身份-权限 关联
CREATE TABLE IF NOT EXISTS sys_role_func (
    id         BIGINT NOT NULL AUTO_INCREMENT,
    role_id    BIGINT NOT NULL,
    func_id    BIGINT NOT NULL,
    grant_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_role_func (role_id, func_id),
    KEY idx_rf_func (func_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='身份与权限关联';

-- 3. 权限字典回填（幂等）
INSERT INTO sys_func(func_code, func_name, module)
SELECT x.code, x.name, x.module FROM (
    SELECT 'IDENTIFY'          AS code, '识图'             AS name, '识别'  AS module UNION ALL
    SELECT 'FAVORITE',          '收藏',             '知识' UNION ALL
    SELECT 'OBSERVE',           '观察记录',         '观察' UNION ALL
    SELECT 'POST',              '社区发帖',         '社区' UNION ALL
    SELECT 'ASK',               '提问',             '问答' UNION ALL
    SELECT 'CHAT',              '智能问答',         '问答' UNION ALL
    SELECT 'VERIFY',            '物种复核',         '专家' UNION ALL
    SELECT 'EXPERT_REPLY',      '专家答复',         '专家' UNION ALL
    SELECT 'SPECIES_SUGGEST',   '物种知识建议',     '专家' UNION ALL
    SELECT 'EXPERT_DISPATCH',   '专家问题分派',     '专家' UNION ALL
    SELECT 'EXPERT_CLOSE',      '专家问题关闭',     '专家' UNION ALL
    SELECT 'TASK_EXEC',         '现场任务执行',     '野外' UNION ALL
    SELECT 'OBSERVE_FIELD',     '野外观察采集',     '野外' UNION ALL
    SELECT 'ORG_MEMBER',        '单位成员管理',     '单位' UNION ALL
    SELECT 'PROJECT',           '项目管理',         '单位' UNION ALL
    SELECT 'AREA',              '作业区管理',       '单位' UNION ALL
    SELECT 'TASK_MANAGE',       '任务分派',         '野外' UNION ALL
    SELECT 'ACCEPT',            '任务验收',         '野外' UNION ALL
    SELECT 'EXPORT',            '成果统计与导出',   '野外' UNION ALL
    SELECT 'USER_ADMIN',        '账号管理',         '系统' UNION ALL
    SELECT 'ROLE_GRANT',        '角色授权',         '系统' UNION ALL
    SELECT 'CONTENT_AUDIT',     '内容审核',         '社区' UNION ALL
    SELECT 'SPECIES_MANAGE',    '物种资料管理',     '知识' UNION ALL
    SELECT 'CONTENT_PUBLISH',   '内容发布',         '知识' UNION ALL
    SELECT 'LOG',               '操作日志',         '系统' UNION ALL
    SELECT 'CONFIG',            '接口配置',         '系统'
) x
WHERE NOT EXISTS (SELECT 1 FROM sys_func f WHERE f.func_code = x.code);

-- 4. 角色-权限 回填：把旧的 perm_flags 逗号串拆开（只处理还没匹配过的）
INSERT INTO sys_role_func(role_id, func_id)
SELECT DISTINCT r.id, f.id
FROM sys_role r
JOIN sys_func f ON FIND_IN_SET(f.func_code, REPLACE(r.perm_flags, ' ', '')) > 0
WHERE r.is_super = 0
  AND NOT EXISTS (SELECT 1 FROM sys_role_func rf WHERE rf.role_id = r.id AND rf.func_id = f.id);

-- 5. 校验：每个非超管角色都应有权限行；超管靠 is_super 全量放行
SELECT r.role_code, COUNT(rf.id) AS func_count
FROM sys_role r LEFT JOIN sys_role_func rf ON rf.role_id = r.id
GROUP BY r.id, r.role_code ORDER BY r.id;
