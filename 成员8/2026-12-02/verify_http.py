"""Run against an isolated prepared database only. Uses existing superadmin/user01 accounts."""
import urllib.request as u, urllib.parse as p, urllib.error, http.cookiejar, re, json, os
base=os.environ.get('M8_TEST_URL','http://127.0.0.1:18090/senzhi')
def client(account):
 o=u.build_opener(u.HTTPCookieProcessor(http.cookiejar.CookieJar()))
 o.open(base+'/login',p.urlencode({'account':account,'password':os.environ.get('M8_TEST_PASSWORD','123456')}).encode()).read()
 return o
def request(o,path,data=None,status=200):
 try:
  r=o.open(base+path,None if data is None else p.urlencode(data,doseq=True).encode());body=r.read().decode();code=r.status
 except urllib.error.HTTPError as e: code=e.code;body=e.read().decode()
 assert code==status,(path,code,body[:800]);return body
admin=client('superadmin');worker=client('user01');other=client('admin01')
edit=request(admin,'/field/task/edit');csrf=re.search('name="csrf" value="([^"]+)"',edit).group(1)
assert '鸿雁' in edit
assert 'sz-workbench' in request(admin,'/field/task')
data=dict(csrf=csrf,name='12月2日任务分派验收',projectId=1,workAreaId=1,speciesId=9,execType='GROUND',priority='NORMAL',objective='鸿雁观察计数',requirements='完成现场观察记录',startTime='2026-12-02T08:00',endTime='2026-12-03T18:00',maxAccuracy=50,minAudio=0)
body=request(admin,'/field/task/save',data)
tid=int(re.search(r'data-map-task="(\d+)"',body).group(1))
assert 'sz-workbench' in body
request(admin,'/field/point/save',dict(csrf=csrf,taskId=tid,name='松山观察点',sortNo=1,pointType='WALK',longitude=115.501,latitude=40.519,arrivalRadius=50,requiredFlag=0,minPhotos=0,instructions='实地观察'))
def task(o=admin):return json.loads(request(o,'/field/api/task?id='+str(tid)))['data']['task']
def action(o,name,token=csrf,expected=200,**extra):
 return request(o,'/field/task/action',dict(csrf=token,id=tid,action=name,version=task()['version'],**extra),expected)
action(admin,'publish');assert task()['status']=='UNASSIGNED'
action(admin,'assign',executorId=2,expected=422);assert task()['status']=='UNASSIGNED'
action(admin,'assign',executorId=3);assert task()['status']=='PUBLISHED'
assert task()['speciesId']==9
request(other,'/field/task?id='+str(tid),status=403)
wedit=request(worker,'/field/task?id='+str(tid));wcsrf=re.search('name="csrf" value="([^"]+)"',wedit).group(1)
assert '接收任务' in wedit and '<button>分派</button>' not in wedit
action(worker,'accept',wcsrf);assert task()['status']=='STARTED'
action(worker,'start',wcsrf);assert task()['status']=='EXECUTING'
obs=request(worker,'/field/observation/edit?taskId='+str(tid));assert '鸿雁' in obs and 'sz-workbench' in obs
od=dict(csrf=wcsrf,taskId=tid,tentativeName='鸿雁',speciesId=9,observedAt='2026-12-02T08:00',quantity=2,habitat='林地',description='课堂构造观察',longitude=115.501,latitude=40.519,coordinateSystem='WGS84',locationSource='MANUAL')
request(worker,'/field/observation/save',dict(od,speciesId=999999),status=422)
body=request(worker,'/field/observation/save',od)
oid=int(re.search(r'data-upload-observation="(\d+)"',body).group(1))
request(other,'/field/observation/edit?id='+str(oid),status=403)
request(worker,'/field/observation/submit',dict(csrf=wcsrf,id=oid))
action(worker,'submit',wcsrf,expected=409,reason='媒体关联未就绪应拒绝验收')
request(admin,'/field/task/action',dict(id=tid,action='cancel',version=task()['version']),status=403)
print(json.dumps({'taskId':tid,'observationId':oid,'status':task()['status'],'speciesId':9,'httpChecks':'passed'},ensure_ascii=False))
