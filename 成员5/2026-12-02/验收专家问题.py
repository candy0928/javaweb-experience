"""独立成员5问题库HTTP验收；先运行ExpertQuestionDatabaseIT准备有效专家。
设置M5_LOGIN_PASSWORD。保留数据，不在已变更角色的旧夹具上从头重跑。
"""
import argparse,html,http.cookiejar,json,os,re,subprocess,urllib.request,urllib.parse,urllib.error,uuid
from pathlib import Path
from concurrent.futures import ThreadPoolExecutor
p=argparse.ArgumentParser();p.add_argument('--mysql',required=True);p.add_argument('--database',required=True);p.add_argument('--port',type=int,required=True);p.add_argument('--output',required=True);p.add_argument('--full',action='store_true');a=p.parse_args()
assert re.fullmatch(r'senzhi_m5_question_[a-z0-9_]+',a.database)
base='http://127.0.0.1:'+str(a.port)+'/senzhi';out=Path(a.output);out.mkdir(exist_ok=True,parents=True)
mysql=a.mysql
def sql(s):
 assert s.lstrip().upper().startswith('SELECT ')
 return subprocess.check_output([mysql,'--protocol=TCP','-h','127.0.0.1','-P','13365','-u','root','--default-character-set=utf8mb4','-N','-B',a.database,'-e',s],encoding='utf-8').strip()
assert sql('SELECT @@port,DATABASE(),@@datadir').startswith('13365\t'+a.database+'\t')
class NoRedirect(urllib.request.HTTPRedirectHandler):
 def redirect_request(self,*args):return None
def client():return urllib.request.build_opener(urllib.request.HTTPCookieProcessor(http.cookiejar.CookieJar()),NoRedirect())
def req(c,path,data=None):
 try:r=c.open(base+path,None if data is None else urllib.parse.urlencode(data).encode(),timeout=20)
 except urllib.error.HTTPError as e:r=e
 return r.code,r.read().decode('utf-8'),r.headers
checks=[]
def check(name,ok):checks.append({'name':name,'passed':bool(ok)});assert ok,name
def login(name):
 c=client();code,_,headers=req(c,'/login',{'account':name,'password':os.environ['M5_LOGIN_PASSWORD']});check('真实登录 '+name,code==302 and '/home' in headers.get('Location',''));return c
def tokens(c,path='/expert/question/list'):
 code,body,_=req(c,path);assert code==200
 result={name:html.unescape(re.search(r'name="'+name+r'" value="([^"]+)"',body)[1]) for name in ['csrfToken','formToken'] if 'name="'+name+'"' in body}
 if 'csrfToken' not in result and path!='/expert/question/list':result.update(tokens(c))
 match=re.search(r'data-question-version="(\d+)"',body)
 if match:result['expectedVersion']=match[1]
 return result
def create(c,title):
 data=tokens(c);data.update(title=title,direction='植物',background='问题背景');code,_,h=req(c,'/expert/question/create',data);assert code==302;return int(re.search(r'/expert/question/(\d+)',h['Location'])[1])
user=login('user01');admin=login('admin01');expert=login('superadmin');anon=client()
check('未登录问题页拒绝',req(anon,'/expert/question/list')[0]==302)
check('普通用户不能看管理列表',req(user,'/expert/question/list?scope=manage')[0]==403)
check('普通用户不能看专家工作列表',req(user,'/expert/question/list?scope=assigned')[0]==403)
check('非法状态筛选422',req(user,'/expert/question/list?status=BAD')[0]==422)
data=tokens(user);data.update(title='<script>alert("question")</script>',background='<img src=x onerror=alert(1)>',direction='植物',userId='1',askerId='1',status='CLOSED',fromChatMsgId='999',isPublic='1')
before=int(sql('SELECT COUNT(*) FROM expert_question'))
check('缺失CSRF拒绝',req(user,'/expert/question/create',{'title':'x','formToken':data['formToken']})[0]==403)
check('未签发表单令牌拒绝',req(user,'/expert/question/create',{'title':'x','csrfToken':data['csrfToken'],'formToken':'invalid'})[0]==409)
with ThreadPoolExecutor(2) as pool:
 jobs=[pool.submit(req,user,'/expert/question/create',data) for _ in range(2)];responses=[j.result() for j in jobs]
