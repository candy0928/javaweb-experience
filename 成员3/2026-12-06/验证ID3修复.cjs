// 在仓库根目录运行。需Node、Playwright和Edge；PLAYWRIGHT_MODULE可指定已有模块目录。
// 不连接数据库；与原交付提交1764392比较，验证6份只加标签、其他24份未变。
const fs=require('node:fs'),path=require('node:path'),crypto=require('node:crypto'),assert=require('node:assert/strict'),{spawnSync}=require('node:child_process');
const {chromium}=require(process.env.PLAYWRIGHT_MODULE||'playwright');
const dir=path.resolve('成员3/2026-12-05/音频素材'),patches=require('./六份音频ID3修复记录.json');
const rows=JSON.parse(fs.readFileSync(path.join(dir,'素材清单.json'),'utf8'));
const sha=b=>crypto.createHash('sha256').update(b).digest('hex');
const size=b=>{assert.ok([...b].every(v=>v<128));return b[0]*2097152+b[1]*16384+b[2]*128+b[3];};
(async()=>{const originals=path.resolve('target/id3-originals');fs.mkdirSync(originals,{recursive:true});
 const pairs=[];assert.equal(rows.length,30);
 for(const r of rows){const current=fs.readFileSync(path.join(dir,'音频',r.file_name));assert.equal(sha(current),r.sha256);assert.equal(current.length,r.bytes);assert.ok(current.length<=10485760);assert.equal(current.subarray(0,3).toString(),'ID3');
  const old=spawnSync('git',['show','1764392:成员3/2026-12-05/音频素材/音频/'+r.file_name],{maxBuffer:12*1024*1024});assert.equal(old.status,0);
  const p=patches.find(p=>p.file_name===r.file_name);if(!p){assert.ok(old.stdout.equals(current));continue;}
  assert.equal(sha(old.stdout),p.old_sha256);assert.equal(sha(current),p.new_sha256);assert.equal(current[3],4);const end=10+size(current.subarray(6,10));assert.equal(end,p.added_tag_bytes);assert.ok(current.subarray(end).equals(old.stdout));
  const frames={};let i=10;while(i<end){const id=current.subarray(i,i+4).toString(),length=size(current.subarray(i+4,i+8));assert.match(id,/^[A-Z0-9]{4}$/);assert.ok(length>0&&i+10+length<=end);const payload=current.subarray(i+10,i+10+length);frames[id]=id.startsWith('T')?(assert.equal(payload[0],3),payload.subarray(1).toString('utf8')):payload.toString('latin1');i+=10+length;}
  assert.equal(i,end);assert.equal(frames.TPE1,r.author);assert.equal(frames.TIT2,r.file_name.replace(/\.mp3$/,''));assert.equal(frames.WCOP,r.licenseUrl);assert.equal(frames.WOAS,r.source);
  fs.writeFileSync(path.join(originals,r.file_name),old.stdout);pairs.push({name:r.file_name,before:old.stdout,after:current});
 }
 assert.equal(pairs.length,6);assert.equal(rows.filter(r=>r.business_status==='UNIDENTIFIED'&&!r.cn&&!r.latin&&r.speciesId===null).length,4);
 const browser=await chromium.launch({channel:'msedge',headless:true}),results=[];
 try {const page=await browser.newPage();await page.route('http://localhost/id3-verify',r=>r.fulfill({contentType:'text/html',body:'<!doctype html><title>local audio verification</title>'}));await page.goto('http://localhost/id3-verify');
  async function decode(bytes){return page.evaluate(async b64=>{const ctx=new OfflineAudioContext(1,1,48000),bytes=Uint8Array.from(atob(b64),c=>c.charCodeAt(0)),audio=await ctx.decodeAudioData(bytes.buffer),hashes=[];for(let c=0;c<audio.numberOfChannels;c++){const data=audio.getChannelData(c);hashes.push(Array.from(new Uint8Array(await crypto.subtle.digest('SHA-256',data.buffer))).map(v=>v.toString(16).padStart(2,'0')).join(''));}return {duration:audio.duration,channels:audio.numberOfChannels,sampleRate:audio.sampleRate,length:audio.length,pcm_sha256:hashes};},bytes.toString('base64'));}
  for(const pair of pairs){const before=await decode(pair.before),after=await decode(pair.after);assert.deepEqual(after,before,'解码PCM有变化 '+pair.name);results.push({file_name:pair.name,...after,tag_only:true,payload_bytes_identical:true,pcm_identical:true});console.log('PASS',pair.name,'payload+decoded PCM identical');}
 } finally {await browser.close();}
 fs.writeFileSync(path.resolve('成员3/2026-12-06/浏览器PCM一致性验证.json'),JSON.stringify(results,null,2)+'\n');
 console.log('PASS: 30份清单SHA与大小、30份ID3头、6份标签帧和有效载荷、6份解码PCM、其余24份未变、4份待鉴定空物种字段。');
})().catch(e=>{console.error(e);process.exitCode=1;});
