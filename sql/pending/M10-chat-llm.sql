-- 2026-12-08：智能问答接入 DeepSeek（可开关，失败回退模板）
SET @has := (SELECT COUNT(*) FROM information_schema.COLUMNS
             WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='api_config' AND COLUMN_NAME='model_name');
SET @ddl := IF(@has=0, 'ALTER TABLE api_config ADD COLUMN model_name VARCHAR(60) NULL AFTER base_url', 'DO 0');
PREPARE s FROM @ddl; EXECUTE s; DEALLOCATE PREPARE s;

INSERT INTO api_config(api_code, api_name, base_url, model_name, secret_key, call_mode, status, remark)
SELECT 'CHAT_LLM', '智能问答大模型', 'https://api.deepseek.com/v1/chat/completions', 'deepseek-chat',
       NULL, 'SIMULATED', 'INACTIVE', '填 API Key 后把调用方式改为远程接口、状态改为启用才会调用；失败自动回退模板'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM api_config WHERE api_code='CHAT_LLM');
