/* 成员8业务交互；不注册/覆盖公共ListUI，不写其他模块的localStorage。 */
(() => {
  'use strict';
  const $ = (s, root = document) => root.querySelector(s);
  //s:CSS选择器字符串
  //root=document查找范围是整个文档
  //root.querySelectorAll(s)：原生API，返回匹配的元素集合
  const all = (s, root = document) => Array.from(root.querySelectorAll(s));
  const feedback = message => {
    const p = $('#feedback');
    if (p) p.textContent = message;
  };
  const context = (document.querySelector('.m8-workbench-content') || document.body).dataset.context;
  async function request(url, options = {}) {
    const response = await fetch(url, {
      ...options,
      headers: {
        'X-Requested-With': 'XMLHttpRequest',
        ...(options.headers || {})
      }
    });
    const content = response.headers.get('content-type') || '';
    if (!content.includes('application/json')) throw new Error('登录已失效或服务暂不可用，请刷新页面；未提交内容仍保留。');
    const result = await response.json();
    if (!response.ok || result.code !== 0) throw new Error(result.message || '请求失败');
    return result.data;
  }
  //找出页面上所有method="post"的表单，给每一个都挂上监听器
  //事件委托式批量绑定
  //注意这里没有e.preventDefault():意思是我做完自己的事，照常让浏览器按照原生方式提交表单
  //不阻止：浏览器正常POST，页面跳转，服务器渲染新页面
  //阻止：服务器根本收不到，全靠JS自己处理
  all('form[method=post]').forEach(form => form.addEventListener('submit', () => {
    if (!form.closest('[data-detail-panel]')) feedback('正在保存，请稍候…');
	//禁用提交按钮防止重复提交
    all('button:not([type=button])', form).forEach(button => {
      button.disabled = true;
    });
  }));
  //浏览器从缓存恢复页面时触发的事件。把所有禁用按钮重新启用
  window.addEventListener('pageshow', () => all('form[method=post] button:not([type=button])').forEach(b => b.disabled = false));
  all('[data-page]').forEach(a => {
    const url = new URL(location.href);
    const panel = a.closest('[data-detail-panel]');
    if (panel) url.hash = panel.id;
    url.searchParams.set(a.dataset.pageParam || 'pageNum', a.dataset.page);
    a.href = url.href;
  });
  $('#pageSize')?.addEventListener('change', event => {
    const url = new URL(location.href);
    url.searchParams.set('pageNum', '1');
    url.searchParams.set('pageSize', event.target.value);
    location.assign(url);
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
    //标签切换，锚点定位
    const show = () => {
      //点击按钮后跳转到拼接出来的这个浏览器地址，如果找不到就回到第一个
      const active = buttons.find(button => '#' + button.getAttribute('aria-controls') === location.hash) || buttons[0];
      buttons.forEach(button => button.setAttribute('aria-pressed', String(button === active)));
      panels.forEach(panel => {
        panel.hidden = panel.dataset.detailPanel !== active.dataset.detailTab;
      });
      //地图只在需要空间信息的4个面板展示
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
	//核心函数：传进来要显示的面板id
    const selectDraftTab = id => {
      draftTabs.forEach(button => {
		//当前按钮是不是被选中的那个面板的按钮
        const selected = button.dataset.draftTab === id;
		//给选中的按钮加粗加亮
        button.setAttribute('aria-pressed', String(selected));
		//操作浏览器DOM的hidden属性
        document.getElementById(button.dataset.draftTab).hidden = !selected;
      });
    };
	//给每个按钮挂上监听，点击时把自己的data-draft-tab当面板id传进去
    draftTabs.forEach(button => button.addEventListener('click', () => selectDraftTab(button.dataset.draftTab)));
    //保存时直接跳转到出错面板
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
    const boxes = all('input[name="ids[]"]', batch),
      selectAll = $('#selectAll'),
      button = $('#batchDelete');
    const update = () => {
      const count = boxes.filter(b => b.checked).length;
      $('#selectedCount').textContent = `已选 ${count} 条`;
      button.disabled = count === 0;
      selectAll.checked = boxes.length > 0 && count === boxes.length;
      selectAll.indeterminate = count > 0 && count < boxes.length;
    };
    selectAll.addEventListener('change', () => {
      boxes.forEach(b => b.checked = selectAll.checked);
      update();
    });
    boxes.forEach(b => b.addEventListener('change', update));
    button.addEventListener('click', async () => {
      const ids = boxes.filter(b => b.checked).map(b => b.value);
      if (!confirm(`删除 ${ids.length} 条${batch.dataset.batchType || '任务'}？仅删除满足权限和关联规则的草稿/已取消任务；历史成果不会级联删除。`)) return;
      const body = new URLSearchParams();
      body.set('csrf', batch.dataset.csrf);
      ids.forEach(id => body.append('ids[]', id));
      button.disabled = true;
      feedback('正在逐项校验并删除…');
      try {
        const result = await request(batch.dataset.batchUrl, {
          method: 'POST',
          body
        });
        sessionStorage.setItem('m8BatchResult', JSON.stringify({
          user: (document.querySelector('.m8-workbench-content') || document.body).dataset.user,
          text: `删除 ${result.successCount} 条。${result.failList.map(f => `#${f.id}：${f.reason}`).join('；')}`
        }));
        location.reload(); // 服务端会把空页纠正到有效页；筛选保留。
      } catch (error) {
        feedback(error.message);
        update();
      }
    });
    try {
      const result = JSON.parse(sessionStorage.getItem('m8BatchResult') || 'null');
      if (result && result.user === (document.querySelector('.m8-workbench-content') || document.body).dataset.user) feedback(result.text);
      sessionStorage.removeItem('m8BatchResult');
    } catch (_) {
      /* 浏览器可能禁用存储 */ }
    window.addEventListener('pageshow', () => {
      boxes.forEach(b => b.checked = false);
      update();
    });
  }
  all('select[name=locationSource]').forEach(select => {
    select.value = select.dataset.savedSource || 'MANUAL';
  });
  const beijingTime = date => new Date(date.getTime() + 8 * 3600000).toISOString().slice(0, 16);
  all('[data-gps]').forEach(button => button.addEventListener('click', () => {
    //从这个按钮往上找，找到包裹它的第一个表单form
	const form = button.closest('form');
	//假设GPS按钮一定在表单中，这条语句是显示提示的
    const status = form.querySelector('[data-location-status]');
	//status存在，写进表单内专用状态行
	//status不存在，退化到全局feedback
    const report = message => {
      if (status) status.textContent = message;
      else feedback(message);
    };
	//检测环境是否有定位API
    if (!navigator.geolocation) {
      report('当前环境不支持GPS，请使用支持定位的App/WebView并允许权限。');
      return;
    }
	//进入请求态：禁用按钮、预告权限
    button.disabled = true;
    report('正在获取GPS，请允许定位权限…');
	//成功回调、失败回调、选项
    navigator.geolocation.getCurrentPosition(position => {
      const c = position.coords;
      const values = {
        longitude: c.longitude.toFixed(6),
        latitude: c.latitude.toFixed(6),
        accuracy: c.accuracy.toFixed(2),
        locationSource: 'GPS',
        locatedAt: beijingTime(new Date(position.timestamp))
      };
	  //把值写回表单
      for (const [name, value] of Object.entries(values))
        if (form.elements[name]) form.elements[name].value = value;
	  //手动派发
      form.elements.locationSource?.dispatchEvent(new Event('change', {
        bubbles: true
      }));
      if (status) {
        form.elements.longitude.dispatchEvent(new Event('input', {
          bubbles: true
        }));
      }
	  //前端提示精度
      const limit = button.dataset.maxAccuracy;
      report(limit && Number(values.accuracy) > Number(limit) ?
        `定位精度不足（${values.accuracy} 米，任务要求不超过 ${limit} 米）。请重新获取 GPS，或填写异常原因后提交审批。` :
        `GPS已获取：精度约 ${c.accuracy.toFixed(1)} 米。到达结果以服务端核验为准。`);
      button.disabled = false;
    }, error => {
      report(`定位失败：${error.message}。检查权限及HTTPS；手填或模拟坐标不会自动算作到达。`);
      button.disabled = false;
    }, {
      enableHighAccuracy: true,	//使用高精度定位
      timeout: 15000,			//15秒超时
      maximumAge: 0				//不使用缓存位置
    });
  }));
  const obsForm = $('#observationForm');
  if (obsForm) {
    const key = `m8Observation:${(document.querySelector('.m8-workbench-content') || document.body).dataset.user}:${obsForm.dataset.draftKey}`;
    const fields = ['tentativeName', 'speciesId', 'observedAt', 'quantity', 'habitat', 'description', 'longitude', 'latitude', 'coordinateSystem', 'locationSource', 'pointId', 'flightId'];
    const safely = action => {
      try {
        action();
      } catch (_) {
        feedback('浏览器本地存储不可用，请保留页面并恢复网络后提交。');
      }
    };
    $('#saveOffline').addEventListener('click', () => safely(() => {
      const values = {};
      fields.forEach(name => values[name] = obsForm.elements[name].value);
      sessionStorage.setItem(key, JSON.stringify({
        saved: Date.now(),
        values
      }));
      feedback('');
    }));
    $('#restoreOffline').addEventListener('click', () => safely(() => {
      const draft = JSON.parse(sessionStorage.getItem(key) || 'null');
      if (!draft || Date.now() - draft.saved > 86400000) {
        sessionStorage.removeItem(key);
        feedback('无可恢复的24小时内草稿。');
        return;
      }
      fields.forEach(name => {
        if (draft.values[name] !== undefined) obsForm.elements[name].value = draft.values[name];
      });
      if (!obsForm.elements.locationSource.value) obsForm.elements.locationSource.value = 'MANUAL';
      obsForm.elements.locationSource.dispatchEvent(new Event('change', {
        bubbles: true
      }));
      feedback('');
    }));
    $('#clearOffline').addEventListener('click', () => safely(() => {
      sessionStorage.removeItem(key);
      feedback('');
    }));
    obsForm.addEventListener('submit', e => {
      if (!navigator.onLine) {
        e.preventDefault();
        all('button', obsForm).forEach(b => b.disabled = false);
        feedback('当前离线，请先保存本地草稿，联网后再提交。');
      }
    });
  }
  
  //上传区块
  const uploadSection = $('[data-upload-observation]');
  if (uploadSection) {
	//两个选择按钮
    const pickers = all('[data-file-picker]', uploadSection);
	//上传进度条
    const progress = $('#uploadProgress', uploadSection);
	//当前选中的input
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
          pickers.filter(other => other !== button).forEach(other => {
            document.getElementById(other.dataset.filePicker).value = '';
            $('[data-file-name]', other.parentElement).textContent = '未选择文件';
          });
        }
      });
    });
    $('#uploadMedia').addEventListener('click', () => {
      const file = selectedFile?.files[0],
        message = $('#uploadMessage');
      if (!file) {
        message.textContent = '请先选择文件或拍照。';
        return;
      }
      if (file.size <= 0 || file.size > 20 * 1024 * 1024) {
        message.textContent = '文件为空或超过20MB，请重新选择。';
        return;
      }
	  //file.type是浏览器根据扩展名/文件头推断的MIME
      const type = file.type.startsWith('audio/') ? 'AUDIO' : 'IMAGE';
	  //构建query参数
      const params = new URLSearchParams({
        id: uploadSection.dataset.uploadObservation,
        filename: file.name,
        mediaType: type
      });
	  //拼接出完整的url，对应后端FieldController的upload方法
      const xhr = new XMLHttpRequest();
      xhr.open('POST', context + '/field/api/observation/media?' + params);
      //CSRF令牌
	  xhr.setRequestHeader('X-CSRF-Token', uploadSection.dataset.csrf);
      //标记这是AJAX请求
	  xhr.setRequestHeader('X-Requested-With', 'XMLHttpRequest');
      //声明请求体是裸二进制
	  xhr.setRequestHeader('Content-Type', 'application/octet-stream');
      xhr.timeout = 120000;
      $('#uploadMedia').disabled = true;
      message.textContent = '正在上传…';
      pickers.forEach(button => {
        button.disabled = true;
      });
	  //移除value属性（不确定态进度条）并显示进度条
      progress.removeAttribute('value');
      progress.hidden = false;
      xhr.upload.onprogress = e => {
        if (e.lengthComputable) progress.value = e.loaded / e.total * 100;
      };
      const failure = text => {
        message.textContent = text + ' 选中文件仍保留，可恢复网络后重试。';
        $('#uploadMedia').disabled = false;
        pickers.forEach(button => {
          button.disabled = false;
        });
        progress.hidden = true;
      };
      xhr.onerror = () => failure('网络错误。');
      xhr.ontimeout = () => failure('上传超时。');
      //成功与失败业务统一处理
	  xhr.onload = () => {
        try {
			//解析JSON
          const result = JSON.parse(xhr.responseText);
		  //提示业务成功
          if (xhr.status >= 200 && xhr.status < 300 && result.code === 0) {
            message.textContent = '上传成功，原件已关联观察记录。';
            location.reload();
          } else failure(result.message || '上传失败。');
        } catch (_) {
          failure('服务异常或登录失效。');
        }
      };
	  //真正发送请求
      xhr.send(file);
    });
  }
  const boundaryEditor = $('#boundaryEditor');
  if (boundaryEditor) {
    const input = $('textarea[name=boundaryJson]');
    const shape = $('#boundaryShape');
    const longitude = $('#editorLon'),
      latitude = $('#editorLat');
    const ns = 'http://www.w3.org/2000/svg';
    const {workAreaId:areaField, projectId:projectField} = boundaryEditor.closest('form').elements;
    const areaOutline = $('#draftAreaOutline'),
      areaMessage = $('#draftAreaMessage');
	//经纬度之间的换算
    //vertices：顶点数组，用户画的每个点；视野窗口；正在拖动第几个顶点；刚才是不是拖动
    //bound[0]=视野最左边,bound=视野最下边,bound[2]=经度跨度,bound[3]=纬度跨度，告诉你这个画布，对应地球上哪一小块
    let vertices = [],
      bounds = [116.30, 40.00, 0.02, 0.02],
      dragging = null,
      moved = false;
    let areaRing = [],
      areaKey, areaVersion = 0;
    //经纬度->SVG坐标
    const project = p => [40 + (p[0] - bounds[0]) / bounds[2] * 720, 410 - (p[1] - bounds[1]) / bounds[3] * 370];
    //把鼠标点击转化为经纬度
    //1.创建SVG坐标点，把鼠标相对于屏幕的坐标塞进去；2.将屏幕坐标转化为SVG坐标；3.将SVG坐标转化为经纬度
    const position = e => {
      const p = boundaryEditor.createSVGPoint();
      p.x = e.clientX;
      p.y = e.clientY;
      const a = p.matrixTransform(boundaryEditor.getScreenCTM().inverse());
      return [Number((bounds[0] + (a.x - 40) / 720 * bounds[2]).toFixed(6)), Number((bounds[1] + (410 - a.y) / 370 * bounds[3]).toFixed(6))];
    };
	//重绘：清空图层->画多边形->画每个顶点->同步textarea
    function drawBoundary() {
		//1.先画只读的参考范围（作业区/作业分区）
      areaOutline.replaceChildren();
      if (areaRing.length) {
        const outline = document.createElementNS(ns, 'polygon');
        outline.setAttribute('points', areaRing.map(point => project(point).join(',')).join(' '));
        areaOutline.appendChild(outline);
      }
	  //2.再画用户手绘的折线/多边形
      shape.replaceChildren();
      if (vertices.length > 1) {
        const outline = document.createElementNS(ns, vertices.length > 2 ? 'polygon' : 'polyline');
        outline.setAttribute('points', vertices.map(p => project(p).join(',')).join(' '));
        shape.appendChild(outline);
      }
	  //3.每个顶点画一个可拖拽的圆
      vertices.forEach((p, i) => {
        const [x, y] = project(p), n = document.createElementNS(ns, 'circle');
        n.setAttribute('cx', x);
        n.setAttribute('cy', y);
        n.setAttribute('r', 7);
        n.setAttribute('data-vertex', i);
        shape.appendChild(n);
      });
	  //更新左右两侧的经度刻度
      $('#editorWest').textContent = bounds[0].toFixed(6) + '°';
      $('#editorEast').textContent = (bounds[0] + bounds[2]).toFixed(6) + '°';
    }

    function fitBoundary(points) {
      if (!points.length) {
        bounds = [116.30, 40.00, 0.02, 0.02];
      } else {
        const xs = points.map(p => p[0]),
          ys = points.map(p => p[1]);
        const width = Math.max(.001, Math.max(...xs) - Math.min(...xs));
        const height = Math.max(.001, Math.max(...ys) - Math.min(...ys));
        bounds = [Math.min(...xs) - width * .08, Math.min(...ys) - height * .08, width * 1.16, height * 1.16];
      }
      longitude.value = (bounds[0] + bounds[2] / 2).toFixed(6);
      latitude.value = (bounds[1] + bounds[3] / 2).toFixed(6);
    }
    async function loadArea() {
		//用项目ID:区域ID做缓存键，避免重复请求同一区域
      const key = [projectField.value, areaField.value].join(':');
      //key：当前这次请求要查的目标，格式是“项目ID：区域ID”
	  //areaKey：上一次成功载入流程时的目标
	  //目标没变，直接退出函数
	  if (key === areaKey) return;
      areaKey = key;
	  //请求序号，用于丢弃过期响应
      const version = ++areaVersion;
      areaRing = [];	//先清掉旧分区的参考线
      fitBoundary(vertices);	//视野先按已有顶点重新适配
      drawBoundary();
	  //基本信息没有填，就没法查区域边界
      if (!projectField.value || !areaField.value || !projectField.validity.valid || !areaField.validity.valid) {
        areaMessage.textContent = '请先在「基本信息」选择项目和区域 / 分区。';
        return;
      }
      areaMessage.textContent = '正在加载作业区 / 分区边界…';
      const query = new URLSearchParams({
        projectId: projectField.value,
        workAreaId: areaField.value
      });
      try {
		//在后台请求接口：GET /field/api/draft-area?projectId=...&workAreaId=...
        const ring = JSON.parse(await request(`${context}/field/api/draft-area?${query}`));
        if (version !== areaVersion) return;
		//得到作业区分区真实边界
        areaRing = ring;
		//自动缩放视图，把区域和画的点全部装进去
        fitBoundary([...areaRing, ...vertices]);
		//重绘SVG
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
      input.setCustomValidity(vertices.length > 0 && vertices.length < 3 ? '请至少绘制三个顶点' : '');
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
        vertices = points.length > 1 && points[0].every((value, index) => value === last[index]) ?
          points.slice(0, -1) : points;
        if (vertices.length) fitBoundary([...areaRing, ...vertices]);
        render();
      } catch (_) {
        const message = '请输入合法的经纬度坐标数组。';
        input.setCustomValidity(message);
        $('#editorMessage').textContent = message;
      }
    }
	//判断是不是在拖顶点
    boundaryEditor.addEventListener('pointerdown', e => {
		//如果点到的是顶点圆点
      if (e.target.hasAttribute('data-vertex')) {
		//记住是第几个顶点
        dragging = Number(e.target.getAttribute('data-vertex'));
        moved = false;
		//捕获指针，鼠标移出SVG也能继续拖
        boundaryEditor.setPointerCapture(e.pointerId);
      }
    });
	//移动：实时改顶点坐标
    boundaryEditor.addEventListener('pointermove', e => {
      if (dragging === null) return;
      moved = true;
      vertices[dragging] = position(e);
      render();
    });
	//松开：结束拖动
    boundaryEditor.addEventListener('pointerup', () => {
      dragging = null;
    });
    boundaryEditor.addEventListener('pointercancel', () => {
      dragging = null;
    });
	//点击：添加新顶点
    boundaryEditor.addEventListener('click', e => {
      //拖动结束后浏览器会补发一次click，用moved标记过滤掉，避免误加顶点
      if (moved) {
        moved = false;
        return;
      }
      //只有点在网格或者已有图形上才算“加顶点”
      if (!e.target.matches('.m8-drawing-grid, #boundaryShape polygon, #boundaryShape polyline')) return;
      //将鼠标位置转化为经纬度后存进数组
      vertices.push(position(e));
      //重绘：根据当前顶点数据，重新绘制SVG，并同步更新textarea和提示文字
      render();
    });
    $('#undoVertex').addEventListener('click', () => {
	  //从数组末尾抛弃一个顶点
      vertices.pop();
      render();
    });
    $('#clearBoundary').addEventListener('click', () => {
      if (confirm('清空当前未保存范围并重画？')) {
        vertices = [];
        render();
      }
    });
    $('#centerEditor').addEventListener('click', () => {
		//读取右侧两个输入框的当前数值
      const lon = longitude.valueAsNumber,
        lat = latitude.valueAsNumber;
		//合法性检验，必须是有效数字，且不能超出经纬度范围
      if (!Number.isFinite(lon) || !Number.isFinite(lat) || Math.abs(lon) > 179.99 || Math.abs(lat) > 89.99) {
        $('#editorMessage').textContent = '请输入有效的视图中心经纬度。';
        return;
      }
	  //关键：以该点为中心，把视野设为0.02度×0.02度
	  //bounds=[最西，最南，经度跨度，纬度跨度]
      bounds = [lon - .01, lat - .01, .02, .02];
	  //用新视野重投全部图像
      drawBoundary();
      $('#editorMessage').textContent = input.validationMessage || '已定位视图中心。';
    });
	//手动输入执行边界
    input.addEventListener('change', readBoundary);
    drawBoundary();
    readBoundary();
    $('[data-draft-tab=planEditor]').addEventListener('click', loadArea);
  }
  const mapSection = $('[data-map-task]');
  if (mapSection) {
    const showMapError = error => {
      $('#mapInfo').textContent = error.message;
    };
    if (mapSection.hasAttribute('data-observation-map')) {
      let loaded = false;
      const update = () => {
        mapSection.hidden = obsForm.elements.locationSource.value !== 'MAP_PICK';
        if (!mapSection.hidden && !loaded) {
          loaded = true;
          $('#mapInfo').textContent = '正在加载地图…';
          drawMap(mapSection).catch(error => {
            loaded = false;
            showMapError(error);
          });
        }
      };
      obsForm.elements.locationSource.addEventListener('change', update);
      update();
    } else drawMap(mapSection).catch(showMapError);
  }
  async function drawMap(section) {
    const observationMap = section.hasAttribute('data-observation-map');
	//一次请求拿到画图所需要的全部数据
    const d = section.dataset.mapTask ?
      await request(`${context}/field/api/task?id=${encodeURIComponent(section.dataset.mapTask)}`) :
      {
        task: {},
        points: [],
        lines: [],
        checks: []
      };
    const svg = $('#fieldMap'),
      info = $('#mapInfo'),
      ns = 'http://www.w3.org/2000/svg';
    const boundary = d.task.boundaryJson ? JSON.parse(d.task.boundaryJson) : [];
    const areaBoundary = d.areaBoundary ? JSON.parse(d.areaBoundary) : [];
    const lines = d.lines.map(l => ({
      ...l,
      points: JSON.parse(l.coordinatesJson)
    }));
    const points = [...d.points.map(p => ({
      ...p,
      label: p.name,
      kind: 'plan'
    })), ...d.checks.map(c => ({
      ...c,
      label: `核验#${c.id} ${c.statusLabel}`,
      kind: 'check'
    }))];
    const coords = [...boundary, ...areaBoundary, ...lines.flatMap(l => l.points), ...points.map(p => [p.longitude, p.latitude])];
    if (!coords.length && observationMap) {
      const lon = obsForm.elements.longitude.valueAsNumber,
        lat = obsForm.elements.latitude.valueAsNumber;
      if (Number.isFinite(lon) && Number.isFinite(lat)) coords.push(
        [Math.max(-180, lon - .01), Math.max(-90, lat - .01)],
        [Math.min(180, lon + .01), Math.min(90, lat + .01)]
      );
      else coords.push([-180, -90], [180, 90]);
    }
    if (!coords.length) {
      info.textContent = '暂无空间数据。先填写计划点/边界，保存后地图会同步显示。';
      return;
    }
	//计算坐标基准
    //计算出最东边、最西边、最南边、最北边的点，便于进行自适应范围缩放
    const minX = Math.min(...coords.map(p => p[0])),
      maxX = Math.max(...coords.map(p => p[0]));
    const minY = Math.min(...coords.map(p => p[1])),
      maxY = Math.max(...coords.map(p => p[1]));
    //计算经纬度跨度
    const dx = Math.max(maxX - minX, 0.001),
      dy = Math.max(maxY - minY, 0.001);
    //画框的布局参数
    const left = 76,
      top = 45,
      width = 690,
      height = 345,
      bottom = top + height;
    //把经纬度转化为像素
    const project = p => [left + (p[0] - minX) / dx * width, bottom - (p[1] - minY) / dy * height];
    //把像素转化为经纬度
    const unproject = p => [minX + (p[0] - left) / width * dx, minY + (bottom - p[1]) / height * dy];
    const node = (tag, attributes, text, parent = svg) => {
      const n = document.createElementNS(ns, tag);
      Object.entries(attributes).forEach(([k, v]) => n.setAttribute(k, v));
      if (text) n.textContent = text;
      parent.appendChild(n);
      return n;
    };
    const label = (x, y, anchor, text) => node('text', {
      x,
      y,
      'text-anchor': anchor,
      class: 'map-axis-label'
    }, text);
    label(left, 25, 'start', '北 ↑ · WGS84');
    label(left, 441, 'start', '经度（°）');
    label(left - 8, 25, 'end', '纬度（°）');
    for (let column = 0; column <= 10; column++) {
      const x = left + column * width / 10;
      node('line', {
        x1: x,
        y1: top,
        x2: x,
        y2: bottom,
        class: 'map-grid-line'
      });
      if (column % 2 === 0) label(x, 415, 'middle', (minX + column * dx / 10).toFixed(4));
    }
    for (let row = 0; row <= 5; row++) {
      const y = top + row * height / 5;
      node('line', {
        x1: left,
        y1: y,
        x2: left + width,
        y2: y,
        class: 'map-grid-line'
      });
      label(left - 8, y + 5, 'end', (minY + (1 - row / 5) * dy).toFixed(4));
    }
    if (areaBoundary.length) {
      const ref = node('polygon', {
        points: areaBoundary.map(p => project(p).join(',')).join(' '),
        class: 'area-boundary'
      });
      const rangeText = () => {
        const xs = areaBoundary.map(p => p[0]),
          ys = areaBoundary.map(p => p[1]);
        return `所选分区范围：经度 ${Math.min(...xs).toFixed(6)} ~ ${Math.max(...xs).toFixed(6)}，纬度 ${Math.min(...ys).toFixed(6)} ~ ${Math.max(...ys).toFixed(6)}（WGS84）`;
      };
      ref.addEventListener('click', () => {
        info.textContent = rangeText();
      });
    }
    if (boundary.length) node('polygon', {
      points: boundary.map(p => project(p).join(',')).join(' '),
      class: 'boundary'
    });
    lines.forEach(l => {
      const n = node('polyline', {
        points: l.points.map(p => project(p).join(',')).join(' '),
        class: 'line'
      });
      n.addEventListener('click', () => info.textContent = l.name);
    });
    const planForm = $('form[action$=\"/field/point/save\"]');
    //记录“谁在被拖”，pointermove里面要用
    let draggedPoint = null;
    points.forEach(p => {
      const [x, y] = project([p.longitude, p.latitude]);
      const n = node('circle', {
        cx: x,
        cy: y,
        r: 6,
        class: p.kind,
        'data-point-id': p.id,
        tabindex: 0,
        role: 'button',
        'aria-label': p.label
      });
      if (d.task.status === 'DRAFT' && p.kind === 'plan' && planForm) n.addEventListener('pointerdown', e => {
        if (planForm.closest('[data-detail-panel]')?.hidden) return;
        e.stopPropagation();
        draggedPoint = {
          p,
          n
        };
        svg.setPointerCapture(e.pointerId);
      });
      const show = () => {
        info.textContent = `${p.label} · 经度 ${Number(p.longitude).toFixed(6)} 纬度 ${Number(p.latitude).toFixed(6)} WGS84`;
      };
	  //点击原点，状态栏显示经纬度
      n.addEventListener('click', e => {
        if (observationMap || (isPickingCheck() && p.kind === 'plan')) return;
        e.stopPropagation();
        show();
      });
      n.addEventListener('keydown', e => {
        if (e.key === 'Enter') {
          if (isPickingCheck() && p.kind === 'plan') pickCheck(Number(p.longitude), Number(p.latitude), String(p.id));
          else show();
        }
      });
      node('text', {
        x: x + 8,
        y: y - 8
      }, p.label);
    });
    //草稿图层：一个<g>容器，专门放还没保存的预览图形
    //aria-hidden表示它只是视觉预览，不需要被读屏软件朗读
    const pointDraft = node('g', {
      class: 'map-draft map-point-draft',
      'aria-hidden': 'true'
    });
    const observationDraft = node('g', {
      class: 'map-draft',
      'aria-hidden': 'true'
    });
    const checkDraft = node('g', {
      class: 'map-draft map-check-draft',
      'aria-hidden': 'true'
    });
    const lineDraft = node('g', {
      class: 'map-draft map-line-draft',
      'aria-hidden': 'true'
    });
    //定位到定位核验表单的经纬度输入框，并用相同的函数画到自己的图层
    const checkForm = $('#task-checks form[action$="/field/check"]');
    const isPickingCheck = () => checkForm && !checkForm.closest('[data-detail-panel]').hidden;
    //找到样线表单里面的坐标输入框
    const lineField = $('#task-lines textarea[name=coordinatesJson]');
    //校验输入是否越界
    const validCoordinate = point => Array.isArray(point) && point.length === 2 &&
      point.every(Number.isFinite) && Math.abs(point[0]) <= 180 && Math.abs(point[1]) <= 90;
    const showPointDraft = (form, layer) => {
      //先清掉上一次画的，不然会叠成一堆
      layer.replaceChildren();
      const point = [form.elements.longitude.valueAsNumber, form.elements.latitude.valueAsNumber];
      if (!validCoordinate(point)) return;
      //经纬度转化为像素
      const [x, y] = project(point);
      //第五个参数传layer，让这个圆点挂在草稿<g>里，而不是直接挂到根<svg>
      node('circle', {
        cx: x,
        cy: y,
        r: 8,
        class: 'draft-vertex'
      }, null, layer);
    };
    //用户每敲一个字符就更新预览
    planForm?.addEventListener('input', event => {
      //只有经纬度变化时才画，改名称不触发
      if (['longitude', 'latitude'].includes(event.target.name)) showPointDraft(planForm, pointDraft);
    });
    //草稿恢复：页面初次渲染时，表单里已有值
    if (planForm) showPointDraft(planForm, pointDraft);
    const observationPicks = [];
    const undoObservationPick = $('[data-observation-map-undo]', section);
    const observationHint = section.dataset.mapTask ?
      '点击地图选择观察位置（WGS84）。' : '点击经纬度网格选择观察位置（WGS84）。';
    const fillObservationPosition = (longitude, latitude) => {
      //写进表单两个输入框
      obsForm.elements.longitude.value = longitude;
      obsForm.elements.latitude.value = latitude;
      //在地图上画一个“草稿点”，让用户看到自己点在了哪里
      showPointDraft(obsForm, observationDraft);
      //有历史可撤->撤销按钮可用.没历史，按钮变灰
      undoObservationPick.disabled = observationPicks.length === 0;
      //状态栏显示当前坐标
      info.textContent = longitude && latitude ? `经度 ${longitude}，纬度 ${latitude}（WGS84）` : observationHint;
    };
    if (observationMap) {
      const resetHistory = () => {
        observationPicks.length = 0;
        fillObservationPosition(obsForm.elements.longitude.value, obsForm.elements.latitude.value);
      };
      //用户手动改经纬度时，撤销历史作废
      obsForm.addEventListener('input', event => {
        if (['longitude', 'latitude'].includes(event.target.name)) resetHistory();
      });
      obsForm.elements.locationSource.addEventListener('change', resetHistory);
      //撤销按钮的逻辑
      undoObservationPick.addEventListener('click', () => {
        //如果存点的数组不为空，那么就把栈顶的值弹出来
        if (observationPicks.length) fillObservationPosition(...observationPicks.pop());
      });
      resetHistory();
    }
    if (checkForm) showPointDraft(checkForm, checkDraft);
    checkForm?.addEventListener('input', event => {
      //.include(x)：数组里面有没有x
      //event.target.name：正在操作的元素的name属性
      if (['longitude', 'latitude'].includes(event.target.name)) showPointDraft(checkForm, checkDraft);
    });

    function pickCheck(lon, lat, pointId) {
      //再次校验，防止外面传进来脏值
      if (!validCoordinate([lon, lat])) return;
      const fields = checkForm.elements;
      if (Array.from(fields.pointId.options).some(option => option.value === pointId)) fields.pointId.value = pointId;
      fields.longitude.value = lon.toFixed(6);
      fields.latitude.value = lat.toFixed(6);
      //如果原来是获取GPS填经纬度，现在被地图选点覆盖了，所以直接把GPS精度值清空
      if (fields.locationSource.value === 'GPS') fields.accuracy.value = '';
      fields.locationSource.value = 'MANUAL';
      //记录当前时间为北京时间
      fields.locatedAt.value = beijingTime(new Date());
      //在图上画出草稿点
      showPointDraft(checkForm, checkDraft);
      //清除掉之前的错误提示
      checkForm.querySelector('[data-location-status]').textContent = '';
      //告诉用户填入之后要做什么
      info.textContent = '已填入地图坐标。请补充精度和原因，提交后按人工定位例外处理。';
    }

    const readLineDraft = () => {
      try {
        const vertices = JSON.parse(lineField.value);
        return Array.isArray(vertices) && vertices.every(validCoordinate) ? vertices : [];
      } catch (_) {
        return [];
      }
    };
    const showLineDraft = () => {
      lineDraft.replaceChildren();
      const vertices = readLineDraft().map(project);
      if (vertices.length > 1) {
        node('polyline', {
          points: vertices.map(point => point.join(',')).join(' '),
          class: 'line line-draft'
        }, null, lineDraft);
      }
      vertices.forEach(([x, y]) => node('circle', {
        cx: x,
        cy: y,
        r: 6,
        class: 'draft-vertex'
      }, null, lineDraft));
    };
    lineField?.addEventListener('input', showLineDraft);
    if (lineField) showLineDraft();
    //"绘制样线"按钮，本身不画线，只是把地图滚进视口并给提示
    $('#drawLine')?.addEventListener('click', () => {
      info.textContent = '点击地图依次添加样线顶点，完成后在样线表单保存。';
      svg.scrollIntoView({
        block: 'nearest'
      });
    });
    //撤销末点
    $('#undoLine')?.addEventListener('click', () => {
      const vertices = readLineDraft();
      if (!vertices.length) return;
      vertices.pop();
      //写回textarea
      lineField.value = vertices.length ? JSON.stringify(vertices) : '';
      //视图重新画
      showLineDraft();
      info.textContent = `已撤销末点，剩余 ${vertices.length} 个样线顶点。`;
    });
    let box = [0, 0, 800, 450],
      down = null,
      moved = false;
    const render = () => svg.setAttribute('viewBox', box.join(' '));
    const zoom = scale => {
      const w = box[2] / scale,
        h = box[3] / scale;
      if (w < 40 || w > 8000) return;
      box = [box[0] + (box[2] - w) / 2, box[1] + (box[3] - h) / 2, w, h];
      render();
    };
    all('[data-zoom]').forEach(b => b.addEventListener('click', () => zoom(Number(b.dataset.zoom))));
    $('#mapReset').addEventListener('click', () => {
      box = [0, 0, 800, 450];
      render();
    });
    svg.addEventListener('wheel', e => {
      e.preventDefault();
      zoom(e.deltaY < 0 ? 1.15 : 0.87);
    }, {
      passive: false
    });
    //鼠标按下：重置“没拖动”标记
    svg.addEventListener('pointerdown', e => {
      down = [e.clientX, e.clientY, ...box];
      moved = false; //标记为没拖动
      //在核验状态下不能一开始就捕获
      if (!isPickingCheck()) svg.setPointerCapture(e.pointerId);
    });
    //鼠标移动：如果离按下点超过5px，就标记为拖过
    svg.addEventListener('pointermove', e => {
		//如果有正在被拖动的点，就进入拖点逻辑
      if (draggedPoint) {
		//屏幕像素到SVG内部像素
        const pt = svg.createSVGPoint();
        pt.x = e.clientX;
        pt.y = e.clientY;
        const local = pt.matrixTransform(svg.getScreenCTM().inverse());
        //SVG内部像素到经纬度
		const [lon, lat] = unproject([local.x, local.y]);
		//让圆点跟着鼠标走
        draggedPoint.n.setAttribute('cx', local.x);
        draggedPoint.n.setAttribute('cy', local.y);
		//同步更新数据
        draggedPoint.p.longitude = Number(lon.toFixed(6));
        draggedPoint.p.latitude = Number(lat.toFixed(6));
        //把整条记录填进表单，等待用户点击保存
		if (planForm) {
          ['name', 'sortNo', 'pointType', 'longitude', 'latitude', 'requiredFlag', 'arrivalRadius', 'minPhotos', 'instructions'].forEach(k => planForm.elements[k].value = draggedPoint.p[k]);
          //自动展开折叠面板，让用户能够看到表单被填了
		  planForm.closest('details').open = true;
          showPointDraft(planForm, pointDraft);
        }
		//标记刚刚发生是拖动，不是点击
        moved = true;
        info.textContent = '点位已移动，需点击“保存计划点”才会写入数据库。';
        return;
      }
      if (!down) return;
      const r = svg.getBoundingClientRect();
      moved ||= Math.abs(e.clientX - down[0]) + Math.abs(e.clientY - down[1]) > 5;
      if (isPickingCheck()) {
        if (!moved) return;
        svg.setPointerCapture(e.pointerId);
      }
      box[0] = down[2] - (e.clientX - down[0]) * box[2] / r.width;
      box[1] = down[3] - (e.clientY - down[1]) * box[3] / r.height;
      render();
    });
	//松开
    svg.addEventListener('pointerup', () => {
		//清除掉平移画布用的“起点”记录
      down = null;
	  //擦掉便签，拖动结束
      draggedPoint = null;
    });
    svg.addEventListener('pointercancel', () => {
      down = null;
      draggedPoint = null;
    });
    //手点地图，经纬度自动填进表单
    svg.addEventListener('click', e => {
      //拖动过画布就不算点击
      if (moved) return;
      //判断现在是不是处于现场定位表单，用来决定在地图上点的点到底要填进哪个表单
      const pickingCheck = isPickingCheck();
      //不是填写我的观察地图定位，不是草稿任务，又不是定位核验模式时，地图只读，点击无效果
      if (!observationMap && !pickingCheck && d.task.status !== 'DRAFT') return;
      //把屏幕坐标转化成SVG坐标
      const pt = svg.createSVGPoint();
      pt.x = e.clientX;
      pt.y = e.clientY;
      const local = pt.matrixTransform(svg.getScreenCTM().inverse());
      //反算经纬度，这就是为什么点一下就会得到坐标
      const [lon, lat] = unproject([local.x, local.y]);
      //A：观察页的地图选点
      if (observationMap) {
        //越界直接丢弃
        if (!validCoordinate([lon, lat])) return;
        //先存旧值，供撤销回退
        observationPicks.push([obsForm.elements.longitude.value, obsForm.elements.latitude.value]);
        //写进表格两个输入框
        fillObservationPosition(lon.toFixed(6), lat.toFixed(6));
        return;
      }
      //B：定位核验模式
      if (pickingCheck) {
        //点已有计划点会自动吸附
        const marker = e.target.matches('circle.plan') ? e.target : null;
        //如果点到的是计划点，用该原点的圆心坐标反算经纬度（吸附）
        //否则，就是用鼠标点击的经纬度
        const point = marker ? unproject([Number(marker.getAttribute('cx')), Number(marker.getAttribute('cy'))]) : [lon, lat];
        //把这套坐标填入计划表单，并顺便把计划点ID也带上
        pickCheck(...point, marker?.dataset.pointId);
        return;
      }
      //C：设计样线
      //样线面板是展开的，并且没有被标签页藏起来
      if (lineField && lineField.closest('details').open && !lineField.closest('[data-detail-panel]').hidden) {
        //读出textarea里现有的的顶点数组
        const vertices = readLineDraft();
        //把这次点击的经纬度加上去
        vertices.push([Number(lon.toFixed(6)), Number(lat.toFixed(6))]);
        //把整个数组序列化成字符串，写回textarea
        lineField.value = JSON.stringify(vertices);
        //按新数据绘制样线
        showLineDraft();
        //状态栏告诉用户已经有几个点了
        info.textContent = `已选 ${vertices.length} 个样线顶点，请填写名称后保存。`;
        return;
      }
      //设计计划点
      if (planForm && !planForm.closest('[data-detail-panel]').hidden) {
        //把经纬度写在输入框
        planForm.elements.longitude.value = lon.toFixed(6);
        planForm.elements.latitude.value = lat.toFixed(6);
        //自动展开“设计/调整计划点”这个detail
        planForm.closest('details').open = true;
        //立刻在图上画一个草稿点
        showPointDraft(planForm, pointDraft);
        info.textContent = '坐标已填入计划点表单，填写名称和顺序号后保存。';
      }
    });
    let hint = `数据库空间视图：${d.points.length} 个计划点，${d.lines.length} 条样线，${d.checks.length} 条定位核验。`;
    if (areaBoundary.length) {
      const xs = areaBoundary.map(p => p[0]),
        ys = areaBoundary.map(p => p[1]);
      hint += ` 分区范围：经度 ${Math.min(...xs).toFixed(4)}~${Math.max(...xs).toFixed(4)}，纬度 ${Math.min(...ys).toFixed(4)}~${Math.max(...ys).toFixed(4)}。`;
    } else {
      hint += ' 该任务未绑定分区，地图上没有参考范围。';
    }
    if (!observationMap) info.textContent = hint;
  }
})();

