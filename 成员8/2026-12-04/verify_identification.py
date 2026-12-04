"""仅在本机 m8_1204_delivery 隔离库运行；识别记录为 SIMULATED 测试夹具，不代表真实识别样本。
先启动12.4容器并运行12.3/裁定落实/verify_http.py，将其JSON写入 .tools/m8-1204-http.json。
"""
from pathlib import Path
import os,subprocess,json,urllib.request as u,urllib.parse as p,urllib.error,http.cookiejar,re,uuid,concurrent.futures
root=Path(__file__).resolve().parents[3];out=Path(__file__).resolve().parent
base=os.environ.get('M8_TEST_URL','http://127.0.0.1:18094/senzhi');assert base.startswith('http://127.0.0.1:18094/')
env=os.environ.copy();env['MYSQL_PWD']=os.environ.get('M8_TEST_DB_PASSWORD','123456')
cmd=[str(root/'.tools/mysql-8.4.13-winx64/bin/mysql.exe'),'-h127.0.0.1','-P3307','-uroot','--batch','--skip-column-names','--default-character-set=utf8mb4','m8_1204_delivery']
def sql(s):
 r=subprocess.run(cmd,input=s.encode(),capture_output=True,env=env);assert not r.returncode,r.stderr.decode(errors='replace');return '\n'.join(x for x in r.stdout.decode().splitlines() if x)
assert sql('SELECT VERSION()').startswith('8.4.')
prior=json.loads((root/'.tools/m8-1204-http.json').read_text(encoding='utf-8-sig'));fid=prior['fileId'];checks=[]
def req(c,path,data=None,status=200):
 try:r=c.open(base+path,None if data is None else p.urlencode(data,doseq=True).encode());body=r.read().decode();code=r.status
 except urllib.error.HTTPError as e:code=e.code;body=e.read().decode()
 assert code==status,(path,code,body[:500]);checks.append([path.split('?')[0],code]);return body
def login(name):
 c=u.build_opener(u.HTTPCookieProcessor(http.cookiejar.CookieJar()));req(c,'/login',dict(account=name,password='123456'));token=re.search('name="csrf" value="([^"]+)"',req(c,'/field/observation/edit')).group(1);return c,token
w,wt=login('worker01');other,ot=login('user02')
owner=int(sql("SELECT id FROM sys_user WHERE account='worker01'"));nonce=uuid.uuid4().hex[:12]
def fixture(n,status='SUCCESS'):
 statement="INSERT INTO identify_task(task_no,submitter_id,task_type,media_type,file_id,status,create_by) VALUES('M8-1204-"+nonce+'-'+str(n)+"',"+str(owner)+",'ANIMAL_ID','IMAGE',"+str(fid)+",'"+status+"',"+str(owner)+");"
 sql(statement.replace("-"+str(n)+"'","-spare"+str(n)+"'"))
 t=int(sql(statement+'SELECT LAST_INSERT_ID();'))
 r=int(sql("INSERT INTO identify_result(task_id,species_id,result_source,create_by) VALUES("+str(t)+",9,'SIMULATED',"+str(owner)+");SELECT LAST_INSERT_ID();"));assert r!=t;return t,r
t,r=fixture(1)
od=dict(csrf=wt,sourceType='IDENTIFY',sourceId=r,speciesId=10,fileId=fid,tentativeName='红隼（用户确认）',observedAt='2026-12-04T08:00',quantity=1,habitat='林地',description='12.4模拟识别转存验收',longitude=115.501,latitude=40.519,coordinateSystem='WGS84',locationSource='MANUAL',individualMode='NONE')
prefill=req(w,'/field/observation/edit?'+p.urlencode(dict(sourceId=r,speciesId=10,fileId=fid)))
assert 'name="sourceId" min="1" value="'+str(r)+'"' in prefill
req(other,'/field/observation/edit?'+p.urlencode(dict(sourceId=r,speciesId=10,fileId=fid)),status=404)
# result ID与task ID不同；采用用户确认物种10，不能强制等于模拟候选9。
req(w,'/field/observation/save',dict(od,sourceId=t),404)
req(other,'/field/observation/save',dict(od,csrf=ot),404)
req(w,'/field/observation/save',dict(od,fileId=fid+1000000),422)
req(w,'/field/observation/save',dict(od,speciesId=''),422)
req(w,'/field/observation/save',dict(od,speciesId=999999),422)
req(w,'/field/observation/save',dict(od,fileIds=fid),422)
req(w,'/field/observation/save',dict(od,individualMode='EXISTING',individualId=prior['individualId']),422)
assert sql("SELECT COUNT(*) FROM observation WHERE source_type='IDENTIFY' AND source_id="+str(r))=='0'
# 两个独立登录会话真实并发请求同一结果，数据库唯一键必须只保留一条。
w2,wt2=login('worker01')
def save(pair):
 c,token=pair
 try:return c.open(base+'/field/observation/save',p.urlencode(dict(od,csrf=token)).encode()).status
 except urllib.error.HTTPError as e:
  body=e.read().decode();assert e.code==409 and '该识别结果已转存' in body;return e.code
with concurrent.futures.ThreadPoolExecutor(max_workers=2) as pool:codes=sorted(pool.map(save,[(w,wt),(w2,wt2)]))
assert codes==[200,409],codes
row=sql("SELECT id,species_id,source_id,public_scope,individual_id IS NULL FROM observation WHERE source_type='IDENTIFY' AND source_id="+str(r)).split('\t');assert row[1:]==['10',str(r),'PRIVATE','1'];oid=int(row[0])
assert sql("SELECT COUNT(*) FROM file_relation WHERE biz_type='OBSERVATION' AND biz_id="+str(oid)+" AND file_id="+str(fid)+" AND deleted=0")=='1'
req(w,'/field/observation/save',od,409)
req(other,'/api/file/biz/OBSERVATION/'+str(oid)+'/content?fileId='+str(fid),status=404)
# 已停用区域任务采集由verify_rulings覆盖；这里检查无效识别状态和已删结果。
t2,r2=fixture(2,'PENDING');req(w,'/field/observation/save',dict(od,sourceId=r2),409)
t3,r3=fixture(3);sql('UPDATE identify_result SET deleted=1 WHERE id='+str(r3));req(w,'/field/observation/save',dict(od,sourceId=r3),404)
# 实测MySQL CHECK生效（语句失败，无业务记录留下）。
bad=subprocess.run(cmd,input=b"INSERT INTO post(author_id,category,title,content,status) VALUES(1,'INVALID','M8 CHECK','test','DRAFT');",capture_output=True,env=env)
assert bad.returncode and b'3819' in bad.stderr,bad.stderr
geometry=sql((root/'github/成员8/2026-12-03/裁定落实/MySQL84关键路径.sql').read_text(encoding='utf8'));assert '4326\t1\t0\t0' in geometry
(out/'mysql84-key-paths.txt').write_text(geometry,encoding='utf8')
result=dict(database='m8_1204_delivery',version=sql('SELECT VERSION()'),taskId=t,resultId=r,observationId=oid,fileId=fid,confirmedSpeciesId=10,candidateSpeciesId=9,concurrentStatuses=codes,rollbackBeforeRetry=True,checkConstraintError=3819,httpChecks=len(checks)+2,checks=checks)
(out/'identification-result.json').write_text(json.dumps(result,ensure_ascii=False,indent=2),encoding='utf8');print(json.dumps(result,ensure_ascii=False,indent=2))
