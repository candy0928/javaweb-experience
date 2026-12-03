"""读取指定配置，验证MySQL8.4及部署后的附件拒绝；不重建/清空指定本机库。
用法 python verify_mysql84.py --config <课设内未提交JSON> --output <课设内结果目录>
配置字段 mysqlClient,host,port,database,user,password,baseUrl,deniedAccount,deniedPassword,observationId,fileId。
observationId/fileId必须为真实有效关联且deniedAccount属于其他单位。原件不会输出到文件。
"""
import argparse,json,os,subprocess,urllib.request,urllib.parse,urllib.error,http.cookiejar
from pathlib import Path
parser=argparse.ArgumentParser();parser.add_argument('--config',required=True);parser.add_argument('--output',required=True);args=parser.parse_args()
c=json.loads(Path(args.config).read_text(encoding='utf-8-sig'));out=Path(args.output);out.mkdir(parents=True,exist_ok=True)
env=os.environ.copy();env['MYSQL_PWD']=c['password']
cmd=[c['mysqlClient'],'--host='+c['host'],'--port='+str(c['port']),'--user='+c['user'],'--default-character-set=utf8mb4','--batch',c['database']]
def sql(text):
 r=subprocess.run(cmd,input=text.encode('utf-8'),capture_output=True,env=env)
 if r.returncode:raise RuntimeError('数据库执行失败；请核对连接、权限或结构，不重试初始化脚本')
 return '\n'.join(x for x in r.stdout.decode('utf-8').splitlines() if x)
version=sql('SELECT VERSION();');assert version.splitlines()[1].startswith('8.4.'),'目标不是MySQL8.4，停止'
# 必须先验证关联存在，避免拿不存在文件的404冒充跨单位授权结果。
obs=int(c['observationId']);file=int(c['fileId'])
relation=sql("SELECT COUNT(*) FROM file_relation r JOIN file_info f ON f.id=r.file_id AND f.deleted=0 JOIN observation o ON o.id=r.biz_id AND o.deleted=0 WHERE r.biz_type='OBSERVATION' AND r.deleted=0 AND r.biz_id="+str(obs)+' AND r.file_id='+str(file)+';')
assert relation.splitlines()[1]=='1','指定观察附件关系无效，停止'
account="'"+c['deniedAccount'].replace("'","''")+"'"
identity=sql("SELECT COUNT(*) FROM sys_user u JOIN sys_org_member m ON m.user_id=u.id AND m.deleted=0 AND m.status='ACTIVE' JOIN observation o ON o.id="+str(obs)+" JOIN field_task t ON t.id=o.task_id AND t.deleted=0 WHERE u.account="+account+" AND u.deleted=0 AND u.status='ENABLED' AND m.org_id<>t.org_id AND u.id<>o.user_id AND (t.executor_id IS NULL OR u.id<>t.executor_id) AND NOT EXISTS(SELECT 1 FROM sys_org_member mine WHERE mine.user_id=u.id AND mine.org_id=t.org_id AND mine.deleted=0 AND mine.status='ACTIVE') AND NOT EXISTS(SELECT 1 FROM sys_user_role ur JOIN sys_role r ON r.id=ur.role_id WHERE ur.user_id=u.id AND ur.status='ACTIVE' AND r.role_code IN ('ADMIN','SUPER_ADMIN')); ")
assert int(identity.splitlines()[1])>0,'拒绝账号不是可确认的跨单位身份，停止'
result=sql(Path(__file__).with_name('MySQL84关键路径.sql').read_text(encoding='utf-8'));(out/'mysql84-sql.txt').write_text(result,encoding='utf-8')
lines=result.splitlines()
def nextrow(header):
 for i,line in enumerate(lines):
  if line.split('\t')[0]==header:return lines[i+1].split('\t')
 raise AssertionError('缺少结果:'+header)
assert nextrow('srid')==['4326','1','0','0'],'边界夹具不符合预期'
assert nextrow('IS_NULLABLE')[0]=='YES' if any(x.startswith('IS_NULLABLE') for x in lines) else nextrow('is_nullable')[0]=='YES'
assert nextrow('id')[1]=='1','NULL插入失败'
assert nextrow('after_rollback_expected_0')==['0'],'回滚后仍有测试记录'
client=urllib.request.build_opener(urllib.request.HTTPCookieProcessor(http.cookiejar.CookieJar()));base=c['baseUrl'].rstrip('/')
client.open(base+'/login',urllib.parse.urlencode({'account':c['deniedAccount'],'password':c['deniedPassword']}).encode()).read()
# 登录失败不能误算成授权拒绝，必须成功读取登录后工作台。
home=client.open(base+'/home');assert '/login' not in home.url,'登录未成功'
try:
 response=client.open(base+'/api/file/biz/OBSERVATION/'+str(obs)+'/content?fileId='+str(file));response.close();raise AssertionError('跨单位读取未拒绝')
except urllib.error.HTTPError as e:assert e.code==404,'预期跨单位404，实际'+str(e.code)
(out/'http-result.json').write_text(json.dumps({'crossOrganizationStatus':404,'validRelationChecked':True,'version':version.splitlines()[1]},ensure_ascii=False,indent=2),encoding='utf-8')
print('MySQL8.4 SQL结果已保存（须核对各expected列及真实样点结果）；真实有效附件跨单位HTTP404验证通过。')
