-- 2026-12-09：专家问答公开页演示数据（3 条，可重复执行）
-- 用途：公开问答列表默认没有数据，合并代码后跑一次本脚本，公开页即可看到 3 条真实样式的问答。
-- 依赖：初始化数据里的 user01（提问人）与 expert01（专家）；按账号名解析 ID，不写死主键。
-- 注意：仅演示数据，不参与业务逻辑；重复执行不会重复插入。

INSERT INTO expert_question(question_no, asker_id, expert_id, direction, title, background, status, is_public, create_time)
SELECT 'EQ20261209A1', asker.id, expert.id, 'PLANT',
       '银杏为什么被称为活化石？',
       '在公园看到银杏古树，想知道它为什么叫活化石。',
       'ANSWERED', 1, NOW() - INTERVAL 2 HOUR
FROM sys_user asker, sys_user expert
WHERE asker.account = 'user01' AND expert.account = 'expert01'
  AND NOT EXISTS (SELECT 1 FROM expert_question q WHERE q.question_no = 'EQ20261209A1');

INSERT INTO expert_question(question_no, asker_id, expert_id, direction, title, background, status, is_public, create_time)
SELECT 'EQ20261209A2', asker.id, expert.id, 'ANIMAL',
       '怎样区分麻雀和山麻雀？',
       '在山里看到一种麻雀，脸颊好像没有黑斑，不确定是哪种。',
       'ANSWERED', 1, NOW() - INTERVAL 90 MINUTE
FROM sys_user asker, sys_user expert
WHERE asker.account = 'user01' AND expert.account = 'expert01'
  AND NOT EXISTS (SELECT 1 FROM expert_question q WHERE q.question_no = 'EQ20261209A2');

INSERT INTO expert_question(question_no, asker_id, expert_id, direction, title, background, status, is_public, create_time)
SELECT 'EQ20261209A3', asker.id, expert.id, 'ANIMAL',
       '在城市里遇到落巢的幼鸟该怎么办？',
       '小区树下捡到一只还不会飞的小鸟，不知道该不该带回家。',
       'ANSWERED', 1, NOW() - INTERVAL 60 MINUTE
FROM sys_user asker, sys_user expert
WHERE asker.account = 'user01' AND expert.account = 'expert01'
  AND NOT EXISTS (SELECT 1 FROM expert_question q WHERE q.question_no = 'EQ20261209A3');

INSERT INTO expert_reply(question_id, author_id, reply_type, content, create_time)
SELECT q.id, u.id, 'ANSWER',
       '银杏是现存最古老的裸子植物之一。银杏类在中生代曾遍布全球，第四纪冰期后只在我国部分地区幸存，野生种群非常稀少。它的叶片形态、以及精子具鞭毛等繁殖特征都保留了远古性状，所以被称为“活化石”。',
       NOW() - INTERVAL 100 MINUTE
FROM expert_question q, sys_user u
WHERE q.question_no = 'EQ20261209A1' AND u.account = 'expert01'
  AND NOT EXISTS (SELECT 1 FROM expert_reply r WHERE r.question_id = q.id);

INSERT INTO expert_reply(question_id, author_id, reply_type, content, create_time)
SELECT q.id, u.id, 'ANSWER',
       '最直接看脸颊：树麻雀（常说的麻雀）脸颊有黑斑、头顶栗褐色；山麻雀脸颊没有黑斑，雄鸟头顶和喉部呈栗红色、体色更鲜艳，雌鸟偏灰褐。再看环境：树麻雀多在城镇村庄活动，山麻雀偏好山地灌丛和林缘。',
       NOW() - INTERVAL 80 MINUTE
FROM expert_question q, sys_user u
WHERE q.question_no = 'EQ20261209A2' AND u.account = 'expert01'
  AND NOT EXISTS (SELECT 1 FROM expert_reply r WHERE r.question_id = q.id);

INSERT INTO expert_reply(question_id, author_id, reply_type, content, create_time)
SELECT q.id, u.id, 'ANSWER',
       '先别急着带走。多数“落巢”的幼鸟处于学飞期，亲鸟就在附近看护，把它放到附近较高的树枝或灌木上即可，人退远观察。不要强行喂食或带回家饲养。如果幼鸟明显受伤、或被猫狗威胁且长时间没有亲鸟，再联系当地林业部门或野生动物救护中心。',
       NOW() - INTERVAL 50 MINUTE
FROM expert_question q, sys_user u
WHERE q.question_no = 'EQ20261209A3' AND u.account = 'expert01'
  AND NOT EXISTS (SELECT 1 FROM expert_reply r WHERE r.question_id = q.id);
