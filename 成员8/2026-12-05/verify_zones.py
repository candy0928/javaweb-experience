"""只操作12/5隔离库，造数据不作为真实业务样本。"""
from pathlib import Path
import json,os,subprocess,urllib.request as u,urllib.parse as p,urllib.error,http.cookiejar,re,uuid
root=Path(__file__).resolve().parents[3];out=Path(__file__).parent;base='http://127.0.0.1:18096/senzhi';checks=[]
env=os.environ.copy();env['MYSQL_PWD']='123456';cmd=[str(root/'.tools/mysql-8.4.13-winx64/bin/mysql.exe'),'-h127.0.0.1','-P3307','-uroot','--batch','--skip-column-names','--default-character-set=utf8mb4','m8_1205_delivery']
def sql(s):
 r=subprocess.run(cmd,input=s.encode(),capture_output=True,env=env);assert not r.returncode,r.stderr;return '\n'.join(x for x in r.stdout.decode().splitlines() if x)
def req(c,path,data=None,status=200):
 try:r=c.open(base+path,None if data is None else p.urlencode(data).encode());body=r.read().decode();code=r.status
 except urllib.error.HTTPError as e:body=e.read().decode();code=e.code
 assert code==status,(path,code,body[:400]);checks.append([path.split('?')[0],code]);return body
def login(name):
 c=u.build_opener(u.HTTPCookieProcessor(http.cookiejar.CookieJar()));req(c,'/login',dict(account=name,password='123456'));token=re.search('name="csrf" value="([^"]+)"',req(c,'/field/observation/edit')).group(1);return c,token
browser=json.loads((out/'browser-workflow.json').read_text(encoding='utf8'));zone=browser['zoneId'];a,at=login('orgmgrA');w,wt=login('worker01');b,bt=login('orgmgrB')
draft=dict(csrf=at,name='12.5边界测试-'+uuid.uuid4().hex[:8],projectId=1,workAreaId=zone,orgId=999,execType='GROUND',priority='NORMAL',startTime='2026-12-05T08:00',endTime='2026-12-08T18:00',objective='隔离库边界验收',requirements='原图',maxAccuracy=50,minAudio=0)
def create(d):
 body=req(a,'/field/task/save',d);return int(re.search('data-map-task="([0-9]+)"',body).group(1))
t=create(draft);assert sql('SELECT org_id FROM field_task WHERE id='+str(t))=='1'
req(b,'/field/task/save',dict(draft,csrf=bt),403);req(w,'/field/task/save',dict(draft,csrf=wt),403)
req(a,'/field/task/save',dict(draft,projectId=2),422);req(a,'/field/task/save',dict(draft,surveySiteId=2),422)
# 父区样点只有在分区内才能关联。
small=int(sql("INSERT INTO work_area(area_code,area_name,org_id,parent_id,node_type,boundary_type,boundary_geojson,status,version_no) VALUES('M8-SMALL-"+uuid.uuid4().hex[:8]+"','小分区',1,1,'ZONE','POLYGON','{\"type\":\"Polygon\",\"coordinates\":[[[115.495,40.514],[115.496,40.514],[115.496,40.515],[115.495,40.515],[115.495,40.514]]]}','ACTIVE',1);SELECT LAST_INSERT_ID();"))
req(a,'/field/task/save',dict(draft,workAreaId=small,surveySiteId=1),422)
# 父区之内但分区之外的计划点发布必须拒绝，不能扩大到父区几何。
req(a,'/field/point/save',dict(csrf=at,taskId=t,name='越过分区的点',sortNo=1,pointType='WALK',longitude=115.506,latitude=40.519,requiredFlag=0,arrivalRadius=50,minPhotos=0,instructions='越区测试'))
req(a,'/field/task/action',dict(csrf=at,id=t,action='publish',version=0),422)
# 禁止停用父区或停用分区时创建；在途权限不因停用撤销。
for target in [1,zone]:
 sql("UPDATE work_area SET status='DISABLED' WHERE id="+str(target))
 try:req(a,'/field/task/save',draft,409)
 finally:sql("UPDATE work_area SET status='ACTIVE' WHERE id="+str(target))
# 草稿修复：只更新缺org的草稿，重复补跑为0；非草稿不动。
legacy=create(draft);sql('UPDATE field_task SET org_id=NULL WHERE id='+str(legacy))
body=req(a,'/field/task?id='+str(legacy));assert '旧草稿缺少单位归属' in body and '编辑草稿' in body
patch=(root/'github/sql/pending/M8-draft-org-repair.sql').read_text(encoding='utf8');first=sql(patch);second=sql(patch);assert first.splitlines()[0]=='1' and second.splitlines()[0]=='0'
assert sql('SELECT org_id FROM field_task WHERE id='+str(legacy))=='1'
# 在途分区仍允许现场采集/创建个体（先用正常点替换越界点）。
req(a,'/field/point/save',dict(csrf=at,taskId=t,name='A01',sortNo=1,pointType='WALK',longitude=115.501,latitude=40.519,requiredFlag=0,arrivalRadius=50,minPhotos=0,instructions='正常点'))
def task():return json.loads(req(a,'/field/api/task?id='+str(t)))['data']['task']
for client,csrf,action in [(a,at,'publish'),(a,at,'assign'),(w,wt,'accept'),(w,wt,'start')]:req(client,'/field/task/action',dict(csrf=csrf,id=t,action=action,version=task()['version'],executorId=5))
sql("UPDATE work_area SET status='DISABLED' WHERE id=1")
try:
 od=dict(csrf=wt,taskId=t,tentativeName='鸿雁',speciesId=9,observedAt='2026-12-05T08:00',quantity=1,habitat='林地',description='父区域停用后采集',longitude=115.501,latitude=40.519,coordinateSystem='WGS84',locationSource='MANUAL',individualMode='NEW',individualName='分区现场个体')
 body=req(w,'/field/observation/save',od);oid=int(re.search('data-upload-observation="([0-9]+)"',body).group(1));req(w,'/field/observation/submit',dict(csrf=wt,id=oid));req(w,'/field/task/action',dict(csrf=wt,id=t,action='submit',version=task()['version'],reason='父区停用在途继续'));req(a,'/field/task/action',dict(csrf=at,id=t,action='pass',version=task()['version'],reason='人工核对通过'));assert task()['status']=='COMPLETED'
finally:sql("UPDATE work_area SET status='ACTIVE' WHERE id=1")
result=dict(checks=checks,httpChecks=len(checks),zoneId=zone,completedTask=t,legacyDraft=legacy,repairCounts=[1,0],parentStatusRestored=True)
(out/'zone-regression.json').write_text(json.dumps(result,ensure_ascii=False,indent=2),encoding='utf8');print('Zone checks:',len(checks))
