/* 成员8业务交互；不注册/覆盖公共ListUI，不写其他模块的localStorage。 */
(() => {
  'use strict';
  const $ = (s, root = document) => root.querySelector(s);
  const all = (s, root = document) => Array.from(root.querySelectorAll(s));
  const feedback = message => { const p = $('#feedback'); if (p) p.textContent = message; };
  const context = (document.querySelector('.m8-workbench-content') || document.body).dataset.context;
  async function request(url, options = {}) {
    const response = await fetch(url, { ...options, headers: { 'X-Requested-With': 'XMLHttpRequest', ...(options.headers || {}) } });
    const content = response.headers.get('content-type') || '';
    if (!content.includes('application/json')) throw new Error('登录已失效或服务暂不可用，请刷新页面；未提交内容仍保留。');
    const result = await response.json();
    if (!response.ok || result.code !== 0) throw new Error(result.message || '请求失败');
    return result.data;
  }
  all('form[method=post]').forEach(form => form.addEventListener('submit', () => {
    feedback('正在保存，请稍候…');
    all('button:not([type=button])', form).forEach(button => { button.disabled = true; });
  }));
  window.addEventListener('pageshow', () => all('form[method=post] button:not([type=button])').forEach(b => b.disabled = false));
  all('[data-page]').forEach(a => {
    const url = new URL(location.href); url.searchParams.set(a.dataset.pageParam || 'pageNum', a.dataset.page); a.href = url.href;
  });
  $('#pageSize')?.addEventListener('change', event => {
    const url = new URL(location.href); url.searchParams.set('pageNum', '1'); url.searchParams.set('pageSize', event.target.value); location.assign(url);
  });
  const exportLink = $('#exportList');
  if (exportLink) exportLink.href += location.search;
  const batch = $('[data-batch-url]');
  if (batch) {
    const boxes = all('input[name="ids[]"]', batch), selectAll = $('#selectAll'), button = $('#batchDelete');
    const update = () => {
      const count = boxes.filter(b => b.checked).length;
      $('#selectedCount').textContent = `已选 ${count} 条`; button.disabled = count === 0;
      selectAll.checked = boxes.length > 0 && count === boxes.length;
      selectAll.indeterminate = count > 0 && count < boxes.length;
    };
    selectAll.addEventListener('change', () => { boxes.forEach(b => b.checked = selectAll.checked); update(); });
    boxes.forEach(b => b.addEventListener('change', update));
    button.addEventListener('click', async () => {
      const ids = boxes.filter(b => b.checked).map(b => b.value);
      if (!confirm(`删除 ${ids.length} 条${batch.dataset.batchType || '任务'}？仅删除满足权限和关联规则的草稿/已取消任务；历史成果不会级联删除。`)) return;
      const body = new URLSearchParams(); body.set('csrf', batch.dataset.csrf); ids.forEach(id => body.append('ids[]', id));
      button.disabled = true; feedback('正在逐项校验并删除…');
      try {
        const result = await request(batch.dataset.batchUrl, { method: 'POST', body });
        sessionStorage.setItem('m8BatchResult', JSON.stringify({ user: (document.querySelector('.m8-workbench-content') || document.body).dataset.user, text: `删除 ${result.successCount} 条。${result.failList.map(f => `#${f.id}：${f.reason}`).join('；')}` }));
        location.reload(); // 服务端会把空页纠正到有效页；筛选保留。
      } catch (error) { feedback(error.message); update(); }
    });
    try {
      const result = JSON.parse(sessionStorage.getItem('m8BatchResult') || 'null');
      if (result && result.user === (document.querySelector('.m8-workbench-content') || document.body).dataset.user) feedback(result.text);
      sessionStorage.removeItem('m8BatchResult');
    } catch (_) { /* 浏览器可能禁用存储 */ }
    window.addEventListener('pageshow', () => { boxes.forEach(b => b.checked = false); update(); });
  }
  all('select[name=locationSource]').forEach(select => { select.value = select.dataset.savedSource || 'MANUAL'; });
  const beijingTime = date => new Date(date.getTime() + 8 * 3600000).toISOString().slice(0, 16);
  all('[data-gps]').forEach(button => button.addEventListener('click', () => {
    if (!navigator.geolocation) { feedback('当前环境不支持GPS，请使用支持定位的App/WebView并允许权限。'); return; }
    button.disabled = true; feedback('正在获取GPS，请允许定位权限…');
    navigator.geolocation.getCurrentPosition(position => {
      const form = button.closest('form'), c = position.coords;
      const values = { longitude: c.longitude.toFixed(6), latitude: c.latitude.toFixed(6), accuracy: c.accuracy.toFixed(2), locationSource: 'GPS', locatedAt: beijingTime(new Date(position.timestamp)) };
      for (const [name, value] of Object.entries(values)) if (form.elements[name]) form.elements[name].value = value;
      feedback(`GPS已获取：精度约 ${c.accuracy.toFixed(1)} 米。到达结果以服务端核验为准。`); button.disabled = false;
    }, error => { feedback(`定位失败：${error.message}。检查权限及HTTPS；手填或模拟坐标不会自动算作到达。`); button.disabled = false; }, { enableHighAccuracy: true, timeout: 15000, maximumAge: 0 });
  }));
  const obsForm = $('#observationForm');
  if (obsForm) {
    const key = `m8Observation:${(document.querySelector('.m8-workbench-content') || document.body).dataset.user}:${obsForm.dataset.draftKey}`;
    const fields = ['tentativeName','speciesId','observedAt','quantity','habitat','description','longitude','latitude','coordinateSystem','locationSource','pointId','flightId'];
    const safely = action => { try { action(); } catch (_) { feedback('浏览器本地存储不可用，请保留页面并恢复网络后提交。'); } };
    $('#saveOffline').addEventListener('click', () => safely(() => {
      const values = {}; fields.forEach(name => values[name] = obsForm.elements[name].value);
      sessionStorage.setItem(key, JSON.stringify({ saved: Date.now(), values })); feedback('草稿保存在本标签页，尚未上传。关闭标签页后会清除；附件需联网另行上传。');
    }));
    $('#restoreOffline').addEventListener('click', () => safely(() => {
      const draft = JSON.parse(sessionStorage.getItem(key) || 'null');
      if (!draft || Date.now() - draft.saved > 86400000) { sessionStorage.removeItem(key); feedback('无可恢复的24小时内草稿。'); return; }
      if (!confirm('恢复将覆盖当前表单中的未保存内容，继续？')) return;
      fields.forEach(name => { if (draft.values[name] !== undefined) obsForm.elements[name].value = draft.values[name]; });
      feedback('草稿已恢复，请核对采集时间及位置后手动提交。');
    }));
    $('#clearOffline').addEventListener('click', () => safely(() => { sessionStorage.removeItem(key); feedback('本地草稿已清除。'); }));
    obsForm.addEventListener('submit', e => { if (!navigator.onLine) { e.preventDefault(); all('button',obsForm).forEach(b => b.disabled=false); feedback('当前离线，请先保存本地草稿，联网后再提交。'); } });
  }
  const uploadSection = $('[data-upload-observation]');
  if (uploadSection) $('#uploadMedia').addEventListener('click', () => {
    const file = $('#cameraFile').files[0] || $('#mediaFile').files[0], message = $('#uploadMessage');
    if (!file) { message.textContent = '请先选择文件或拍照。'; return; }
    if (file.size <= 0 || file.size > 20*1024*1024) { message.textContent = '文件为空或超过20MB，请重新选择。'; return; }
    const type = file.type.startsWith('audio/') ? 'AUDIO' : 'IMAGE';
    const params = new URLSearchParams({id:uploadSection.dataset.uploadObservation,filename:file.name,mediaType:type});
    const xhr = new XMLHttpRequest(); xhr.open('POST', context+'/field/api/observation/media?'+params);
    xhr.setRequestHeader('X-CSRF-Token', uploadSection.dataset.csrf);xhr.setRequestHeader('X-Requested-With','XMLHttpRequest');
    xhr.setRequestHeader('Content-Type','application/octet-stream');xhr.timeout=120000;
    $('#uploadMedia').disabled=true;message.textContent='正在上传…';
    xhr.upload.onprogress=e=>{if(e.lengthComputable)$('#uploadProgress').value=e.loaded/e.total*100;};
    const failure=text=>{message.textContent=text+' 选中文件仍保留，可恢复网络后重试。';$('#uploadMedia').disabled=false;};
    xhr.onerror=()=>failure('网络错误。');xhr.ontimeout=()=>failure('上传超时。');
    xhr.onload=()=>{try{const result=JSON.parse(xhr.responseText);if(xhr.status>=200&&xhr.status<300&&result.code===0){message.textContent='上传成功，原件已关联观察记录。';location.reload();}else failure(result.message||'上传失败。');}catch(_){failure('服务异常或登录失效。');}};
    xhr.send(file);
  });
  const boundaryEditor = $('#boundaryEditor');
  if (boundaryEditor) {
    const input=$('textarea[name=boundaryJson]'), ns='http://www.w3.org/2000/svg';let vertices=[], bounds=[116.30,40.00,0.02,0.02], dragging=null, moved=false;
    try { const saved=JSON.parse(input.value||'[]');vertices=saved.length? saved.slice(0,-1):[]; } catch(_) { feedback('已有边界格式不合法，请重新绘制。'); }
    if(vertices.length){const xs=vertices.map(p=>p[0]),ys=vertices.map(p=>p[1]);bounds=[Math.min(...xs),Math.min(...ys),Math.max(.001,Math.max(...xs)-Math.min(...xs)),Math.max(.001,Math.max(...ys)-Math.min(...ys))];}
    const project=p=>[40+(p[0]-bounds[0])/bounds[2]*720,410-(p[1]-bounds[1])/bounds[3]*370];
    const position=e=>{const p=boundaryEditor.createSVGPoint();p.x=e.clientX;p.y=e.clientY;const a=p.matrixTransform(boundaryEditor.getScreenCTM().inverse());return [Number((bounds[0]+(a.x-40)/720*bounds[2]).toFixed(6)),Number((bounds[1]+(410-a.y)/370*bounds[3]).toFixed(6))];};
    function render(){
      boundaryEditor.replaceChildren();if(vertices.length){const poly=document.createElementNS(ns,'polygon');poly.setAttribute('points',vertices.map(p=>project(p).join(',')).join(' '));boundaryEditor.appendChild(poly);}
      vertices.forEach((p,i)=>{const [x,y]=project(p),n=document.createElementNS(ns,'circle');n.setAttribute('cx',x);n.setAttribute('cy',y);n.setAttribute('r',7);n.setAttribute('data-vertex',i);boundaryEditor.appendChild(n);});
      input.setCustomValidity(vertices.length>0&&vertices.length<3?'请至少绘制三个顶点':'');
      input.value=vertices.length>=3?JSON.stringify([...vertices,vertices[0]]):'';
      $('#editorMessage').textContent=`当前 ${vertices.length} 个顶点。至少3点才能保存边界；自交和越界由服务器拒绝。`;
    }
    boundaryEditor.addEventListener('pointerdown',e=>{if(e.target.hasAttribute('data-vertex')){dragging=Number(e.target.getAttribute('data-vertex'));moved=false;boundaryEditor.setPointerCapture(e.pointerId);}});
    boundaryEditor.addEventListener('pointermove',e=>{if(dragging===null)return;moved=true;vertices[dragging]=position(e);render();});
    boundaryEditor.addEventListener('pointerup',()=>{dragging=null;});boundaryEditor.addEventListener('pointercancel',()=>{dragging=null;});
    boundaryEditor.addEventListener('click',e=>{if(moved){moved=false;return;}if(e.target.hasAttribute('data-vertex'))return;vertices.push(position(e));render();});
    $('#undoVertex').addEventListener('click',()=>{vertices.pop();render();});
    $('#clearBoundary').addEventListener('click',()=>{if(confirm('清空当前未保存范围并重画？')){vertices=[];render();}});
    $('#centerEditor').addEventListener('click',()=>{const lon=Number($('#editorLon').value),lat=Number($('#editorLat').value);if(!Number.isFinite(lon)||!Number.isFinite(lat)||Math.abs(lon)>179.99||Math.abs(lat)>89.99){feedback('中心坐标无效。');return;}bounds=[lon-.01,lat-.01,.02,.02];render();});
    input.addEventListener('change',()=>{try{const p=JSON.parse(input.value||'[]');if(!Array.isArray(p)||p.some(v=>!Array.isArray(v)||v.length!==2||v.some(x=>!Number.isFinite(x))))throw Error();vertices=p.length?p.slice(0,-1):[];render();}catch(_){feedback('边界数组格式不合法。');}});
    if(vertices.length)render();
  }
  const mapSection = $('[data-map-task]');
  if (mapSection) drawMap(mapSection).catch(error => { $('#mapInfo').textContent = error.message; });
  async function drawMap(section) {
    const d = await request(`${context}/field/api/task?id=${encodeURIComponent(section.dataset.mapTask)}`);
    const svg = $('#fieldMap'), info = $('#mapInfo'), ns = 'http://www.w3.org/2000/svg';
    const boundary = d.task.boundaryJson ? JSON.parse(d.task.boundaryJson) : [];
    const areaBoundary = d.areaBoundary ? JSON.parse(d.areaBoundary) : [];
    const lines = d.lines.map(l => ({ ...l, points: JSON.parse(l.coordinatesJson) }));
    const points = [...d.points.map(p => ({ ...p, label: p.name, kind: 'plan' })), ...d.checks.map(c => ({ ...c, label: `核验#${c.id} ${c.statusLabel}`, kind: 'check' }))];
    const coords = [...boundary, ...areaBoundary, ...lines.flatMap(l => l.points), ...points.map(p => [p.longitude,p.latitude])];
    if (!coords.length) { info.textContent = '暂无空间数据。先填写计划点/边界，保存后地图会同步显示。'; return; }
    let minX=Math.min(...coords.map(p=>p[0])), maxX=Math.max(...coords.map(p=>p[0])), minY=Math.min(...coords.map(p=>p[1])), maxY=Math.max(...coords.map(p=>p[1]));
    let dx=Math.max(maxX-minX,0.001),dy=Math.max(maxY-minY,0.001);
    const project = p => [40+(p[0]-minX)/dx*720,410-(p[1]-minY)/dy*370];
    const unproject = p => [minX+(p[0]-40)/720*dx,minY+(410-p[1])/370*dy];
    const node = (tag, attributes, text) => { const n=document.createElementNS(ns,tag);Object.entries(attributes).forEach(([k,v])=>n.setAttribute(k,v));if(text)n.textContent=text;svg.appendChild(n);return n; };
    if(areaBoundary.length){const ref=node('polygon',{points:areaBoundary.map(p=>project(p).join(',')).join(' '),class:'area-boundary'});
      const rangeText=()=>{const xs=areaBoundary.map(p=>p[0]),ys=areaBoundary.map(p=>p[1]);
        return `所选分区范围：经度 ${Math.min(...xs).toFixed(6)} ~ ${Math.max(...xs).toFixed(6)}，纬度 ${Math.min(...ys).toFixed(6)} ~ ${Math.max(...ys).toFixed(6)}（WGS84，虚线内为应画范围）`;};
      ref.addEventListener('click',()=>{info.textContent=rangeText();});}
    if(boundary.length)node('polygon',{points:boundary.map(p=>project(p).join(',')).join(' '),class:'boundary'});
    lines.forEach(l=>{const n=node('polyline',{points:l.points.map(p=>project(p).join(',')).join(' '),class:'line'});n.addEventListener('click',()=>info.textContent=l.name);});
    const planForm=$('form[action$=\"/field/point/save\"]');let draggedPoint=null;
    points.forEach(p=>{const [x,y]=project([p.longitude,p.latitude]);const n=node('circle',{cx:x,cy:y,r:6,class:p.kind,tabindex:0,role:'button','aria-label':p.label});
      if(d.task.status==='DRAFT'&&p.kind==='plan')n.addEventListener('pointerdown',e=>{e.stopPropagation();draggedPoint={p,n};svg.setPointerCapture(e.pointerId);});
      const show=()=>{info.textContent=`${p.label} · 经度 ${Number(p.longitude).toFixed(6)} 纬度 ${Number(p.latitude).toFixed(6)} WGS84`;
        const field=$('form[action$="/field/check"] select[name=pointId]');if(field&&p.kind==='plan')field.value=p.id;};n.addEventListener('click',e=>{e.stopPropagation();show();});n.addEventListener('keydown',e=>{if(e.key==='Enter')show();});node('text',{x:x+8,y:y-8},p.label);});
    let lineMode=false,lineCoords=[];
    $('#drawLine')?.addEventListener('click',()=>{lineMode=true;lineCoords=[];info.textContent='点击地图依次添加样线顶点，完成后在样线表单保存。';});
    $('#undoLine')?.addEventListener('click',()=>{lineCoords.pop();const field=$('textarea[name=coordinatesJson]');if(field)field.value=JSON.stringify(lineCoords);
      svg.querySelectorAll('.line-draft').forEach(n=>n.remove());
      if(lineCoords.length>1)node('polyline',{points:lineCoords.map(p=>project(p).join(',')).join(' '),class:'line line-draft'});});
    let box=[0,0,800,450],down=null,moved=false;
    const render=()=>svg.setAttribute('viewBox',box.join(' '));
    const zoom=scale=>{const w=box[2]/scale,h=box[3]/scale;if(w<40||w>8000)return;box=[box[0]+(box[2]-w)/2,box[1]+(box[3]-h)/2,w,h];render();};
    all('[data-zoom]').forEach(b=>b.addEventListener('click',()=>zoom(Number(b.dataset.zoom))));
    $('#mapReset').addEventListener('click',()=>{box=[0,0,800,450];render();});
    svg.addEventListener('wheel',e=>{e.preventDefault();zoom(e.deltaY<0?1.15:0.87);},{passive:false});
    svg.addEventListener('pointerdown',e=>{down=[e.clientX,e.clientY,...box];moved=false;svg.setPointerCapture(e.pointerId);});
    svg.addEventListener('pointermove',e=>{if(draggedPoint){
      const pt=svg.createSVGPoint();pt.x=e.clientX;pt.y=e.clientY;const local=pt.matrixTransform(svg.getScreenCTM().inverse());const [lon,lat]=unproject([local.x,local.y]);
      draggedPoint.n.setAttribute('cx',local.x);draggedPoint.n.setAttribute('cy',local.y);draggedPoint.p.longitude=Number(lon.toFixed(6));draggedPoint.p.latitude=Number(lat.toFixed(6));
      if(planForm){['name','sortNo','pointType','longitude','latitude','requiredFlag','arrivalRadius','minPhotos','instructions'].forEach(k=>planForm.elements[k].value=draggedPoint.p[k]);planForm.closest('details').open=true;}
      moved=true;info.textContent='点位已移动，需点击“保存计划点”才会写入数据库。';return;}if(!down)return;const r=svg.getBoundingClientRect();moved ||= Math.abs(e.clientX-down[0])+Math.abs(e.clientY-down[1])>5;box[0]=down[2]-(e.clientX-down[0])*box[2]/r.width;box[1]=down[3]-(e.clientY-down[1])*box[3]/r.height;render();});
    svg.addEventListener('pointerup',()=>{down=null;draggedPoint=null;});svg.addEventListener('pointercancel',()=>{down=null;draggedPoint=null;});
    svg.addEventListener('click',e=>{
      if(moved||d.task.status!=='DRAFT')return;
      const pt=svg.createSVGPoint();pt.x=e.clientX;pt.y=e.clientY;const local=pt.matrixTransform(svg.getScreenCTM().inverse());const [lon,lat]=unproject([local.x,local.y]);
      if(lineMode){lineCoords.push([Number(lon.toFixed(6)),Number(lat.toFixed(6))]);$('textarea[name=coordinatesJson]').value=JSON.stringify(lineCoords);
        svg.querySelectorAll('.line-draft').forEach(n=>n.remove());
        if(lineCoords.length>1)node('polyline',{points:lineCoords.map(p=>project(p).join(',')).join(' '),class:'line line-draft'});
        lineCoords.forEach(p=>{const q=project(p);node('circle',{cx:q[0],cy:q[1],r:4,class:'line-draft'});});
        info.textContent='已选'+lineCoords.length+'个样线顶点，请填写名称后保存。';return;}
      const form=$('form[action$="/field/point/save"]');if(form){form.elements.longitude.value=lon.toFixed(6);form.elements.latitude.value=lat.toFixed(6);info.textContent='坐标已填入计划点表单，填写名称和顺序号后保存。';}
    });
    let hint=`数据库空间视图：${d.points.length} 个计划点，${d.lines.length} 条样线，${d.checks.length} 条定位核验。`;
    if(areaBoundary.length){const xs=areaBoundary.map(p=>p[0]),ys=areaBoundary.map(p=>p[1]);
      hint+=` 分区范围：经度 ${Math.min(...xs).toFixed(4)}~${Math.max(...xs).toFixed(4)}，纬度 ${Math.min(...ys).toFixed(4)}~${Math.max(...ys).toFixed(4)}（金色虚线内为应画范围）。`;}
    else{hint+=' 该任务未绑定分区，地图上没有参考范围。';}
    info.textContent=hint;
  }
})();

// 个体选项只作交互提示，服务端重新校验物种、单位和执行权限。
(function(){
 var mode=document.getElementById('individualMode');if(!mode)return;
 var form=mode.form, select=document.getElementById('individualId'), page=1;
 function display(){document.getElementById('existingIndividual').hidden=mode.value!=='EXISTING';document.getElementById('newIndividual').hidden=mode.value!=='NEW';select.disabled=mode.value!=='EXISTING';}
 mode.addEventListener('change',display);display();
 var species=form.querySelector('[name="speciesId"]'),msg=document.getElementById('individualMessage'),more=document.getElementById('moreIndividuals');
 species.addEventListener('change',function(){select.replaceChildren(new Option('请重新加载当前物种个体',''));more.hidden=true;});
 async function load(reset){
  if(!species.value){msg.textContent='请先确认观察物种';return;}
  if(reset){page=1;select.replaceChildren(new Option('请选择',''));}
  var ctx=document.querySelector('.m8-workbench-content').dataset.context;
  try{var response=await fetch(ctx+'/field/api/individuals?speciesId='+encodeURIComponent(species.value)+'&pageNum='+page+'&taskId='+encodeURIComponent(form.querySelector('[name="taskId"]').value),{credentials:'same-origin'});var data=await response.json();if(!response.ok||data.code!==0)throw new Error(data.message||'加载失败');
   var rows=data.data.list||data.data.records||[];rows.forEach(function(row){select.add(new Option(row.individualCode+' '+(row.individualName||'')+'（单位#'+row.orgId+'）',row.id));});
   if(select.dataset.selected){select.value=select.dataset.selected;select.dataset.selected='';}
   more.hidden=page*50>=data.data.total;page++;msg.textContent=rows.length?'已加载；保存时校验单位和物种一致性':'该物种暂无可访问个体';
  }catch(e){msg.textContent=e.message;}
 }
 document.getElementById('loadIndividuals').addEventListener('click',function(){load(true);});more.addEventListener('click',function(){load(false);});
})();
