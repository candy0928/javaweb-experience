from pathlib import Path
import argparse,json,os,getpass,requests,hashlib,re,html,sys
sys.stdout.reconfigure(encoding='utf-8')
p=argparse.ArgumentParser();p.add_argument('--base-url',required=True);p.add_argument('--account',required=True);p.add_argument('--media-root',required=True);p.add_argument('--species-map');p.add_argument('--result',required=True);p.add_argument('--confirm-upload',action='store_true');a=p.parse_args()
if not a.confirm_upload:raise SystemExit('Supply --confirm-upload only after verifying destination and species mapping.')
root=Path(a.media_root).resolve();sources=json.loads((root/'image-sources.json').read_text('utf-8'));mapping={}
base=a.base_url.rstrip('/');resultPath=Path(a.result);results=[]
if resultPath.exists():
 old=json.loads(resultPath.read_text('utf-8'));assert old['base_url']==base and old['account']==a.account,'Result belongs to a different environment';results=old['files']
password=os.environ.get('SENZHI_UPLOAD_PASSWORD') or getpass.getpass(a.account+' login password (hidden): ')
s=requests.Session();s.trust_env=False;s.get(base+'/login',timeout=15);r=s.post(base+'/login',data={'account':a.account,'password':password},allow_redirects=False,timeout=20)
assert r.status_code in [302,303] and '/login' not in r.headers.get('Location',''),'Login failed; no retries'
r=s.get(base+'/identify/file/list',timeout=20);r.raise_for_status();token=re.search(r'id="m2Csrf"\s+value="([^"]+)"',r.text);assert token,'CSRF page missing';token=html.unescape(token.group(1))
# The API returns only the authenticated account's active files. Check all names before any upload.
for page in range(1,1001):
 r=s.get(base+'/api/species/list',params={'pageNum':page,'pageSize':100},timeout=30);r.raise_for_status();v=r.json();assert v['code']==0;d=v['data']
 for row in d['list']:
  key=row['nameLatin'];assert key not in mapping,'Duplicate scientific name';mapping[key]=(row['id'],row['nameCn'])
 if page*100>=d['total']:break
inventory=[]
for page in range(1,1001):
 r=s.get(base+'/api/file/list',params={'pageNum':page,'pageSize':100},timeout=30);r.raise_for_status();v=r.json();assert v['code']==0;d=v['data'];inventory.extend(d['list'])
 if page*100>=d['total']:break
reuse={}
for item in sources:
 assert item.get('business_status')=='UNIDENTIFIED' or item['scientific_name'] in mapping,'Target species missing'
 candidates=[f for f in inventory if f['originalName']==item['filename']]
 if len(candidates)>1:raise SystemExit('Ambiguous same-name records: '+item['filename']+'; stop without uploading. Ask owner to confirm canonical ID.')
 if candidates:
  f=candidates[0];assert f['mediaType']=='IMAGE','Existing media mismatch'
  r=s.get(base+'/api/file/'+str(f['fileId'])+'/content',timeout=60)
  assert r.status_code==200 and hashlib.sha256(r.content).hexdigest()==item['sha256'],'Same-name SHA mismatch; stop without upload/delete'
  reuse[item['filename']]=f

for item in sources:
 sid,cn=(None,'待鉴定') if item.get('business_status')=='UNIDENTIFIED' else mapping[item['scientific_name']];path=root/'images'/item['filename'];data=path.read_bytes();sha=hashlib.sha256(data).hexdigest();assert sha==item['sha256']
 existing=next((x for x in results if x['sha256']==sha),None)
 if existing:
  content=s.get(base+'/api/file/'+str(existing['file_id'])+'/content',timeout=45)
  assert content.status_code==200 and hashlib.sha256(content.content).hexdigest()==sha,'Saved IDs are stale; stop and use a fresh result path after checking environment.'
  print('REUSED_VERIFIED',existing['file_id'],cn,flush=True);continue
 if item['filename'] in reuse:payload={'data':reuse[item['filename']]}
 else:
  with path.open('rb') as f:r=s.post(base+'/api/file/upload',headers={'X-CSRF-Token':token},files={'file':(path.name,f,item['mime'])},timeout=90)
  assert r.status_code==200,r.status_code;payload=r.json();assert payload['code']==0
 v=payload['data'];fileId=v['fileId'];assert v['mediaType']=='IMAGE'
 content=s.get(base+'/api/file/'+str(fileId)+'/content',timeout=60);assert content.status_code==200 and hashlib.sha256(content.content).hexdigest()==sha,'Uploaded file read verification failed'
 row={k:v for k,v in item.items() if k!='metadata'};row.update({'species_id':sid,'name_cn':cn,'file_id':fileId,'media_type':'IMAGE','upload_account':a.account,'read_http_status':content.status_code,'read_sha256_matches':True,'api_file_type':v['fileType'],'api_file_size':v['fileSize'],'base_url':base});results.append(row)
 resultPath.parent.mkdir(parents=True,exist_ok=True);resultPath.write_text(json.dumps({'base_url':base,'account':a.account,'files':results},ensure_ascii=False,indent=2),encoding='utf-8')
 print('UPLOADED_VERIFIED',fileId,sid,cn,flush=True)
print('VERIFIED_IMAGE_COUNT',len(results),flush=True)

lines=['# 目标环境真实图片清单','目标应用：'+base+'；上传账号：'+a.account,'仅证明此URL下当前账号的有效记录及内容SHA；数据库实例由环境管理员确认。','|original_name|中文名|学名|species_id|file_id|media_type|SHA-256|上传账号|目标环境|验证|','|---|---|---|---|---|---|---|---|---|---|']
for f in results:lines.append('|'+ '|'.join(str(v) for v in [f['filename'],f['name_cn'],f['scientific_name'],f['species_id'],f['file_id'],'IMAGE',f['sha256'],a.account,base,'内容HTTP200、SHA一致'])+'|')
resultPath.with_suffix('.md').write_text('\n'.join(lines)+'\n','utf-8')