check('并发重复提问返回同一问题',all(r[0]==302 for r in responses) and responses[0][2]['Location']==responses[1][2]['Location'])
q=int(re.search(r'/expert/question/(\d+)',responses[0][2]['Location'])[1]);path='/expert/question/'+str(q)
check('提问仅新增一行',int(sql('SELECT COUNT(*) FROM expert_question'))==before+1)
check('前端身份状态来源公开字段不绑定',sql('SELECT asker_id,status,COALESCE(from_chat_msg_id,0),is_public FROM expert_question WHERE id='+str(q))=='3\tUNASSIGNED\t0\t0')
code,body,_=req(user,path)
check('标题背景转义',code==200 and '&lt;script&gt;' in body and '<script>alert' not in body and '<img src=x' not in body)
check('详情L2统一布局',body.count('<html')==1 and body.count('<body')==1 and '/static/css/base.css' in body and 'sz-workbench' in body)
body=req(user,'/expert/question/list')[1]
check('列表L2及组件接入',body.count('<html')==1 and '/static/css/base.css' in body and 'data-list-ui' in body and 'data-question-id="'+str(q)+'"' in body)
private=create(expert,'其他用户私有问题')
check('他人私有详情拒绝',req(user,'/expert/question/'+str(private))[0]==403)
check('本人列表不含他人问题','data-question-id="'+str(private)+'"' not in req(user,'/expert/question/list')[1])
def action(c,suffix,**kwargs):
 t=tokens(c,path);data={'csrfToken':t['csrfToken'],'expectedVersion':t.get('expectedVersion','')};data.update(kwargs);return req(c,path+'/'+suffix,data)
check('普通用户无法分派',action(user,'assign',expertId=1)[0]==403)
check('分派无认证用户拒绝',action(admin,'assign',expertId=3)[0]==422)
admin2=login('admin01');t1=tokens(admin,path);t2=tokens(admin2,path)
with ThreadPoolExecutor(2) as pool:
 jobs=[pool.submit(req,c,path+'/assign',{'csrfToken':t['csrfToken'],'expertId':1,'operatorId':1,'expectedVersion':t['expectedVersion']}) for c,t in [(admin,t1),(admin2,t2)]];codes=sorted(j.result()[0] for j in jobs)