// 个体选项只作交互提示，服务端重新校验物种、单位和执行权限。
(function() {
  var mode = document.getElementById('individualMode');
  if (!mode) return;
  var form = mode.form,
    select = document.getElementById('individualId'),
    page = 1;

  function display() {
    document.getElementById('existingIndividual').hidden = mode.value !== 'EXISTING';
    document.getElementById('newIndividual').hidden = mode.value !== 'NEW';
    select.disabled = mode.value !== 'EXISTING';
  }
  mode.addEventListener('change', display);
  display();
  var species = form.querySelector('[name="speciesId"]'),
    msg = document.getElementById('individualMessage'),
    more = document.getElementById('moreIndividuals');
  species.addEventListener('change', function() {
    select.replaceChildren(new Option('请重新加载当前物种个体', ''));
    more.hidden = true;
  });
  async function load(reset) {
    if (!species.value) {
      msg.textContent = '请先确认观察物种';
      return;
    }
    if (reset) {
      page = 1;
      select.replaceChildren(new Option('请选择', ''));
    }
    var ctx = document.querySelector('.m8-workbench-content').dataset.context;
    try {
      var response = await fetch(ctx + '/field/api/individuals?speciesId=' + encodeURIComponent(species.value) + '&pageNum=' + page + '&taskId=' + encodeURIComponent(form.querySelector('[name="taskId"]').value), {
        credentials: 'same-origin'
      });
      var data = await response.json();
      if (!response.ok || data.code !== 0) throw new Error(data.message || '加载失败');
      var rows = data.data.list || data.data.records || [];
      rows.forEach(function(row) {
        select.add(new Option(row.individualCode + ' ' + (row.individualName || '') + '（单位#' + row.orgId + '）', row.id));
      });
      if (select.dataset.selected) {
        select.value = select.dataset.selected;
        select.dataset.selected = '';
      }
      more.hidden = page * 50 >= data.data.total;
      page++;
      msg.textContent = rows.length ? '已加载；保存时校验单位和物种一致性' : '该物种暂无可访问个体';
    } catch (e) {
      msg.textContent = e.message;
    }
  }
  document.getElementById('loadIndividuals').addEventListener('click', function() {
    load(true);
  });
  more.addEventListener('click', function() {
    load(false);
  });
})();
