"""仅用于已准备好的隔离验收库；不用于生产。端口/密码通过环境变量提供。"""
import io, wave
import urllib.request as u, urllib.parse as p, urllib.error, http.cookiejar, re, json, os, struct, zlib
base=os.environ.get('M8_TEST_URL','http://127.0.0.1:18091/senzhi');checks=[]
def request(o,path,data=None,status=200,raw=False):
 payload=data if isinstance(data,bytes) else None if data is None else p.urlencode(data,doseq=True).encode()
 try:
  r=o.open(u.Request(base+path,data=payload,headers={"Content-Type":"application/octet-stream"} if isinstance(data,bytes) else {}));body=r.read();code=r.status
 except urllib.error.HTTPError as e: code=e.code;body=e.read()
 assert code==status,(path,code,body[:900]);checks.append({'path':path.split('?')[0],'status':code});return body if raw else body.decode('utf-8')
def client(name):
 o=u.build_opener(u.HTTPCookieProcessor(http.cookiejar.CookieJar()));request(o,'/login',{'account':name,'password':os.environ.get('M8_TEST_PASSWORD','123456')});return o
def token(o):return re.search('name="csrf" value="([^"]+)"',request(o,'/field/observation/edit')).group(1)
a=client('orgmgrA');w=client('worker01');b=client('orgmgrB');admin=client('admin01');superadmin=client('superadmin');other=client('user02')
at=token(a);wt=token(w);ot=token(other)
body=request(a,'/field/task/save',dict(csrf=at,name='12.3真实接口联调',projectId=1,workAreaId=1,speciesId=9,execType='GROUND',priority='NORMAL',objective='鸿雁个体与附件',requirements='核验关联事务',startTime='2026-12-03T08:00',endTime='2026-12-04T18:00',maxAccuracy=50,minAudio=0))
tid=int(re.search(r'data-map-task="(\d+)"',body).group(1))
request(a,'/field/point/save',dict(csrf=at,taskId=tid,name='观察点',sortNo=1,pointType='WALK',longitude=115.501,latitude=40.519,arrivalRadius=50,requiredFlag=0,minPhotos=0,instructions='现场观察'))
def task():return json.loads(request(a,'/field/api/task?id='+str(tid)))['data']['task']
for who,csrf,action in [(a,at,'publish'),(a,at,'assign'),(w,wt,'accept'),(w,wt,'start')]:request(who,'/field/task/action',dict(csrf=csrf,id=tid,action=action,version=task()['version'],executorId=5))
od=dict(csrf=wt,taskId=tid,tentativeName='鸿雁',speciesId=9,observedAt='2026-12-03T08:00',quantity=1,habitat='林地',description='合成验收数据',longitude=115.501,latitude=40.519,coordinateSystem='WGS84',locationSource='MANUAL',individualMode='NEW',individualName='12.3验收个体',individualFeatures='测试档案')
body=request(w,'/field/observation/save',od);oid=int(re.search(r'data-upload-observation="(\d+)"',body).group(1))
items=json.loads(request(w,'/field/api/individuals?speciesId=9'))['data']['list'];individual=next(x for x in items if x['individualName']=='12.3验收个体');assert individual['individualCode'].startswith('ORG-BJFU-LX-IND-')
# 保存失败发生在创建个体之后，SQL验证观察和个体均未遗留。
request(w,'/field/observation/save',dict(od,individualName='M8_ROLLBACK_SENTINEL',fileIds='999999999'),status=404)
# 不可信orgId不能使个人观察获得现场创建权限。
personal=dict(od);personal.pop('taskId');request(w,'/field/observation/save',dict(personal,orgId=1),status=422)
personal.update(individualMode='EXISTING',individualId=individual['id']);body=request(w,'/field/observation/save',personal);personal_id=int(re.search(r'data-upload-observation="(\d+)"',body).group(1))
request(w,'/field/observation/save',dict(personal,speciesId=10),status=422)
request(other,'/field/observation/save',dict(personal,csrf=ot),status=409)
# 自制1x1 PNG，仅为测试媒体，绝不声称真实野外样本。
def chunk(kind,data):return struct.pack('>I',len(data))+kind+data+struct.pack('>I',zlib.crc32(kind+data)&0xffffffff)
png=b'\x89PNG\r\n\x1a\n'+chunk(b'IHDR',struct.pack('>IIBBBBB',1,1,8,2,0,0,0))+chunk(b'IDAT',zlib.compress(b'\0\xff\0\0'))+chunk(b'IEND',b'')
fid=json.loads(request(w,'/field/api/observation/media?'+p.urlencode(dict(id=oid,filename='test.png',mediaType='IMAGE',csrf=wt)),png))['data']
assert 'class="field-media"' not in request(w,'/field/observation/edit?taskId='+str(tid))
path='/api/file/biz/OBSERVATION/'+str(oid)+'/content?fileId='+str(fid)
for who in [w,a,admin,superadmin]:assert request(who,path,raw=True)==png
for who in [b,other]:request(who,path,status=404)
request(u.build_opener(),path,status=401)
request(w,'/api/file/biz/OBSERVATION/'+str(personal_id)+'/content?fileId='+str(fid),status=404)
# 公共批量结构、csrf拒绝和部分成功
request(w,'/api/field/observation/batchDelete',{'ids[]':[personal_id]},status=403)
result=json.loads(request(w,'/api/field/observation/batchDelete',{'csrf':wt,'ids[]':[personal_id,oid]}))['data'];assert result['successCount']==1 and len(result['failList'])==1
# 音频走同一受控通道；解绑后管理员也不能再读，但本人原文件保留。
stream=io.BytesIO()
with wave.open(stream,'wb') as wav:
 wav.setnchannels(1);wav.setsampwidth(2);wav.setframerate(8000);wav.writeframes(b'\0\0'*800)
audio=stream.getvalue()
audio_id=json.loads(request(w,'/field/api/observation/media?'+p.urlencode(dict(id=oid,filename='test.wav',mediaType='AUDIO',csrf=wt)),audio))['data']
audio_path='/api/file/biz/OBSERVATION/'+str(oid)+'/content?fileId='+str(audio_id)
assert request(a,audio_path,raw=True)==audio
request(a,'/field/observation/unbind',dict(id=oid,fileId=audio_id,csrf=at),status=403)
request(w,'/field/observation/unbind',dict(id=oid,fileId=audio_id,csrf=wt))
request(a,audio_path,status=404)
assert request(w,'/api/file/'+str(audio_id)+'/content',raw=True)==audio
request(w,'/field/observation/submit',dict(id=oid,csrf=wt))
request(w,'/field/observation/unbind',dict(id=oid,fileId=fid,csrf=wt),status=409)
request(w,'/field/observations');request(a,'/field/tasks')
print(json.dumps(dict(taskId=tid,observationId=oid,personalObservationId=personal_id,individualId=individual['id'],fileId=fid,unboundAudioId=audio_id,httpChecks=len(checks),checks=checks),ensure_ascii=False,indent=2))