check('并发分派仅一次成功',codes==[302,409])
def state():return sql('SELECT status FROM expert_question WHERE id='+str(q))
def notices():return sql("SELECT GROUP_CONCAT(dedupe_key ORDER BY id) FROM notification WHERE biz_type='EXPERT_ASSIGN' AND biz_id="+str(q))
check('待接收状态实际入库',state()=='ASSIGNED')
check('首次分派A1入库',notices()=='EXPERT_ASSIGN#'+str(q)+'#A1')
check('实际分派人来自登录态',sql("SELECT operator_id FROM biz_history WHERE obj_type='EXPERT_QUESTION' AND obj_id="+str(q)+" AND new_status='ASSIGNED'")=='2')
check('非指定专家不能接收',action(admin,'accept')[0]==403)
check('拒收必须有原因',action(expert,'reject',reason=' ')[0]==422)
check('专家合法拒收',action(expert,'reject',reason='请转合适方向')[0]==302 and state()=='UNASSIGNED')
check('拒收清空专家并保留历史原因',sql('SELECT COALESCE(expert_id,0) FROM expert_question WHERE id='+str(q))=='0' and '专家ID=1' in sql("SELECT reason FROM biz_history WHERE obj_type='EXPERT_QUESTION' AND obj_id="+str(q)+" AND old_status='ASSIGNED' AND new_status='UNASSIGNED'"))
check('重复拒收不成功',req(expert,path+'/reject',{'csrfToken':tokens(expert)['csrfToken'],'reason':'再次拒收'})[0] in [403,409])
check('拒收后旧分派表单不能变成新一轮',req(admin,path+'/assign',{'csrfToken':t1['csrfToken'],'expectedVersion':t1['expectedVersion'],'expertId':1})[0]==409 and state()=='UNASSIGNED')
check('合法重新分派',action(admin,'assign',expertId=1)[0]==302 and state()=='ASSIGNED')
check('重新分派产生A2独立通知',notices()=='EXPERT_ASSIGN#'+str(q)+'#A1,EXPERT_ASSIGN#'+str(q)+'#A2')
check('专家接收进入处理中',action(expert,'accept')[0]==302 and state()=='IN_PROGRESS')
check('重复接收409',action(expert,'accept')[0]==409)
check('重复分派409',action(admin,'assign',expertId=1)[0]==409)
check('重复请求不新增分派通知',notices().count(',')==1)
transitions=sql("SELECT CONCAT(COALESCE(old_status,'NULL'),'->',new_status) FROM biz_history WHERE obj_type='EXPERT_QUESTION' AND obj_id="+str(q)+' ORDER BY id').splitlines()
check('P0全部状态历史完整',transitions==['NULL->UNASSIGNED','UNASSIGNED->ASSIGNED','ASSIGNED->UNASSIGNED','UNASSIGNED->ASSIGNED','ASSIGNED->IN_PROGRESS'])
count=sql("SELECT COUNT(*) FROM biz_history WHERE obj_type='EXPERT_QUESTION' AND obj_id="+str(q))
for _ in range(2):check('刷新持久化'+str(_),'data-question-state="IN_PROGRESS"' in req(user,path)[1])
check('刷新不重复写历史',sql("SELECT COUNT(*) FROM biz_history WHERE obj_type='EXPERT_QUESTION' AND obj_id="+str(q))==count)
if a.full:
 check('管理员不能提前关闭',action(admin,'close',reason='提前关闭')[0]==409)
 check('提问者不能代写专家答复',action(user,'answer',content='代写')[0]==403)
 check('首次请求补充',action(expert,'request-supplement',content='请补充第一轮文字')[0]==302 and state()=='NEED_SUPPLEMENT')
 oldSupplement=tokens(user,path);oldSupplement['content']='第一轮本人补充'
 check('管理员不可代补',action(admin,'supplement',content='管理员补充')[0]==403)
 check('第一轮本人补充',req(user,path+'/supplement',oldSupplement)[0]==302 and state()=='IN_PROGRESS')
 check('同轮重复补充409',req(user,path+'/supplement',oldSupplement)[0]==409)
 check('第二轮请求补充',action(expert,'request-supplement',content='请补充第二轮文字')[0]==302 and state()=='NEED_SUPPLEMENT')
 check('旧补充表单不能跨轮重放',req(user,path+'/supplement',oldSupplement)[0]==409 and sql('SELECT COUNT(*) FROM expert_question_supplement WHERE question_id='+str(q))=='1')
 check('第二轮本人补充',action(user,'supplement',content='<img src=x onerror=alert(1)>第二轮补充')[0]==302 and state()=='IN_PROGRESS')
 supplementKeys=sql("SELECT GROUP_CONCAT(dedupe_key ORDER BY id) FROM notification WHERE biz_id="+str(q)+" AND biz_type IN ('SUPPLEMENT','SUPPLEMENT_DONE')")
 check('两轮请求与完成四条独立通知',supplementKeys==','.join(x+str(q)+suffix for x,suffix in [('SUPPLEMENT#','#S1'),('SUPPLEMENT_DONE#','#S1'),('SUPPLEMENT#','#S2'),('SUPPLEMENT_DONE#','#S2')]))
 expert2=login('superadmin');ta=tokens(expert,path);tb=tokens(expert2,path)
 with ThreadPoolExecutor(2) as pool:
  jobs=[pool.submit(req,c,path+'/answer',{'csrfToken':t['csrfToken'],'expectedVersion':t['expectedVersion'],'content':'<b>最终答复</b>','authorId':3}) for c,t in [(expert,ta),(expert2,tb)]];codes=sorted(j.result()[0] for j in jobs)
 check('并发正式答复仅一次成功',codes==[302,409] and state()=='ANSWERED')
 check('正式答复仅一条且作者来自登录态',sql("SELECT COUNT(*),MIN(author_id) FROM expert_reply WHERE question_id="+str(q)+" AND reply_type='ANSWER'")=='1\t1')
 check('请求补充与正式答复类型正确',sql('SELECT COUNT(*) FROM expert_reply WHERE question_id='+str(q))=='3')
 check('用户补充只写独立表',sql('SELECT COUNT(*),MIN(author_id) FROM expert_question_supplement WHERE question_id='+str(q))=='2\t3')
 body=req(user,path)[1]
 check('答复补充真实展示及转义','&lt;b&gt;最终答复&lt;/b&gt;' in body and '<img src=x' not in body and '<b>最终答复</b>' not in body)
 check('管理员代关必须填写原因',action(admin,'close',reason=' ')[0]==422)
 check('管理员合法代关',action(admin,'close',reason='确认已经解决')[0]==302 and state()=='CLOSED')
 check('答复和管理员关闭通知',sql("SELECT GROUP_CONCAT(dedupe_key ORDER BY id) FROM notification WHERE biz_id="+str(q)+" AND biz_type IN ('REPLY','EXPERT_CLOSE')")=='REPLY#'+str(q)+',EXPERT_CLOSE#'+str(q))
 check('关闭后重复操作拒绝',action(admin,'close',reason='再次关闭')[0]==409 and action(expert,'answer',content='再次答复')[0]==409 and action(user,'supplement',content='再次补充')[0]==409)
 expected=transitions+['IN_PROGRESS->NEED_SUPPLEMENT','NEED_SUPPLEMENT->IN_PROGRESS','IN_PROGRESS->NEED_SUPPLEMENT','NEED_SUPPLEMENT->IN_PROGRESS','IN_PROGRESS->ANSWERED','ANSWERED->CLOSED']
 check('完整六态及多轮历史顺序',sql("SELECT CONCAT(COALESCE(old_status,'NULL'),'->',new_status) FROM biz_history WHERE obj_type='EXPERT_QUESTION' AND obj_id="+str(q)+' ORDER BY id').splitlines()==expected)
 ownerQuestion=create(user,'本人确认关闭测试');ownerPath='/expert/question/'+str(ownerQuestion)
 def ownerAction(c,suffix,**kwargs):
  t=tokens(c,ownerPath);t.update(kwargs);return req(c,ownerPath+'/'+suffix,t)
 assert ownerAction(admin,'assign',expertId=1)[0]==302 and ownerAction(expert,'accept')[0]==302 and ownerAction(expert,'answer',content='本人关闭答复')[0]==302
 check('本人可确认关闭无需管理员原因',ownerAction(user,'close',reason='')[0]==302 and sql('SELECT status FROM expert_question WHERE id='+str(ownerQuestion))=='CLOSED')
 check('本人关闭不伪造管理员通知',sql("SELECT COUNT(*) FROM notification WHERE biz_type='EXPERT_CLOSE' AND biz_id="+str(ownerQuestion))=='0')
report={'result':'PASS','phase':'P1' if a.full else 'P0','database':a.database,'url':base+path,'questionId':q,'states':['UNASSIGNED','ASSIGNED','IN_PROGRESS','NEED_SUPPLEMENT','ANSWERED','CLOSED'] if a.full else ['UNASSIGNED','ASSIGNED','IN_PROGRESS'],'passed':len(checks),'failed':0,'checks':checks,'limitations':['真实HTTP渲染与SQL核验，不冒称浏览器手点/移动截图','文字业务；附件、知识引用与公开/批删未实现']}
(out/'question-http.json').write_text(json.dumps(report,ensure_ascii=False,indent=2),encoding='utf-8');print(json.dumps({k:report[k] for k in ['result','phase','questionId','passed','failed']}))
