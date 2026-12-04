const {chromium}=require(process.env.PLAYWRIGHT_MODULE||'playwright');
const fs=require('fs'),path=require('path'),assert=require('assert');
const project=path.resolve(__dirname,'../..'),root=path.dirname(project),out=__dirname;
const base='http://127.0.0.1:18094/senzhi';
assert(fs.existsSync(path.join(project,'pom.xml')),'项目根路径不正确，禁止启动浏览器');
assert(fs.existsSync(path.join(root,'.tools/m8-1204-http.json')),'先完成HTTP夹具验收');
(async()=>{
 const context=await chromium.launchPersistentContext(path.join(root,'.tools/m8-1204-browser'),{channel:'msedge',headless:true,downloadsPath:path.join(root,'.tools/tmp'),viewport:{width:1280,height:900}});
 try{
  await context.request.post(base+'/login',{form:{account:'worker01',password:process.env.M8_TEST_PASSWORD||'123456'}});
  const page=await context.newPage(),results=[];
  const prior=JSON.parse(fs.readFileSync(path.join(root,'.tools/m8-1204-http.json'),'utf8').replace(/^\uFEFF/,''));
  for(const width of [1280,390,360]){
   await page.setViewportSize({width,height:900});
   for(const route of ['/field/tasks','/field/observations','/field/observation/edit','/field/task?id='+prior.taskId]){
    const response=await page.goto(base+route,{waitUntil:'networkidle'});assert.equal(response.status(),200);
    const size=await page.evaluate(()=>({width:innerWidth,scroll:document.documentElement.scrollWidth,offenders:[...document.querySelectorAll('body *')].filter(e=>e.getBoundingClientRect().right>innerWidth+2&&e.getBoundingClientRect().width>0).slice(0,8).map(e=>e.tagName+'.'+e.className)}));
    results.push({width,route,...size});
    if(route==='/field/observation/edit'&&width!==1280)await page.screenshot({path:path.join(out,'observation-'+width+'.png'),fullPage:true});
   }
  }
  await page.goto(base+'/field/observations');await page.locator('input[name=keyword]').fill('M8_NO_MATCH_1204');await page.getByRole('button',{name:'筛选',exact:true}).click();await page.waitForLoadState('networkidle');assert(await page.getByText('暂无观察',{exact:true}).isVisible());
  await page.goto(base+'/field/task?id='+prior.taskId);assert.equal(await page.getByRole('button',{name:'批准此点例外',exact:true}).count(),0);
  fs.writeFileSync(path.join(out,'web-layout-result.json'),JSON.stringify({results,keywordEmptyState:true,unauthorizedApproveHidden:true},null,2));
  const bad=results.filter(x=>x.scroll>x.width);assert.deepEqual(bad,[],'横向溢出，见web-layout-result.json');console.log('12页面宽度检查与筛选/按钮显隐通过');
 }finally{await context.close();}
})().catch(e=>{console.error(e);process.exitCode=1;});
