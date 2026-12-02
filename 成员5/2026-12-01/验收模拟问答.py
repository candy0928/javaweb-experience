"""真实HTTP/MySQL P1-2验收。测试只允许本机13365成员5独立库。
设置M5_LOGIN_PASSWORD；--mysql为客户端路径，--output为仓库外专用目录。
会保留测试会话/消息；故障注入仅针对新建测试会话的BOT，finally移除临时触发器。
正向真实知识引用仍受成员4契约/数据缺失阻塞，不伪造知识记录。
"""
import argparse
import html
import http.cookiejar
import json
import os
from pathlib import Path
import re
import subprocess
import urllib.error
import urllib.parse
import urllib.request
import uuid

class NoRedirect(urllib.request.HTTPRedirectHandler):
    def redirect_request(self, *args): return None

def main():
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--mysql',required=True)
    parser.add_argument('--output',required=True)
    args=parser.parse_args()
    out=Path(args.output).resolve()
    repo=Path(__file__).resolve().parents[2]
    assert out != repo and repo not in out.parents
    out.mkdir(parents=True,exist_ok=True)
    base='http://127.0.0.1:18087/senzhi'
    db='senzhi_m5_p11_20261201'
    password=os.environ['M5_LOGIN_PASSWORD']
    checks=[]
    marker='P12-'+uuid.uuid4().hex[:10]
    def sql(text):
        r=subprocess.run([args.mysql,'--protocol=TCP','-h','127.0.0.1','-P','13365','-u','root','--default-character-set=utf8mb4','-N','-B',db,'-e',text],capture_output=True,encoding='utf-8')
        if r.returncode: raise RuntimeError(r.stderr)
        return r.stdout.strip()
    identity=sql('SELECT @@port,DATABASE(),@@datadir')
    assert identity.startswith('13365\t'+db+'\t') and 'Codex' in identity and 'mysql-data' in identity
    def client(): return urllib.request.build_opener(urllib.request.HTTPCookieProcessor(http.cookiejar.CookieJar()),NoRedirect())
    def req(c,path,data=None):
        try: r=c.open(base+path,data=None if data is None else urllib.parse.urlencode(data).encode(),timeout=30)
        except urllib.error.HTTPError as e: r=e
        return r.code,r.read().decode('utf-8'),r.headers
    def check(name,value):
        checks.append({'name':name,'passed':bool(value)})
        assert value,name
    def login(account):
        c=client();code,_,headers=req(c,'/login',{'account':account,'password':password})
        check('真实登录 '+account,code==302 and '/home' in headers.get('Location',''))
        return c
    def csrf(c):
        code,body,_=req(c,'/qa/session/list');assert code==200
        return html.unescape(re.search(r'name="csrfToken" value="([^"]+)"',body)[1])
    def new(c,title):
        assert req(c,'/qa/session/create',{'title':title,'csrfToken':csrf(c)})[0]==302
        return int(sql("SELECT id FROM chat_session WHERE title='"+title+"' ORDER BY id DESC LIMIT 1"))
    anon=client();user=login('user01');admin=login('admin01')
    session=new(user,marker)
    route='/qa/session/'+str(session)
    count=lambda: int(sql('SELECT COUNT(*) FROM chat_message WHERE session_id='+str(session)))
    def send(question,c=user,**extra):
        data=dict(question=question,csrfToken=csrf(c));data.update(extra)
        return req(c,route+'/message',data)
    check('未登录详情被拦截',req(anon,route)[0]==302)
    check('未登录发送被拦截',req(anon,route+'/message',{'question':'问题'})[0]==302 and count()==0)
    check('空历史JSP正确渲染', '暂无消息' in req(user,route)[1])
    check('他人会话详情404',req(admin,route)[0]==404)
    check('他人会话发送404且无写入',send('问题',admin)[0]==404 and count()==0)
    check('缺失CSRF403',req(user,route+'/message',{'question':'问题'})[0]==403)
    check('错误CSRF403',send('问题',csrfToken='invalid')[0]==403 and count()==0)
    for bad in ['  ','x'*2001]:
        check('空白或超长拒绝 '+str(len(bad)),send(bad)[0]==302 and count()==0)
    questions=[('如何创建问答会话？','TEMPLATE'),('请讲讲创建会话的方法吧','KEYWORD'),('zz-unknown-987','TEMPLATE')]
    for question,mode in questions:
        before=count();code,_,headers=send(question,userId='2')
        check('PRG '+mode,code==302 and route in headers.get('Location',''))
        rows=sql("SELECT msg_type,COALESCE(answer_mode,'NULL') FROM chat_message WHERE session_id="+str(session)+" ORDER BY id DESC LIMIT 2").splitlines()
        check('USER/BOT真实入库 '+question,count()==before+2 and rows==['BOT\t'+mode,'USER\tNULL'])
    check('前端伪造用户无效',sql('SELECT user_id FROM chat_session WHERE id='+str(session))=='3')
    code,body,_=req(user,route)
    check('真实问答历史与模拟来源展示',code==200 and 'SIMULATED' in body and '未命中' in body and '暂无可用引用' in body)
    check('空来源不伪造引用',sql('SELECT COUNT(*) FROM answer_reference r JOIN chat_message m ON m.id=r.message_id WHERE m.session_id='+str(session))=='0')
    xss='<script>alert("'+marker+'")</script>'
    send(xss)
    body=req(user,route)[1]
    check('问题JSP安全转义',xss not in body and '&lt;script&gt;' in body)
    before=count()
    for _ in range(2):
        body=req(user,route)[1]
        ids=[int(x) for x in re.findall(r'data-message-id="(\d+)"',body)]
        expected=[int(x) for x in sql('SELECT id FROM chat_message WHERE session_id='+str(session)+' ORDER BY create_time,id').splitlines()]
        check('刷新持久化与稳定顺序 '+str(_),ids==expected and count()==before)
    deleted=new(user,marker+'-deleted')
    sql('UPDATE chat_session SET deleted=1 WHERE id='+str(deleted))
    check('已删除详情404',req(user,'/qa/session/'+str(deleted))[0]==404)
    check('已删除发送404',req(user,'/qa/session/'+str(deleted)+'/message',{'question':'问题','csrfToken':csrf(user)})[0]==404)
    check('已删除会话无消息写入',sql('SELECT COUNT(*) FROM chat_message WHERE session_id='+str(deleted))=='0')
    trigger='m5_p12_fail_'+uuid.uuid4().hex[:12]
    before=count()
    sql("DELIMITER $$\nCREATE TRIGGER "+trigger+" BEFORE INSERT ON chat_message FOR EACH ROW BEGIN IF NEW.session_id="+str(session)+" AND NEW.msg_type='BOT' THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='M5 isolated BOT failure'; END IF; END$$\nDELIMITER ;")
    try:
        code,error,_=send('触发测试故障')
        check('BOT故障不报告成功',code!=302 and '系统忙' in error)
        check('真实事务回滚USER和BOT',count()==before)
    finally: sql('DROP TRIGGER '+trigger)
    check('故障注入已移除',sql("SELECT COUNT(*) FROM information_schema.triggers WHERE trigger_schema=DATABASE() AND trigger_name='"+trigger+"'")=='0')
    send('恢复后发送问题')
    check('故障恢复后正常发送',count()==before+2)
    literal=marker+'-50%_'
    new(user,literal)
    query=urllib.parse.urlencode({'keyword':'50%_','pageSize':10})
    code,body,_=req(user,'/qa/session/list?'+query)
    ids=[int(x) for x in re.findall(r'<tr><td>(\d+)</td>',body)]
    expected=[int(x) for x in sql("SELECT id FROM chat_session WHERE user_id=3 AND deleted=0 AND title LIKE '%50=%=_%' ESCAPE '=' ORDER BY create_time DESC,id DESC").splitlines()]
    check('关键词按字面匹配百分号下划线，COUNT/LIMIT同过滤',code==200 and ids==expected[:10] and int(re.search(r'共\s*(\d+)\s*条',body)[1])==len(expected))
    # 构造超过一页的同关键词会话，检查下一页保留中文及特殊参数。
    keyword=marker+'关键词&'
    for n in range(11): new(user,keyword+str(n))
    body=req(user,'/qa/session/list?'+urllib.parse.urlencode({'keyword':keyword}))[1]
    nexturl=html.unescape(re.search(r'href="([^"]+)">下一页',body)[1])
    query=urllib.parse.parse_qs(urllib.parse.urlparse(nexturl).query)
    check('分页链接保留中文和特殊字符关键词',query.get('keyword')==[keyword] and query.get('pageNum')==['2'])
    report={'result':'PASS','database':db,'port':13365,'url':base+route,'session_id':session,'marker':marker,'checks':checks,'passed':len(checks),'failed':0,'blocked':['真实知识引用正向端到端：成员4契约与有效来源未提供；未创建假知识记录'],'limitations':['故障错误页沿用主线异常处理，页面包含500但HTTP可能为200；以数据库回滚为事务证据']}
    (out/'p12-http-mysql.json').write_text(json.dumps(report,ensure_ascii=False,indent=2),encoding='utf-8')
    print(json.dumps(report,ensure_ascii=False,indent=2))

if __name__=='__main__': main()
