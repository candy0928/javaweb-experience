"""P1-1 真实 HTTP/MySQL 验收；仅允许本机成员5独立测试库。保留测试数据，不清库。

运行前设置 M5_LOGIN_PASSWORD；数据库密码可由 MYSQL_PWD 提供。
--output 必须指向仓库外的专用测试产物目录；不记录密码、Cookie 或 CSRF。
"""
import argparse
import html
import http.cookiejar
import json
import math
import os
from pathlib import Path
import re
import subprocess
import urllib.error
import urllib.parse
import urllib.request
import uuid


class NoRedirect(urllib.request.HTTPRedirectHandler):
    def redirect_request(self, req, fp, code, msg, headers, newurl):
        return None


def main():
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument('--mysql', required=True)
    p.add_argument('--output', required=True)
    p.add_argument('--database', default='senzhi_m5_p11_20261201')
    p.add_argument('--db-port', type=int, default=13365)
    p.add_argument('--http-port', type=int, default=18085)
    args = p.parse_args()
    assert re.fullmatch(r'senzhi_m5_[a-z0-9_]+', args.database), '只允许成员5测试库'
    assert args.db_port != 3306, '禁止默认数据库端口'
    password = os.environ['M5_LOGIN_PASSWORD']
    output = Path(args.output).resolve()
    repo = Path(__file__).resolve().parents[2]
    assert output != repo and repo not in output.parents, '产物必须在仓库外'
    output.mkdir(parents=True, exist_ok=True)
    base = 'http://127.0.0.1:%s/senzhi' % args.http_port
    results = []
    prefix = 'P11-' + uuid.uuid4().hex[:10]

    def sql(statement):
        q = subprocess.run([args.mysql, '--protocol=TCP', '-h', '127.0.0.1',
                            '-P', str(args.db_port), '-u', 'root', '--default-character-set=utf8mb4',
                            '-N', '-B', args.database, '-e', statement],
                           capture_output=True, encoding='utf-8', check=True)
        return q.stdout.strip()

    identity = sql('SELECT @@port,DATABASE(),@@datadir')
    assert identity.split('\t')[:2] == [str(args.db_port), args.database]
    assert 'Codex' in identity and 'mysql-data' in identity

    def client():
        return urllib.request.build_opener(urllib.request.HTTPCookieProcessor(http.cookiejar.CookieJar()), NoRedirect())

    def request(c, path, data=None):
        body = None if data is None else urllib.parse.urlencode(data).encode()
        try:
            response = c.open(base + path, data=body, timeout=30)
        except urllib.error.HTTPError as error:
            response = error
        return response.code, response.read().decode('utf-8'), response.headers

    def check(name, condition):
        results.append({'name': name, 'passed': bool(condition)})
        assert condition, name

    def login(account):
        c = client()
        code, _, headers = request(c, '/login', {'account': account, 'password': password})
        check('真实登录 ' + account, code == 302 and headers.get('Location', '').split(';')[0].endswith('/home'))
        return c

    def page(c, query=''):
        code, body, _ = request(c, '/qa/session/list' + query)
        assert code == 200, body[:300]
        ids = [int(x) for x in re.findall(r'<tr><td>(\d+)</td>', body)]
        return body, ids

    def token(c):
        body, _ = page(c)
        return html.unescape(re.search(r'name="csrfToken" value="([^"]+)"', body).group(1))

    def create(c, title, **extra):
        return request(c, '/qa/session/create', dict(title=title, csrfToken=token(c), **extra))

    count_before = sql('SELECT COUNT(*) FROM chat_session')
    anonymous = client()
    check('未登录列表转登录页', request(anonymous, '/qa/session/list')[0] == 302)
    check('未登录创建被拦截', request(anonymous, '/qa/session/create', {'title': prefix})[0] == 302)
    check('未登录没有写入', sql('SELECT COUNT(*) FROM chat_session') == count_before)
    user = login('user01')
    admin = login('admin01')
    uid = int(sql("SELECT id FROM sys_user WHERE account='user01' AND deleted=0"))
    aid = int(sql("SELECT id FROM sys_user WHERE account='admin01' AND deleted=0"))
    code, _, _ = create(user, prefix, userId=aid)
    check('创建返回 PRG 重定向', code == 302)
    row = sql("SELECT id,user_id,title FROM chat_session WHERE title='%s'" % prefix).split('\t')
    check('真实数据库归属登录用户，忽略伪造 userId', len(row) == 3 and int(row[1]) == uid)
    for i in range(2):
        check('刷新持久化 %s' % (i + 1), prefix in page(user)[0])
    check('刷新不重复创建', sql("SELECT COUNT(*) FROM chat_session WHERE title='%s'" % prefix) == '1')
    create(admin, prefix + '-admin')
    check('管理员列表不能通过 userId 查询他人', prefix not in page(admin, '?userId=%s' % uid)[0].replace(prefix + '-admin', ''))
    check('普通用户列表无管理员会话', prefix + '-admin' not in page(user, '?userId=%s' % aid)[0])
    before = sql('SELECT COUNT(*) FROM chat_session')
    check('缺失 CSRF 返回403', request(user, '/qa/session/create', {'title': prefix})[0] == 403)
    check('错误 CSRF 返回403', request(user, '/qa/session/create', {'title': prefix, 'csrfToken': 'invalid'})[0] == 403)
    create(user, 'x' * 201)
    check('CSRF/过长标题均不写入', sql('SELECT COUNT(*) FROM chat_session') == before)
    create(user, '   ')
    check('空标题保存默认值', sql("SELECT title FROM chat_session WHERE user_id=%s ORDER BY id DESC LIMIT 1" % uid) == '新会话')
    xss = '<script>alert("' + prefix + '")</script>'
    create(user, xss)
    body, _ = page(user)
    check('JSP 输出转义', xss not in body and '&lt;script&gt;' in body)
    create(user, prefix + '-deleted')
    sql("UPDATE chat_session SET deleted=1 WHERE user_id=%s AND title='%s-deleted'" % (uid, prefix))
    check('软删除会话不展示', prefix + '-deleted' not in page(user)[0])
    for i in range(23):
        assert create(user, prefix + '-page-%02d' % i)[0] == 302
    expected = [int(x) for x in sql('SELECT id FROM chat_session WHERE user_id=%s AND deleted=0 ORDER BY create_time DESC,id DESC' % uid).splitlines()]
    actual = []
    for n in range(1, math.ceil(len(expected) / 10) + 1):
        _, ids = page(user, '?pageNum=%s&pageSize=10' % n)
        actual.extend(ids)
    check('分页顺序/条数/归属与数据库完全一致，无重复遗漏', actual == expected)
    check('pageSize20生效', len(page(user, '?pageSize=20')[1]) == 20)
    check('无效 pageSize/负页码按公共规范纠正', page(user, '?pageSize=999&pageNum=-1')[1] == expected[:10])
    check('极大页码收敛到末页', page(user, '?pageNum=2147483647')[1] == expected[(len(expected)-1)//10*10:])
    empty = login('superadmin')
    check('无会话用户正常空态', page(empty)[1] == [])
    check('公共 health 启动冒烟', request(anonymous, '/health')[0] == 200)
    check('公共 hello JSP 冒烟', request(anonymous, '/hello')[0] == 200)
    check('公共登录后首页冒烟', request(user, '/home')[0] == 200)
    report = {'database': args.database, 'db_port': args.db_port, 'http_base': base,
              'prefix': prefix, 'created_session_id': int(row[0]), 'user_id': uid,
              'visible_ids_in_database_order': expected, 'checks': results,
              'passed': len(results), 'failed': 0}
    (output/'http-mysql-acceptance.json').write_text(json.dumps(report, ensure_ascii=False, indent=2), encoding='utf-8')
    print(json.dumps(report, ensure_ascii=False, indent=2))


if __name__ == '__main__':
    main()
