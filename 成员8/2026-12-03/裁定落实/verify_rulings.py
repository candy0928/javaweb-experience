"""明确限定本机隔离库；不对统一库执行停用/造数据。先运行verify_http.py。"""
from pathlib import Path
import os,json,subprocess,urllib.request as u,urllib.parse as p,urllib.error,http.cookiejar,re,uuid
root=Path(__file__).resolve().parents[4]; repository=root/'github'; cli=root/'.tools/mariadb-11.4.5-winx64/bin/mariadb.exe';base=os.environ.get('M8_TEST_URL','http://127.0.0.1:18091/senzhi');checks=[]
port=os.environ.get('M8_RULE_DB_PORT','33318');database=os.environ.get('M8_RULE_DB_NAME','m8_1203_delivery');password=os.environ.get('M8_RULE_DB_PASSWORD','m8-local-test-only')
assert (port,database) in [('33318','m8_1203_delivery'),('3307','senzhi')], '只允许本次独立测试实例' 
if port=='3307':cli=root/'.tools/mysql-8.4.13-winx64/bin/mysql.exe'
prior=json.loads((root/'.tools/m8-ruling-http.json').read_text(encoding='utf-8'));tid=prior['taskId'];own=prior['individualId']
def sql(s):
 r=subprocess.run([str(cli),'--host=127.0.0.1','--port='+port,'--user=root','--password='+password,'--batch','--skip-column-names','--default-character-set=utf8mb4',database],input=s.encode(),capture_output=True);assert r.returncode==0,r.stderr;return r.stdout.decode().strip()
def req(o,path,data=None,status=200):
 try:r=o.open(base+path,None if data is None else p.urlencode(data,doseq=True).encode());body=r.read().decode();code=r.status
 except urllib.error.HTTPError as e:code=e.code;body=e.read().decode()
 assert code==status,(path,code,body[:500]);checks.append([path.split('?')[0],code]);return body
def login(name):
 o=u.build_opener(u.HTTPCookieProcessor(http.cookiejar.CookieJar()));req(o,'/login',dict(account=name,password='123456'));token=re.search('name="csrf" value="([^"]+)"',req(o,'/field/observation/edit')).group(1);return o,token
w,wt=login('worker01');a,at=login('orgmgrA')
nonce=uuid.uuid4().hex[:10]
foreign=int(sql("INSERT INTO individual(individual_code,individual_name,species_id,org_id,create_by) VALUES('M8-OTHER-"+nonce+"','别单位测试',9,2,7); SELECT LAST_INSERT_ID();"))
peer=int(sql("INSERT INTO individual(individual_code,individual_name,species_id,org_id,create_by) VALUES('M8-PEER-"+nonce+"','本单位他人测试',9,1,6); SELECT LAST_INSERT_ID();"))
def candidates(task=None):return json.loads(req(w,'/field/api/individuals?speciesId=9'+('' if task is None else '&taskId='+str(task))))['data']['list']
assert peer not in [x['id'] for x in candidates()] and foreign not in [x['id'] for x in candidates()]
assert peer in [x['id'] for x in candidates(tid)] and foreign not in [x['id'] for x in candidates(tid)]
od=dict(csrf=wt,tentativeName='停用区域观察',speciesId=9,observedAt='2026-12-03T08:00',quantity=1,habitat='林地',description='隔离库验收',longitude=115.501,latitude=40.519,coordinateSystem='WGS84',locationSource='MANUAL',individualMode='EXISTING')
req(w,'/field/observation/save',dict(od,individualId=peer),409)
req(w,'/field/observation/save',dict(od,taskId=tid,individualId=foreign),409)
draft=dict(csrf=at,name='停用发布测试',projectId=1,workAreaId=1,speciesId=9,execType='GROUND',priority='NORMAL',objective='规则验收',requirements='验证停用',startTime='2026-12-03T08:00',endTime='2026-12-04T18:00',maxAccuracy=50,minAudio=0)
body=req(a,'/field/task/save',draft);pending=int(re.search(r'data-map-task="(\d+)"',body).group(1))
previous=sql('SELECT status FROM work_area WHERE id=1');assert previous=='ACTIVE'
try:
 sql("UPDATE work_area SET status='DISABLED' WHERE id=1")
 req(a,'/field/task/save',draft,409)
 req(a,'/field/task/action',dict(csrf=at,id=pending,action='publish',version=0),409)
 req(a,'/field/point/save',dict(csrf=at,taskId=pending,name='禁止新增',sortNo=1,pointType='WALK',longitude=115.501,latitude=40.519,arrivalRadius=50,requiredFlag=0,minPhotos=0,instructions='禁止'),409)
 req(a,'/field/line/save',dict(csrf=at,taskId=pending,name='禁止新增',coordinatesJson='[[115.501,40.519],[115.502,40.520]]'),409)
 # 停用仍允许已有任务采集和现场创建，保留可信所属区域。
 body=req(w,'/field/observation/save',dict(od,taskId=tid,individualMode='NEW',individualName='停用后现场建档'))
 oid=int(re.search(r'data-upload-observation="(\d+)"',body).group(1))
 assert sql('SELECT work_area_id FROM observation WHERE id='+str(oid))=='1'
 req(w,'/field/observation/submit',dict(csrf=wt,id=oid))
 req(w,'/field/observation/save',dict(od,taskId=tid,individualMode='NONE',longitude=117),422)
 body=req(w,'/field/observation/save',dict(od,taskId=tid,individualMode='NONE',longitude=117,exceptionReason='越界绕行，请人工确认'))
 outside=int(re.search(r'data-upload-observation="(\d+)"',body).group(1));req(w,'/field/observation/submit',dict(csrf=wt,id=outside))
 def task():return json.loads(req(a,'/field/api/task?id='+str(tid)))['data']['task']
 req(w,'/field/task/action',dict(csrf=wt,id=tid,action='submit',version=task()['version'],reason='停用期间采集已完成，越界说明待人工确认'))
 req(a,'/field/task/action',dict(csrf=at,id=tid,action='pass',version=task()['version'],reason='人工核对越界说明与原始附件，同意通过'))
 assert task()['status']=='COMPLETED'
 req(w,'/field/tasks');req(a,'/field/tasks/export');req(a,'/field/task/export?id='+str(tid))
finally:sql("UPDATE work_area SET status='ACTIVE' WHERE id=1")
print(json.dumps(dict(checks=len(checks),requests=checks,taskId=tid,status='COMPLETED',areaRestored=True),ensure_ascii=False,indent=2))
