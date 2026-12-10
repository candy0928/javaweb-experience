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
    if (!form.closest('[data-detail-panel]')) feedback('正在保存，请稍候…');
    all('button:not([type=button])', form).forEach(button => { button.disabled = true; });
  }));
  window.addEventListener('pageshow', () => all('form[method=post] button:not([type=button])').forEach(b => b.disabled = false));
  all('[data-page]').forEach(a => {
    const url = new URL(location.href);
    const panel = a.closest('[data-detail-panel]');
    if (panel) url.hash = panel.id;
    url.searchParams.set(a.dataset.pageParam || 'pageNum', a.dataset.page);
    a.href = url.href;
  });
  $('#pageSize')?.addEventListener('change', event => {
    const url = new URL(location.href); url.searchParams.set('pageNum', '1'); url.searchParams.set('pageSize', event.target.value); location.assign(url);
  });
  const filterToggle = $('#m8FilterToggle');
  if (filterToggle) {
    const filterPanel = $('#m8FilterPanel');
    filterToggle.addEventListener('click', () => {
      filterPanel.hidden = !filterPanel.hidden;
      filterToggle.setAttribute('aria-expanded', String(!filterPanel.hidden));
      if (!filterPanel.hidden) $('input[name=keyword]', filterPanel)?.focus();
    });
  }
  const detailNav = $('.m8-detail-nav');
  if (detailNav) {
    const buttons = all('[data-detail-tab]', detailNav);
    const panels = all('[data-detail-panel]');
    const map = $('[data-detail-map]');
    const show = () => {
      const active = buttons.find(button => '#' + button.getAttribute('aria-controls') === location.hash) || buttons[0];
      buttons.forEach(button => button.setAttribute('aria-pressed', String(button === active)));
      panels.forEach(panel => { panel.hidden = panel.dataset.detailPanel !== active.dataset.detailTab; });
      map.hidden = !['basic', 'points', 'lines', 'checks'].includes(active.dataset.detailTab);
    };
    buttons.forEach(button => button.addEventListener('click', () => {
      history.replaceState(null, '', '#' + button.getAttribute('aria-controls'));
      show();
    }));
    window.addEventListener('hashchange', show);
    detailNav.hidden = false;
    show();
  }
  const draftTabs = all('[data-draft-tab]');
  if (draftTabs.length) {
    const selectDraftTab = id => {
      draftTabs.forEach(button => {
        const selected = button.dataset.draftTab === id;
        button.setAttribute('aria-pressed', String(selected));
        document.getElementById(button.dataset.draftTab).hidden = !selected;
      });
    };
    draftTabs.forEach(button => button.addEventListener('click', () => selectDraftTab(button.dataset.draftTab)));
    const draftForm = draftTabs[0].form;
    draftForm.addEventListener('invalid', () => {
      const invalid = $(':is(input,select,textarea):invalid', draftForm);
      const panel = invalid?.closest('#draftBasics, #planEditor');
      if (panel) selectDraftTab(panel.id);
    }, true);
  }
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
    const form = button.closest('form');
    const status = form.querySelector('[data-location-status]');
    const report = message => { if (status) status.textContent = message; else feedback(message); };
    if (!navigator.geolocation) { report('当前环境不支持GPS，请使用支持定位的App/WebView并允许权限。'); return; }
    button.disabled = true; report('正在获取GPS，请允许定位权限…');
    navigator.geolocation.getCurrentPosition(position => {
      const c = position.coords;
      const values = { longitude: c.longitude.toFixed(6), latitude: c.latitude.toFixed(6), accuracy: c.accuracy.toFixed(2), locationSource: 'GPS', locatedAt: beijingTime(new Date(position.timestamp)) };
      for (const [name, value] of Object.entries(values)) if (form.elements[name]) form.elements[name].value = value;
      form.elements.locationSource?.dispatchEvent(new Event('change', {bubbles:true}));
      if (status) {
        form.elements.longitude.dispatchEvent(new Event('input', {bubbles:true}));
      }
      const limit = button.dataset.maxAccuracy;
      report(limit && Number(values.accuracy)>Number(limit)
        ? `定位精度不足（${values.accuracy} 米，任务要求不超过 ${limit} 米）。请重新获取 GPS，或填写异常原因后提交审批。`
        : `GPS已获取：精度约 ${c.accuracy.toFixed(1)} 米。到达结果以服务端核验为准。`);
      button.disabled = false;
    }, error => { report(`定位失败：${error.message}。检查权限及HTTPS；手填或模拟坐标不会自动算作到达。`); button.disabled = false; }, { enableHighAccuracy: true, timeout: 15000, maximumAge: 0 });
  }));
  const obsForm = $('#observationForm');
  if (obsForm) {
    const key = `m8Observation:${(document.querySelector('.m8-workbench-content') || document.body).dataset.user}:${obsForm.dataset.draftKey}`;
    const fields = ['tentativeName','speciesId','observedAt','quantity','habitat','description','longitude','latitude','coordinateSystem','locationSource','pointId','flightId'];
    const safely = action => { try { action(); } catch (_) { feedback('浏览器本地存储不可用，请保留页面并恢复网络后提交。'); } };
    $('#saveOffline').addEventListener('click', () => safely(() => {
      const values = {}; fields.forEach(name => values[name] = obsForm.elements[name].value);
      sessionStorage.setItem(key, JSON.stringify({ saved: Date.now(), values }));
      feedback('');
    }));
    $('#restoreOffline').addEventListener('click', () => safely(() => {
      const draft = JSON.parse(sessionStorage.getItem(key) || 'null');
      if (!draft || Date.now() - draft.saved > 86400000) { sessionStorage.removeItem(key); feedback('无可恢复的24小时内草稿。'); return; }
      fields.forEach(name => { if (draft.values[name] !== undefined) obsForm.elements[name].value = draft.values[name]; });
      if (!obsForm.elements.locationSource.value) obsForm.elements.locationSource.value='MANUAL';
      obsForm.elements.locationSource.dispatchEvent(new Event('change', {bubbles:true}));
      feedback('');
    }));
    $('#clearOffline').addEventListener('click', () => safely(() => { sessionStorage.removeItem(key); feedback(''); }));
    obsForm.addEventListener('submit', e => { if (!navigator.onLine) { e.preventDefault(); all('button',obsForm).forEach(b => b.disabled=false); feedback('当前离线，请先保存本地草稿，联网后再提交。'); } });
  }
  const uploadSection = $('[data-upload-observation]');
  if (uploadSection) {
    const pickers = all('[data-file-picker]', uploadSection);
    const progress = $('#uploadProgress', uploadSection);
    let selectedFile;
    pickers.forEach(button => {
      const input = document.getElementById(button.dataset.filePicker);
      const name = $('[data-file-name]', button.parentElement);
      button.addEventListener('click', () => input.click());
      input.addEventListener('change', () => {
        const file = input.files[0];
        name.textContent = file?.name || '未选择文件';
        if (file) {
          selectedFile = input;
          pickers.filter(other => other!==button).forEach(other => {
            document.getElementById(other.dataset.filePicker).value='';
            $('[data-file-name]', other.parentElement).textContent='未选择文件';
          });
        }
      });
    });
    $('#uploadMedia').addEventListener('click', () => {
      const file = selectedFile?.files[0], message = $('#uploadMessage');
      if (!file) { message.textContent = '请先选择文件或拍照。'; return; }
      if (file.size <= 0 || file.size > 20*1024*1024) { message.textContent = '文件为空或超过20MB，请重新选择。'; return; }
      const type = file.type.startsWith('audio/') ? 'AUDIO' : 'IMAGE';
      const params = new URLSearchParams({id:uploadSection.dataset.uploadObservation,filename:file.name,mediaType:type});
      const xhr = new XMLHttpRequest(); xhr.open('POST', context+'/field/api/observation/media?'+params);
      xhr.setRequestHeader('X-CSRF-Token', uploadSection.dataset.csrf);xhr.setRequestHeader('X-Requested-With','XMLHttpRequest');
      xhr.setRequestHeader('Content-Type','application/octet-stream');xhr.timeout=120000;
      $('#uploadMedia').disabled=true;message.textContent='正在上传…';
      pickers.forEach(button => { button.disabled=true; });
      progress.removeAttribute('value');
      progress.hidden=false;
      xhr.upload.onprogress=e=>{if(e.lengthComputable)progress.value=e.loaded/e.total*100;};
      const failure=text=>{
        message.textContent=text+' 选中文件仍保留，可恢复网络后重试。';
        $('#uploadMedia').disabled=false;
        pickers.forEach(button => { button.disabled=false; });
        progress.hidden=true;
      };
      xhr.onerror=()=>failure('网络错误。');xhr.ontimeout=()=>failure('上传超时。');
      xhr.onload=()=>{try{const result=JSON.parse(xhr.responseText);if(xhr.status>=200&&xhr.status<300&&result.code===0){message.textContent='上传成功，原件已关联观察记录。';location.reload();}else failure(result.message||'上传失败。');}catch(_){failure('服务异常或登录失效。');}};
      xhr.send(file);
    });
  }
  const boundaryEditor = $('#boundaryEditor');
  if (boundaryEditor) {
    const input = $('textarea[name=boundaryJson]');
    const shape = $('#boundaryShape');
    const longitude = $('#editorLon'), latitude = $('#editorLat');
    const ns = 'http://www.w3.org/2000/svg';
    const areaField = $('input[name=workAreaId]'), projectField = $('input[name=projectId]');
    const areaOutline = $('#draftAreaOutline'), areaMessage = $('#draftAreaMessage');
    let vertices = [], bounds = [116.30, 40.00, 0.02, 0.02], dragging = null, moved = false;
    let areaRing = [], areaKey, areaVersion = 0;
    const project=p=>[40+(p[0]-bounds[0])/bounds[2]*720,410-(p[1]-bounds[1])/bounds[3]*370];
    const position=e=>{const p=boundaryEditor.createSVGPoint();p.x=e.clientX;p.y=e.clientY;const a=p.matrixTransform(boundaryEditor.getScreenCTM().inverse());return [Number((bounds[0]+(a.x-40)/720*bounds[2]).toFixed(6)),Number((bounds[1]+(410-a.y)/370*bounds[3]).toFixed(6))];};
    function drawBoundary() {
      areaOutline.replaceChildren();
      if (areaRing.length) {
        const outline = document.createElementNS(ns, 'polygon');
        outline.setAttribute('points', areaRing.map(point => project(point).join(',')).join(' '));
        areaOutline.appendChild(outline);
      }
      shape.replaceChildren();
      if (vertices.length > 1) {
        const outline = document.createElementNS(ns, vertices.length > 2 ? 'polygon' : 'polyline');
        outline.setAttribute('points', vertices.map(p => project(p).join(',')).join(' '));
        shape.appendChild(outline);
      }
      vertices.forEach((p,i)=>{const [x,y]=project(p),n=document.createElementNS(ns,'circle');n.setAttribute('cx',x);n.setAttribute('cy',y);n.setAttribute('r',7);n.setAttribute('data-vertex',i);shape.appendChild(n);});
      $('#editorWest').textContent = bounds[0].toFixed(6) + '°';
      $('#editorEast').textContent = (bounds[0] + bounds[2]).toFixed(6) + '°';
    }
    function fitBoundary(points) {
      if (!points.length) {
        bounds = [116.30, 40.00, 0.02, 0.02];
      } else {
        const xs = points.map(p => p[0]), ys = points.map(p => p[1]);
        const width = Math.max(.001, Math.max(...xs) - Math.min(...xs));
        const height = Math.max(.001, Math.max(...ys) - Math.min(...ys));
        bounds = [Math.min(...xs) - width * .08, Math.min(...ys) - height * .08, width * 1.16, height * 1.16];
      }
      longitude.value = (bounds[0] + bounds[2] / 2).toFixed(6);
      latitude.value = (bounds[1] + bounds[3] / 2).toFixed(6);
    }
    async function loadArea() {
      const key = [projectField.value, areaField.value].join(':');
      if (key === areaKey) return;
      areaKey = key;
      const version = ++areaVersion;
      areaRing = [];
      fitBoundary(vertices);
      drawBoundary();
      if (!projectField.value || !areaField.value || !projectField.validity.valid || !areaField.validity.valid) {
        areaMessage.textContent = '请先在「基本信息」填写有效的项目 ID 和区域 / 分区 ID。';
        return;
      }
      areaMessage.textContent = '正在加载作业区 / 分区边界…';
      const query = new URLSearchParams({projectId: projectField.value, workAreaId: areaField.value});
      try {
        const ring = JSON.parse(await request(`${context}/field/api/draft-area?${query}`));
        if (version !== areaVersion) return;
        areaRing = ring;
        fitBoundary([...areaRing, ...vertices]);
        drawBoundary();
        areaMessage.textContent = '';
      } catch (error) {
        if (version !== areaVersion) return;
        areaKey = undefined;
        areaMessage.textContent = error.message;
      }
    }
    function render() {
      drawBoundary();
      input.setCustomValidity(vertices.length>0&&vertices.length<3?'请至少绘制三个顶点':'');
      input.value = vertices.length ? JSON.stringify(vertices.length >= 3 ? [...vertices, vertices[0]] : vertices) : '';
      $('#editorMessage').textContent = vertices.length ? `当前 ${vertices.length} 个顶点。自交和越界由服务器校验。` : '';
    }
    function readBoundary() {
      try {
        const points = JSON.parse(input.value.trim() || '[]');
        if (!Array.isArray(points) || points.some(p => !Array.isArray(p) || p.length !== 2 ||
            !Number.isFinite(p[0]) || !Number.isFinite(p[1]) || Math.abs(p[0]) > 180 || Math.abs(p[1]) > 90)) {
          throw new Error();
        }
        const last = points[points.length - 1];
        vertices = points.length > 1 && points[0].every((value, index) => value === last[index])
          ? points.slice(0, -1) : points;
        if (vertices.length) fitBoundary([...areaRing, ...vertices]);
        render();
      } catch (_) {
        const message = '请输入合法的经纬度坐标数组。';
        input.setCustomValidity(message);
        $('#editorMessage').textContent = message;
      }
    }
    boundaryEditor.addEventListener('pointerdown',e=>{if(e.target.hasAttribute('data-vertex')){dragging=Number(e.target.getAttribute('data-vertex'));moved=false;boundaryEditor.setPointerCapture(e.pointerId);}});
    boundaryEditor.addEventListener('pointermove',e=>{if(dragging===null)return;moved=true;vertices[dragging]=position(e);render();});
    boundaryEditor.addEventListener('pointerup',()=>{dragging=null;});boundaryEditor.addEventListener('pointercancel',()=>{dragging=null;});
    boundaryEditor.addEventListener('click', e => {
      if (moved) { moved = false; return; }
      if (!e.target.matches('.m8-drawing-grid, #boundaryShape polygon, #boundaryShape polyline')) return;
      vertices.push(position(e));
      render();
    });
    $('#undoVertex').addEventListener('click',()=>{vertices.pop();render();});
    $('#clearBoundary').addEventListener('click',()=>{if(confirm('清空当前未保存范围并重画？')){vertices=[];render();}});
    $('#centerEditor').addEventListener('click', () => {
      const lon = longitude.valueAsNumber, lat = latitude.valueAsNumber;
      if (!Number.isFinite(lon) || !Number.isFinite(lat) || Math.abs(lon) > 179.99 || Math.abs(lat) > 89.99) {
        $('#editorMessage').textContent = '请输入有效的视图中心经纬度。';
        return;
      }
      bounds = [lon - .01, lat - .01, .02, .02];
      drawBoundary();
      $('#editorMessage').textContent = input.validationMessage || '已定位视图中心。';
    });
    input.addEventListener('change', readBoundary);
    drawBoundary();
    readBoundary();
    $('[data-draft-tab=planEditor]').addEventListener('click', loadArea);
  }
  const mapSection = $('[data-map-task]');
  if (mapSection) {
    const showMapError = error => { $('#mapInfo').textContent = error.message; };
    if (mapSection.hasAttribute('data-observation-map')) {
      let loaded=false;
      const update = () => {
        mapSection.hidden=obsForm.elements.locationSource.value!=='MAP_PICK';
        if (!mapSection.hidden && !loaded) {
          loaded=true;
          $('#mapInfo').textContent='正在加载地图…';
          drawMap(mapSection).catch(error => { loaded=false; showMapError(error); });
        }
      };
      obsForm.elements.locationSource.addEventListener('change',update);
      update();
    } else drawMap(mapSection).catch(showMapError);
  }
  async function drawMap(section) {
    const observationMap = section.hasAttribute('data-observation-map');
    const d = section.dataset.mapTask
      ? await request(`${context}/field/api/task?id=${encodeURIComponent(section.dataset.mapTask)}`)
      : {task:{},points:[],lines:[],checks:[]};
    const svg = $('#fieldMap'), info = $('#mapInfo'), ns = 'http://www.w3.org/2000/svg';
    const boundary = d.task.boundaryJson ? JSON.parse(d.task.boundaryJson) : [];
    const areaBoundary = d.areaBoundary ? JSON.parse(d.areaBoundary) : [];
    const lines = d.lines.map(l => ({ ...l, points: JSON.parse(l.coordinatesJson) }));
    const points = [...d.points.map(p => ({ ...p, label: p.name, kind: 'plan' })), ...d.checks.map(c => ({ ...c, label: `核验#${c.id} ${c.statusLabel}`, kind: 'check' }))];
    const coords = [...boundary, ...areaBoundary, ...lines.flatMap(l => l.points), ...points.map(p => [p.longitude,p.latitude])];
    if (!coords.length && observationMap) {
      const lon=obsForm.elements.longitude.valueAsNumber, lat=obsForm.elements.latitude.valueAsNumber;
      if (Number.isFinite(lon) && Number.isFinite(lat)) coords.push(
        [Math.max(-180,lon-.01),Math.max(-90,lat-.01)],
        [Math.min(180,lon+.01),Math.min(90,lat+.01)]
      );
      else coords.push([-180,-90],[180,90]);
    }
    if (!coords.length) { info.textContent = '暂无空间数据。先填写计划点/边界，保存后地图会同步显示。'; return; }
    const minX=Math.min(...coords.map(p=>p[0])), maxX=Math.max(...coords.map(p=>p[0]));
    const minY=Math.min(...coords.map(p=>p[1])), maxY=Math.max(...coords.map(p=>p[1]));
    const dx=Math.max(maxX-minX,0.001), dy=Math.max(maxY-minY,0.001);
    const left=76, top=45, width=690, height=345, bottom=top+height;
    const project = p => [left+(p[0]-minX)/dx*width,bottom-(p[1]-minY)/dy*height];
    const unproject = p => [minX+(p[0]-left)/width*dx,minY+(bottom-p[1])/height*dy];
    const node = (tag, attributes, text, parent=svg) => { const n=document.createElementNS(ns,tag);Object.entries(attributes).forEach(([k,v])=>n.setAttribute(k,v));if(text)n.textContent=text;parent.appendChild(n);return n; };
    const label = (x, y, anchor, text) => node('text', {x,y,'text-anchor':anchor,class:'map-axis-label'}, text);
    label(left, 25, 'start', '北 ↑ · WGS84');
    label(left, 441, 'start', '经度（°）');
    label(left-8, 25, 'end', '纬度（°）');
    for (let column=0; column<=10; column++) {
      const x=left+column*width/10;
      node('line',{x1:x,y1:top,x2:x,y2:bottom,class:'map-grid-line'});
      if (column%2===0) label(x, 415, 'middle', (minX+column*dx/10).toFixed(4));
    }
    for (let row=0; row<=5; row++) {
      const y=top+row*height/5;
      node('line',{x1:left,y1:y,x2:left+width,y2:y,class:'map-grid-line'});
      label(left-8, y+5, 'end', (minY+(1-row/5)*dy).toFixed(4));
    }
    if(areaBoundary.length){const ref=node('polygon',{points:areaBoundary.map(p=>project(p).join(',')).join(' '),class:'area-boundary'});
      const rangeText=()=>{const xs=areaBoundary.map(p=>p[0]),ys=areaBoundary.map(p=>p[1]);
        return `所选分区范围：经度 ${Math.min(...xs).toFixed(6)} ~ ${Math.max(...xs).toFixed(6)}，纬度 ${Math.min(...ys).toFixed(6)} ~ ${Math.max(...ys).toFixed(6)}（WGS84）`;};
      ref.addEventListener('click',()=>{info.textContent=rangeText();});}
    if(boundary.length)node('polygon',{points:boundary.map(p=>project(p).join(',')).join(' '),class:'boundary'});
    lines.forEach(l=>{const n=node('polyline',{points:l.points.map(p=>project(p).join(',')).join(' '),class:'line'});n.addEventListener('click',()=>info.textContent=l.name);});
    const planForm=$('form[action$=\"/field/point/save\"]');let draggedPoint=null;
    points.forEach(p=>{const [x,y]=project([p.longitude,p.latitude]);const n=node('circle',{cx:x,cy:y,r:6,class:p.kind,'data-point-id':p.id,tabindex:0,role:'button','aria-label':p.label});
      if(d.task.status==='DRAFT'&&p.kind==='plan'&&planForm)n.addEventListener('pointerdown',e=>{if(planForm.closest('[data-detail-panel]')?.hidden)return;e.stopPropagation();draggedPoint={p,n};svg.setPointerCapture(e.pointerId);});
      const show=()=>{info.textContent=`${p.label} · 经度 ${Number(p.longitude).toFixed(6)} 纬度 ${Number(p.latitude).toFixed(6)} WGS84`;
      };n.addEventListener('click',e=>{if(observationMap || (isPickingCheck() && p.kind==='plan'))return;e.stopPropagation();show();});
      n.addEventListener('keydown',e=>{if(e.key==='Enter'){if(isPickingCheck() && p.kind==='plan')pickCheck(Number(p.longitude),Number(p.latitude),String(p.id));else show();}});
      node('text',{x:x+8,y:y-8},p.label);});
    const pointDraft = node('g', {class:'map-draft map-point-draft','aria-hidden':'true'});
    const observationDraft = node('g', {class:'map-draft','aria-hidden':'true'});
    const checkDraft = node('g', {class:'map-draft map-check-draft','aria-hidden':'true'});
    const lineDraft = node('g', {class:'map-draft map-line-draft','aria-hidden':'true'});
    const checkForm = $('#task-checks form[action$="/field/check"]');
    const isPickingCheck = () => checkForm && !checkForm.closest('[data-detail-panel]').hidden;
    const lineField = $('#task-lines textarea[name=coordinatesJson]');
    const validCoordinate = point => Array.isArray(point) && point.length===2 &&
      point.every(Number.isFinite) && Math.abs(point[0])<=180 && Math.abs(point[1])<=90;
    const showPointDraft = (form, layer) => {
      layer.replaceChildren();
      const point = [form.elements.longitude.valueAsNumber, form.elements.latitude.valueAsNumber];
      if (!validCoordinate(point)) return;
      const [x,y] = project(point);
      node('circle', {cx:x,cy:y,r:8,class:'draft-vertex'}, null, layer);
    };
    planForm?.addEventListener('input', event => {
      if (['longitude','latitude'].includes(event.target.name)) showPointDraft(planForm,pointDraft);
    });
    if (planForm) showPointDraft(planForm,pointDraft);
    const observationPicks = [];
    const undoObservationPick = $('[data-observation-map-undo]', section);
    const observationHint = section.dataset.mapTask
      ? '点击地图选择观察位置（WGS84）。' : '点击经纬度网格选择观察位置（WGS84）。';
    const fillObservationPosition = (longitude, latitude) => {
      obsForm.elements.longitude.value=longitude;
      obsForm.elements.latitude.value=latitude;
      showPointDraft(obsForm,observationDraft);
      undoObservationPick.disabled=observationPicks.length===0;
      info.textContent=longitude && latitude ? `经度 ${longitude}，纬度 ${latitude}（WGS84）` : observationHint;
    };
    if (observationMap) {
      const resetHistory = () => {
        observationPicks.length=0;
        fillObservationPosition(obsForm.elements.longitude.value,obsForm.elements.latitude.value);
      };
      obsForm.addEventListener('input',event=>{if (['longitude','latitude'].includes(event.target.name)) resetHistory();});
      obsForm.elements.locationSource.addEventListener('change',resetHistory);
      undoObservationPick.addEventListener('click', () => {
        if (observationPicks.length) fillObservationPosition(...observationPicks.pop());
      });
      resetHistory();
    }
    if (checkForm) showPointDraft(checkForm,checkDraft);
    checkForm?.addEventListener('input', event => {
      if (['longitude','latitude'].includes(event.target.name)) showPointDraft(checkForm,checkDraft);
    });
    function pickCheck(lon, lat, pointId) {
      if (!validCoordinate([lon,lat])) return;
      const fields = checkForm.elements;
      if (Array.from(fields.pointId.options).some(option => option.value===pointId)) fields.pointId.value=pointId;
      fields.longitude.value=lon.toFixed(6);
      fields.latitude.value=lat.toFixed(6);
      if (fields.locationSource.value==='GPS') fields.accuracy.value='';
      fields.locationSource.value='MANUAL';
      fields.locatedAt.value=beijingTime(new Date());
      showPointDraft(checkForm,checkDraft);
      checkForm.querySelector('[data-location-status]').textContent='';
      info.textContent='已填入地图坐标。请补充精度和原因，提交后按人工定位例外处理。';
    }

    const readLineDraft = () => {
      try {
        const vertices = JSON.parse(lineField.value);
        return Array.isArray(vertices) && vertices.every(validCoordinate) ? vertices : [];
      } catch (_) { return []; }
    };
    const showLineDraft = () => {
      lineDraft.replaceChildren();
      const vertices = readLineDraft().map(project);
      if (vertices.length>1) {
        node('polyline', {points:vertices.map(point=>point.join(',')).join(' '),class:'line line-draft'}, null, lineDraft);
      }
      vertices.forEach(([x,y]) => node('circle', {cx:x,cy:y,r:6,class:'draft-vertex'}, null, lineDraft));
    };
    lineField?.addEventListener('input', showLineDraft);
    if (lineField) showLineDraft();
    $('#drawLine')?.addEventListener('click', () => {
      info.textContent='点击地图依次添加样线顶点，完成后在样线表单保存。';
      svg.scrollIntoView({block:'nearest'});
    });
    $('#undoLine')?.addEventListener('click', () => {
      const vertices = readLineDraft();
      if (!vertices.length) return;
      vertices.pop();
      lineField.value=vertices.length ? JSON.stringify(vertices) : '';
      showLineDraft();
      info.textContent=`已撤销末点，剩余 ${vertices.length} 个样线顶点。`;
    });
    let box=[0,0,800,450],down=null,moved=false;
    const render=()=>svg.setAttribute('viewBox',box.join(' '));
    const zoom=scale=>{const w=box[2]/scale,h=box[3]/scale;if(w<40||w>8000)return;box=[box[0]+(box[2]-w)/2,box[1]+(box[3]-h)/2,w,h];render();};
    all('[data-zoom]').forEach(b=>b.addEventListener('click',()=>zoom(Number(b.dataset.zoom))));
    $('#mapReset').addEventListener('click',()=>{box=[0,0,800,450];render();});
    svg.addEventListener('wheel',e=>{e.preventDefault();zoom(e.deltaY<0?1.15:0.87);},{passive:false});
    svg.addEventListener('pointerdown',e=>{down=[e.clientX,e.clientY,...box];moved=false;if(!isPickingCheck())svg.setPointerCapture(e.pointerId);});
    svg.addEventListener('pointermove',e=>{if(draggedPoint){
      const pt=svg.createSVGPoint();pt.x=e.clientX;pt.y=e.clientY;const local=pt.matrixTransform(svg.getScreenCTM().inverse());const [lon,lat]=unproject([local.x,local.y]);
      draggedPoint.n.setAttribute('cx',local.x);draggedPoint.n.setAttribute('cy',local.y);draggedPoint.p.longitude=Number(lon.toFixed(6));draggedPoint.p.latitude=Number(lat.toFixed(6));
      if(planForm){['name','sortNo','pointType','longitude','latitude','requiredFlag','arrivalRadius','minPhotos','instructions'].forEach(k=>planForm.elements[k].value=draggedPoint.p[k]);planForm.closest('details').open=true;showPointDraft(planForm,pointDraft);}
      moved=true;info.textContent='点位已移动，需点击“保存计划点”才会写入数据库。';return;}if(!down)return;const r=svg.getBoundingClientRect();moved ||= Math.abs(e.clientX-down[0])+Math.abs(e.clientY-down[1])>5;
      if (isPickingCheck()) {
        if (!moved) return;
        svg.setPointerCapture(e.pointerId);
      }
      box[0]=down[2]-(e.clientX-down[0])*box[2]/r.width;box[1]=down[3]-(e.clientY-down[1])*box[3]/r.height;render();});
    svg.addEventListener('pointerup',()=>{down=null;draggedPoint=null;});svg.addEventListener('pointercancel',()=>{down=null;draggedPoint=null;});
    svg.addEventListener('click',e=>{
      if (moved) return;
      const pickingCheck = isPickingCheck();
      if (!observationMap && !pickingCheck && d.task.status!=='DRAFT') return;
      const pt=svg.createSVGPoint();pt.x=e.clientX;pt.y=e.clientY;const local=pt.matrixTransform(svg.getScreenCTM().inverse());const [lon,lat]=unproject([local.x,local.y]);
      if (observationMap) {
        if (!validCoordinate([lon,lat])) return;
        observationPicks.push([obsForm.elements.longitude.value,obsForm.elements.latitude.value]);
        fillObservationPosition(lon.toFixed(6),lat.toFixed(6));
        return;
      }
      if (pickingCheck) {
        const marker = e.target.matches('circle.plan') ? e.target : null;
        const point = marker ? unproject([Number(marker.getAttribute('cx')),Number(marker.getAttribute('cy'))]) : [lon,lat];
        pickCheck(...point, marker?.dataset.pointId);
        return;
      }
      if (lineField && lineField.closest('details').open && !lineField.closest('[data-detail-panel]').hidden) {
        const vertices = readLineDraft();
        vertices.push([Number(lon.toFixed(6)),Number(lat.toFixed(6))]);
        lineField.value=JSON.stringify(vertices);
        showLineDraft();
        info.textContent=`已选 ${vertices.length} 个样线顶点，请填写名称后保存。`;
        return;
      }
      if (planForm && !planForm.closest('[data-detail-panel]').hidden) {
        planForm.elements.longitude.value=lon.toFixed(6);
        planForm.elements.latitude.value=lat.toFixed(6);
        planForm.closest('details').open=true;
        showPointDraft(planForm,pointDraft);
        info.textContent='坐标已填入计划点表单，填写名称和顺序号后保存。';
      }
    });
    let hint=`数据库空间视图：${d.points.length} 个计划点，${d.lines.length} 条样线，${d.checks.length} 条定位核验。`;
    if(areaBoundary.length){const xs=areaBoundary.map(p=>p[0]),ys=areaBoundary.map(p=>p[1]);
      hint+=` 分区范围：经度 ${Math.min(...xs).toFixed(4)}~${Math.max(...xs).toFixed(4)}，纬度 ${Math.min(...ys).toFixed(4)}~${Math.max(...ys).toFixed(4)}。`;}
    else{hint+=' 该任务未绑定分区，地图上没有参考范围。';}
    if (!observationMap) info.textContent=hint;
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
