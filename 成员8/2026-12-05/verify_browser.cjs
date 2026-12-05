const {chromium}=require(process.env.PLAYWRIGHT_MODULE||'playwright');
const fs=require('fs'),path=require('path'),assert=require('assert');
const repo=path.resolve(__dirname,'../..'),root=path.dirname(repo),base='http://127.0.0.1:18096/senzhi';
assert(fs.existsSync(path.join(repo,'pom.xml')));assert(fs.existsSync(path.join(root,'.tools/m8-1205-http.json')));
(async()=>{
 const ctx=await chromium.launchPersistentContext(path.join(root,'.tools/m8-1205-browser'),{channel:'msedge',headless:true,downloadsPath:path.join(root,'.tools/tmp'),viewport:{width:1280,height:900},permissions:['geolocation'],geolocation:{longitude:115.501,latitude:40.519,accuracy:5}});
 const page=await ctx.newPage(),steps=[];let zone,tid;
 const login=async account=>{const r=await ctx.request.post(base+'/login',{form:{account,password:'123456'}});assert.equal(r.status(),200);};
 const go=async route=>{const r=await page.goto(base+route,{waitUntil:'networkidle'});assert.equal(r.status(),200);};
 const fill=async(form,values)=>{for(const [n,v]of Object.entries(values)){const e=form.locator('[name="'+n+'"]');if(await e.evaluate(e=>e.tagName)==='SELECT')await e.selectOption(String(v));else await e.fill(String(v));}};
 const submit=async(form,label)=>{await Promise.all([page.waitForNavigation({waitUntil:'networkidle'}),form.getByRole('button',{name:label,exact:true}).click()]);assert(!await page.getByText('操作未完成',{exact:true}).count());steps.push(label);};
 const action=async(label,values={})=>{const button=page.getByRole('button',{name:label,exact:true});assert(await button.isVisible(),'按钮不可见:'+label);const form=button.locator('xpath=ancestor::form');await fill(form,values);await submit(form,label);};
 try{
  await login('orgmgrA');
  const response=await ctx.request.post(base+'/api/area/zone/save',{data:{parentId:1,areaName:'12.5浏览器验收西区-'+Date.now(),boundaryType:'POLYGON',boundaryGeojson:JSON.stringify({type:'Polygon',coordinates:[[[115.495,40.514],[115.503,40.514],[115.503,40.522],[115.495,40.522],[115.495,40.514]]]})}});
  const created=await response.json();assert.equal(created.code,0,JSON.stringify(created));zone=created.data.id;
  await go('/field/task/edit');let f=page.locator('form[action$="/field/task/save"]');
  await fill(f,{name:'12.5分区网页全链路-'+Date.now(),projectId:1,workAreaId:zone,surveySiteId:1,execType:'GROUND',priority:'NORMAL',startTime:'2026-12-05T08:00',endTime:'2026-12-08T18:00',objective:'按分区边界采集',requirements:'必到点一张原图',maxAccuracy:50,minAudio:0});
  await submit(f,'保存草稿');tid=Number(new URL(page.url()).searchParams.get('id'));assert(tid>0);
  let data=(await(await ctx.request.get(base+'/field/api/task?id='+tid)).json()).data;assert.equal(data.task.orgId,1);assert.equal(data.task.workAreaId,zone);
  assert(await page.getByRole('button',{name:'发布待分派',exact:true}).isVisible());
  await page.screenshot({path:path.join(__dirname,'draft-buttons.png'),fullPage:true});
  f=page.locator('form[action$="/field/point/save"]');await f.locator('xpath=ancestor::details').evaluate(e=>e.open=true);
  await fill(f,{name:'A01',sortNo:1,pointType:'WALK',longitude:115.501,latitude:40.519,requiredFlag:1,arrivalRadius:50,minPhotos:1,instructions:'现场GPS到达并采集原图'});await submit(f,'保存计划点');
  await action('发布待分派');await action('分派',{executorId:5});
  await login('worker01');await go('/field/task?id='+tid);await action('接收任务');await action('开始执行');
  f=page.locator('form[action$="/field/check"]');await f.getByRole('button',{name:'获取GPS',exact:true}).click();await page.waitForFunction(()=>document.querySelector('form[action$="/field/check"] [name=locationSource]').value==='GPS');
  await submit(f,'提交到达核验');
  await page.getByRole('link',{name:'采集观察',exact:true}).click();await page.waitForLoadState('networkidle');f=page.locator('#observationForm');
  data=(await(await ctx.request.get(base+'/field/api/task?id='+tid)).json()).data;
  await fill(f,{tentativeName:'鸿雁',speciesId:9,individualMode:'NEW',individualName:'12.5分区现场个体',individualFeatures:'浏览器测试夹具',observedAt:'2026-12-05T08:00',quantity:1,habitat:'林地',description:'浏览器端完整操作验收',longitude:115.501,latitude:40.519,pointId:data.points[0].id});
  await submit(f,'保存到服务器');const oid=Number(new URL(page.url()).searchParams.get('id'));
  // 自制测试PNG；不宣称真实物种素材。上传仍经真实文件校验和事务。
  await page.locator('#mediaFile').setInputFiles({name:'m8-browser-fixture.png',mimeType:'image/png',buffer:Buffer.from('iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAIAAACQd1PeAAAADElEQVR4nGP4z8AAAAMBAQDJ/pLvAAAAAElFTkSuQmCC','base64')});
  await Promise.all([page.waitForNavigation({waitUntil:'networkidle'}),page.getByRole('button',{name:'上传选中文件',exact:true}).click()]);steps.push('真实图片上传');
  await action('提交观察');
  await go('/field/task?id='+tid);await action('提交验收',{reason:'必到点核验及原图已完成'});
  await login('orgmgrA');await go('/field/task?id='+tid);await action('验收通过',{reason:'核对分区、到达和原图，验收通过'});
  data=(await(await ctx.request.get(base+'/field/api/task?id='+tid)).json()).data;assert.equal(data.task.status,'COMPLETED');assert.equal(data.checks[0].result,'ARRIVED');assert.equal(data.observations[0].workAreaId,zone);assert(data.observations[0].individualId);
  const exportResult=await ctx.request.get(base+'/field/task/export?id='+tid);assert.equal(exportResult.status(),200);steps.push('成果CSV导出');
  const widths=[];for(const width of [1280,390,360]){await page.setViewportSize({width,height:900});await go('/field/task?id='+tid);const scroll=await page.evaluate(()=>document.documentElement.scrollWidth);assert(scroll<=width);widths.push({width,scroll});}
  await page.screenshot({path:path.join(__dirname,'completed-task-360.png'),fullPage:true});
  fs.writeFileSync(path.join(__dirname,'browser-workflow.json'),JSON.stringify({taskId:tid,zoneId:zone,observationId:oid,status:data.task.status,orgId:data.task.orgId,individualId:data.observations[0].individualId,gps:'Browser geolocation fixture, not field GPS',steps,widths},null,2));console.log(JSON.stringify({tid,zone,steps}));
 }finally{await ctx.close();}
})().catch(e=>{console.error(e);process.exitCode=1;});
