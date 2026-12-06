#!/usr/bin/env bash
# 为成员/模块创建独立测试库：senzhi_<后缀>
# 用法：tools/new-test-db.sh m5            # 建 senzhi_m5 + 账号 t_m5
# 依赖：本机 MySQL root（默认 root/123456，可用 MYSQL_ARGS 覆盖）
set -euo pipefail

SUFFIX="${1:-test}"
DB="senzhi_${SUFFIX}"
USER="t_${SUFFIX}"
PASS="${2:-Test!2026}"
ROOT_DIR="$(cd "$(dirname "$0")/.." && pwd)"
MYSQL="${MYSQL:-mysql}"
MYSQL_ARGS="${MYSQL_ARGS:--uroot -p123456}"

echo "==> 建库 ${DB} 与账号 ${USER}（仅本库权限）"
${MYSQL} ${MYSQL_ARGS} -e "
DROP DATABASE IF EXISTS \`${DB}\`;
CREATE DATABASE \`${DB}\` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
CREATE USER IF NOT EXISTS '${USER}'@'localhost' IDENTIFIED BY '${PASS}';
ALTER USER '${USER}'@'localhost' IDENTIFIED BY '${PASS}';
GRANT ALL PRIVILEGES ON \`${DB}\`.* TO '${USER}'@'localhost';
FLUSH PRIVILEGES;"

echo "==> 导入表结构（跳过脚本里的 CREATE DATABASE/USE senzhi，避免写进共享库）"
sed -E '/^CREATE DATABASE IF NOT EXISTS senzhi/,/;[[:space:]]*$/d; /^USE senzhi;/d' "${ROOT_DIR}/sql/01-schema.sql" \
  | ${MYSQL} ${MYSQL_ARGS} "${DB}"

echo "==> 导入种子数据"
if [ -f "${ROOT_DIR}/sql/02-init-data.sql" ]; then
  # 种子脚本里个别语句非幂等（重复键会中断后续），用 --force 继续执行并汇总提示
  sed -E '/^USE senzhi;/d' "${ROOT_DIR}/sql/02-init-data.sql" \
    | ${MYSQL} --force ${MYSQL_ARGS} "${DB}" \
    && echo "    种子数据导入完成" \
    || echo "    提示：种子脚本有非幂等语句（重复键），已尽力导入，可重复执行"
fi

echo "==> 完成"
${MYSQL} ${MYSQL_ARGS} -N -e "SELECT CONCAT('${DB} 表数=', COUNT(*)) FROM information_schema.TABLES WHERE TABLE_SCHEMA='${DB}';"
echo "JDBC: jdbc:mysql://localhost:3306/${DB}?useSSL=false&characterEncoding=utf8mb4&serverTimezone=Asia/Shanghai"
echo "账号: ${USER} / ${PASS}"
