"""P1-3真实HTTP验收。先执行独立库DatabaseIT（留下user01待审档案），再运行本脚本。
设置M5_LOGIN_PASSWORD；--mysql和仓库外--output必填。MySQL固定本机13365。
--database指定独立P1-3库，--http-port指定部署端口；--multi-reaudit验收R1/R2/R3及最终通过通知。
SQL只读，业务写操作均经HTTP及公共Service；保留最终测试数据，不清库。
"""
import argparse,html,http.cookiejar,json,os,re,subprocess,urllib.error,urllib.parse,urllib.request
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path
class NoRedirect(urllib.request.HTTPRedirectHandler):
    def redirect_request(self,*args):return None

def main():
    p=argparse.ArgumentParser(description=__doc__);p.add_argument('--mysql',required=True);p.add_argument('--output',required=True);p.add_argument('--database',default='senzhi_m5_p13_20261201');p.add_argument('--http-port',type=int,default=18088);p.add_argument('--multi-reaudit',action='store_true');a=p.parse_args()
    out=Path(a.output).resolve();repo=Path(__file__).resolve().parents[2];assert out!=repo and repo not in out.parents;out.mkdir(exist_ok=True,parents=True)
    db=a.database;assert re.fullmatch(r'senzhi_m5_p13_[a-z0-9_]+',db);base='http://127.0.0.1:'+str(a.http_port)+'/senzhi';password=os.environ['M5_LOGIN_PASSWORD'];checks=[]
    def sql(text):
        assert text.strip().upper().startswith('SELECT '),'验收脚本不直接写任何业务/公共表'
        r=subprocess.run([a.mysql,'--protocol=TCP','-h','127.0.0.1','-P','13365','-u','root','--default-character-set=utf8mb4','-N','-B',db,'-e',text],capture_output=True,encoding='utf-8',check=True);return r.stdout.strip()
    identity=sql('SELECT @@port,DATABASE(),@@datadir');assert identity.startswith('13365\t'+db+'\t') and 'Codex' in identity
    def client():return urllib.request.build_opener(urllib.request.HTTPCookieProcessor(http.cookiejar.CookieJar()),NoRedirect())
    def req(c,path,data=None):
        try:r=c.open(base+path,data=None if data is None else urllib.parse.urlencode(data).encode(),timeout=30)
        except urllib.error.HTTPError as e:r=e
        return r.code,r.read().decode('utf-8'),r.headers
    def check(name,ok):checks.append({'name':name,'passed':bool(ok)});assert ok,name
    def login(account):
        c=client();code,_,headers=req(c,'/login',{'account':account,'password':password});check('真实登录 '+account,code==302 and '/home' in headers.get('Location',''));return c
    def token(c):
        code,body,_=req(c,'/expert/cert/mine');assert code==200;return html.unescape(re.search(r'name="csrfToken" value="([^"]+)"',body)[1]) if 'name="csrfToken"' in body else None
    # 已通过账号的mine页面没有申请form，审核页取得其CSRF。
    def admin_token(c):
        code,body,_=req(c,'/expert/cert/review');assert code==200
        return html.unescape(re.search(r'name="csrfToken" value="([^"]+)"',body)[1])
    user=login('user01');admin=login('admin01');anon=client()
    profile=int(sql('SELECT id FROM expert_profile WHERE user_id=3'));other=int(sql('SELECT id FROM expert_profile WHERE user_id=2'))
    assert sql('SELECT cert_status FROM expert_profile WHERE id='+str(profile))=='PENDING','需要DatabaseIT后的未审核user01档案'
    reviewToken=admin_token(admin)
    # mine的PENDING页面本来也无form，借用审核请求检查CSRF时采用其既有session token。
    # user令牌由PENDING页面没有输入表单无法取得，先通过匿名拒绝/越权与管理员审核，再在REJECTED重提表单读取。
    def audit(pid,decision,opinion='',c=admin,csrf=None,**extra):
        data=dict(decision=decision,opinion=opinion,csrfToken=reviewToken if csrf is None else csrf);data.update(extra)
        return req(c,'/expert/cert/'+str(pid)+'/audit',data)
    check('未登录申请页被拦截',req(anon,'/expert/cert/mine')[0]==302)
    check('未登录提交被拦截',req(anon,'/expert/cert/apply',{'direction':'植物'})[0]==302)
    check('普通用户不能看审核列表',req(user,'/expert/cert/review')[0]==403)
    check('普通用户不能使用管理员CSRF审核',audit(other,'APPROVED',c=user)[0]==403)
    check('管理员不能自审',audit(other,'APPROVED')[0]==403)
    check('错误CSRF拒绝',audit(profile,'APPROVED',csrf='invalid')[0]==403)
    check('驳回必须填写原因',audit(profile,'REJECTED',' ')[0]==422)
    check('审核意见长度校验',audit(profile,'APPROVED','x'*501)[0]==422)
    check('拒绝任意状态绑定',audit(profile,'REVOKED','原因')[0]==422)
    check('未知申请404',audit(999999,'APPROVED')[0]==404)
    check('状态筛选非法值422',req(admin,'/expert/cert/review?status=UNKNOWN')[0]==422)
    check('REVOKED字典状态可筛选',req(admin,'/expert/cert/review?status=REVOKED')[0]==200)
    # 通过owner现有HTTP接口禁用/启用目标账号，不直接UPDATE sys_user。
    assert req(admin,'/admin/user/status',{'id':3,'status':'DISABLED'})[0]==302
    try:check('已禁用目标不可审核',audit(profile,'APPROVED')[0]==404)
    finally:assert req(admin,'/admin/user/status',{'id':3,'status':'ENABLED'})[0]==302
    opinion='<script>alert("P13")</script>'
    secondAdmin=login('admin01');secondToken=admin_token(secondAdmin)
    with ThreadPoolExecutor(max_workers=2) as pool:
        first=pool.submit(audit,profile,'REJECTED',opinion,operatorId='1',auditBy='1')
        second=pool.submit(audit,profile,'REJECTED',opinion,c=secondAdmin,csrf=secondToken)
        attempts=[first.result(),second.result()]
    check('并发审核仅一次成功且另一次409',sorted(item[0] for item in attempts)==[302,409])
    code,_,headers=next(item for item in attempts if item[0]==302)
    check('驳回PRG',code==302 and '/expert/cert/review' in headers.get('Location',''))
    check('驳回不授EXPERT',sql("SELECT COUNT(*) FROM sys_user_role ur JOIN sys_role r ON r.id=ur.role_id WHERE ur.user_id=3 AND r.role_code='EXPERT' AND ur.status='ACTIVE'")=='0')
    check('审核操作人来自登录态',sql('SELECT audit_by FROM expert_profile WHERE id='+str(profile))=='2')
    check('首次通知真实入库',sql("SELECT COUNT(*) FROM notification WHERE receiver_id=3 AND biz_type='EXPERT_AUDIT' AND biz_id="+str(profile))=='1')
    check('首次审核稳定R1键',sql("SELECT dedupe_key FROM notification WHERE receiver_id=3 AND biz_id="+str(profile))=='EXPERT_AUDIT#'+str(profile)+'#R1')
    body=req(user,'/expert/cert/mine?userId=2')[1]
    check('本人状态投影及审核意见转义',('data-profile-id="'+str(profile)+'"') in body and '已驳回' in body and opinion not in body and '&lt;script&gt;' in body)
    ownToken=token(user)
    before=sql('SELECT COUNT(*) FROM expert_profile')
    check('缺失申请CSRF拒绝',req(user,'/expert/cert/apply',{'direction':'植物'})[0]==403)
    check('方向不能为空',req(user,'/expert/cert/apply',{'direction':' ','csrfToken':ownToken})[0]==422)
    check('方向长度校验',req(user,'/expert/cert/apply',{'direction':'x'*51,'csrfToken':ownToken})[0]==422)
    check('简介长度校验',req(user,'/expert/cert/apply',{'direction':'植物','intro':'x'*4001,'csrfToken':ownToken})[0]==422)
    code,_,_=req(user,'/expert/cert/apply',{'direction':'植物','intro':'重新提交简介','csrfToken':ownToken,'userId':2,'certStatus':'APPROVED','proofFileId':999})
    check('重提PRG且复用唯一档案',code==302 and sql('SELECT COUNT(*) FROM expert_profile')==before and sql('SELECT id FROM expert_profile WHERE user_id=3')==str(profile))
    check('前端身份状态附件字段被忽略',sql('SELECT cert_status,COALESCE(proof_file_id,0) FROM expert_profile WHERE id='+str(profile))=='PENDING\t0')
    check('重提保留最近审核时间',sql('SELECT audit_time IS NOT NULL FROM expert_profile WHERE id='+str(profile))=='1')
    check('待审不能重复提交',req(user,'/expert/cert/apply',{'direction':'植物','csrfToken':ownToken})[0]==409)
    # 使用管理员先前仍有效的session令牌，原档案仍PENDING。
    if a.multi_reaudit:
        check('第一次重审驳回PRG',audit(profile,'REJECTED','仍需补充说明')[0]==302)
        check('第一次重审R2通知真实入库',sql("SELECT COUNT(*) FROM notification WHERE receiver_id=3 AND dedupe_key='EXPERT_AUDIT#"+str(profile)+"#R2'")=='1')
        ownToken=token(user)
        check('再次驳回后仍可同档案重提',req(user,'/expert/cert/apply',{'direction':'植物','intro':'第二次重提','csrfToken':ownToken})[0]==302)
    code,_,_=audit(profile,'APPROVED','复核通过',operatorId='1')
    check('审核通过PRG',code==302)
    check('批准与EXPERT真实授权',sql('SELECT cert_status FROM expert_profile WHERE id='+str(profile))=='APPROVED' and sql("SELECT COUNT(*) FROM sys_user_role ur JOIN sys_role r ON r.id=ur.role_id WHERE ur.user_id=3 AND r.role_code='EXPERT' AND ur.status='ACTIVE' AND ur.grant_by=2")=='1')
    transitions=sql("SELECT CONCAT(COALESCE(old_status,'NULL'),'->',new_status),operator_id FROM biz_history WHERE obj_type='EXPERT_PROFILE' AND obj_id="+str(profile)+' ORDER BY id').splitlines()
    expected=['NULL->PENDING\t3','PENDING->REJECTED\t2','REJECTED->PENDING\t3']
    if a.multi_reaudit:expected+=['PENDING->REJECTED\t2','REJECTED->PENDING\t3']
    expected+=['PENDING->APPROVED\t2']
    check('业务历史状态和实际操作人完整',transitions==expected)
    rounds=3 if a.multi_reaudit else 2
    expectedKeys=','.join('EXPERT_AUDIT#'+str(profile)+'#R'+str(i) for i in range(1,rounds+1))
    check('每轮审核均有独立通知且顺序完整',sql("SELECT GROUP_CONCAT(dedupe_key ORDER BY id) FROM notification WHERE receiver_id=3 AND biz_type='EXPERT_AUDIT' AND biz_id="+str(profile))==expectedKeys)
    check('最终通过通知使用本轮键',sql("SELECT COUNT(*) FROM notification WHERE receiver_id=3 AND dedupe_key='EXPERT_AUDIT#"+str(profile)+"#R"+str(rounds)+"' AND content LIKE '%已认证%'")=='1')
    check('重复审核409',audit(profile,'APPROVED')[0]==409)
    check('重复审核不新增通知',sql("SELECT COUNT(*) FROM notification WHERE receiver_id=3 AND biz_id="+str(profile))==str(rounds))
    check('通过后不能自行修改',req(user,'/expert/cert/apply',{'direction':'鸟类','csrfToken':ownToken})[0]==409)
    before=sql('SELECT COUNT(*) FROM biz_history')
    for _ in range(2):check('刷新保留已认证状态 '+str(_),'已认证' in req(user,'/expert/cert/mine')[1])
    check('刷新不重复写历史',sql('SELECT COUNT(*) FROM biz_history')==before)
    check('审核列表分页收敛及JSP渲染',req(admin,'/expert/cert/review?status=APPROVED&pageNum=2147483647')[0]==200)
    check('问答入口仍可访问',req(user,'/qa/session/list')[0]==200)
    titles=sql("SELECT biz_type,title FROM notification WHERE receiver_id=3 AND biz_id="+str(profile)+" ORDER BY id").splitlines()
    check('首次审核与重审标题区分',len(titles)==rounds and '首次审核' in titles[0] and all('重审' in title for title in titles[1:]))
    report={'result':'PASS','database':db,'port':13365,'url':base+'/expert/cert/mine','profile_id':profile,'checks':checks,'passed':len(checks),'failed':0,'auditRounds':rounds,'notificationKeys':expectedKeys.split(','),'knownIssues':[],'limitations':['首次申请与跨服务事务通过DatabaseIT验证；HTTP使用该测试遗留user01档案走驳回重提审批','注销用户过滤仅SQL静态核对，未直接改公共用户表制造注销记录','按组长6b90966规则统一EXPERT_AUDIT并用审核历史条数生成稳定轮次；本次不是人工浏览器验收']}
    (out/'p13-http-mysql.json').write_text(json.dumps(report,ensure_ascii=False,indent=2),encoding='utf-8');print(json.dumps(report,ensure_ascii=False,indent=2))
if __name__=='__main__':main()
