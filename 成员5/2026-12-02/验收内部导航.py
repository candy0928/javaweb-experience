"""导航针对性HTTP回归；只使用本机18096隔离部署，不创建业务数据。
HTTP链接遍历/JSP检查不等于浏览器视觉验收。输出必须放仓库外工作目录。
"""
import argparse
import http.cookiejar
import json
from pathlib import Path
import re
import urllib.error
import urllib.parse
import urllib.request
from html.parser import HTMLParser


class Links(HTMLParser):
    def __init__(self):
        super().__init__(); self.links = []; self.item = None

    def handle_starttag(self, tag, attrs):
        if tag == 'a': self.item = dict(attrs).get('href', '')

    def handle_endtag(self, tag):
        if tag == 'a' and self.item is not None:
            self.links.append(re.sub(r';jsessionid=[^?/#]+', '', self.item)); self.item = None


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--output', required=True)
    args = parser.parse_args()
    out = Path(args.output).resolve(); repo = Path(__file__).resolve().parents[2]
    assert out != repo and repo not in out.parents
    out.parent.mkdir(parents=True, exist_ok=True)
    base = 'http://127.0.0.1:18096/senzhi'; checks = []

    def req(client, path, data=None):
        try: response = client.open(base + path, None if data is None else urllib.parse.urlencode(data).encode(), timeout=20)
        except urllib.error.HTTPError as error: response = error
        return response.code, response.read().decode('utf-8'), response.url

    def check(name, condition):
        checks.append({'name': name, 'passed': bool(condition)})
        assert condition, name

    def link(body, path):
        parsed = Links(); parsed.feed(body)
        return path if '/senzhi' + path in parsed.links else None

    def l2(body):
        return body.count('<html') == 1 and body.count('<body') == 1 and 'sz-workbench' in body and 'app.css' not in body

    result = {'result': 'FAIL', 'checks': checks}
    try:
        for account in ['user01', 'admin01', 'superadmin']:
            client = urllib.request.build_opener(urllib.request.HTTPCookieProcessor(http.cookiejar.CookieJar()))
            req(client, '/login')
            code, home, url = req(client, '/login', {'account': account, 'password': '123456'})
            check(account + ' login home', code == 200 and urllib.parse.urlsplit(url).path.split(';')[0].endswith('/home'))
            for path in ['/qa/session/list', '/expert/cert/mine', '/expert/question/list']:
                check(account + ' home entry ' + path, link(home, path) == path)
            code, question, _ = req(client, link(home, '/expert/question/list'))
            check(account + ' home to questions', code == 200 and 'data-list-ui' in question)
            check(account + ' questions use public cert menu', link(question, '/expert/cert/mine') is not None)
            check(account + ' question active', re.search(r'is-active[^>]*href="/senzhi/expert/question/list"', question) is not None)
            code, mine, _ = req(client, link(question, '/expert/cert/mine'))
            check(account + ' mine L2', code == 200 and l2(mine))
            check(account + ' mine active', re.search(r'is-active[^>]*href="/senzhi/expert/cert/mine"', mine) is not None)
            check(account + ' mine question link', link(mine, '/expert/question/list') is not None)
            code, chat, _ = req(client, link(mine, '/qa/session/list'))
            check(account + ' cert to chat', code == 200 and '我的问答会话' in chat)
            check(account + ' chat question entry', '我的专家问题' in chat and link(chat, '/expert/question/list') is not None)
            check(account + ' chat to questions', req(client, link(chat, '/expert/question/list'))[0] == 200)
            check(account + ' cert CSRF403', req(client, '/expert/cert/apply', {'direction': '测试', 'csrfToken': 'invalid'})[0] == 403)
            code, review, _ = req(client, '/expert/cert/review')
            if account == 'user01': check('user01 review403', code == 403)
            else:
                check(account + ' review L2', code == 200 and l2(review) and 'sz-table-scroll' in review)
                check(account + ' review links', link(review, '/expert/cert/mine') is not None and link(review, '/expert/question/list') is not None)
                check(account + ' invalid status422', req(client, '/expert/cert/review?status=UNKNOWN')[0] == 422)
                check(account + ' review empty state', '暂无申请' in req(client, '/expert/cert/review?status=REVOKED')[1])
            check(account + ' malformed parameter HTTP400', req(client, '/qa/session/list?pageNum=abc')[0] == 400)
        anon = urllib.request.build_opener(urllib.request.HTTPCookieProcessor(http.cookiejar.CookieJar()))
        check('anonymous certification login redirect', '/login' in req(anon, '/expert/cert/mine')[2])
        result.update(result='PASS', passed=len(checks), port=18096,
                      limitations=['HTTP/JSP/link checks, not browser visual/mobile acceptance',
                                   'Mixed user01 USER+EXPERT / superadmin SUPER_ADMIN+EXPERT fixtures',
                                   'Known public audit VERIFY/ROLE_GRANT mismatch left to owner',
                                   'No database reset, no new business state-machine integration suite'])
    except Exception as error:
        result['error'] = str(error)
        raise
    finally:
        out.write_text(json.dumps(result, ensure_ascii=False, indent=2), encoding='utf-8')
    print(json.dumps({'result': result['result'], 'passed': result['passed']}))


if __name__ == '__main__': main()
