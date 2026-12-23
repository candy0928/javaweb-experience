/* 成员8：野外任务地图增强层（Leaflet + 高德栅格瓦片）。
 *
 * 借鉴成员7 area/map_content.jsp + area-map.js 的做法：
 * 1. Leaflet 从 unpkg CDN 引入，不需要申请任何 Key。
 * 2. 底图直接用高德栅格瓦片 webrd0{s}.is.autonavi.com。
 * 3. 与成员7的差别：底图是 GCJ-02，而数据库和校验都是 WGS84，
 *    所以显示前做 WGS84 -> GCJ-02，取点后做 GCJ-02 -> WGS84，
 *    避免图形相对底图整体偏移三四百米。
 * 4. Leaflet 未加载或初始化失败时立即退出，页面继续使用原有 SVG 编辑器。
 *
 * 重要：地图容器默认放在被隐藏的标签面板里，尺寸为 0。如果在此时创建地图，
 * Leaflet 会用 0 尺寸计算像素原点，导致瓦片只铺一角、整体错位。
 * 因此这里统一采用「容器可见后再创建地图」的延迟初始化策略。
 */
(() => {
  'use strict';

  // 依赖由 JSP 引入；这里只做兜底判断
  if (!window.L) return;

  const TILE_URL =
      'https://webrd0{s}.is.autonavi.com/appmaptile?lang=zh_cn&size=1&scale=1&style=8&x={x}&y={y}&z={z}';
  const context =
      (document.querySelector('.m8-workbench-content') || document.body).dataset.context || '';
  const $ = (s, root = document) => root.querySelector(s);
  const all = (s, root = document) => Array.from(root.querySelectorAll(s));
  const esc = s => String(s == null ? '' : s).replace(/[&<>"']/g, c =>
      ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' })[c]);
  const round6 = v => Number(Number(v).toFixed(6));

  // ---------------- 坐标系转换：WGS84 <-> GCJ-02 ----------------
  const PI = Math.PI;
  const AXIS = 6378245.0;
  const EE = 0.00669342162296594323;

  const outOfChina = (lng, lat) =>
      lng < 72.004 || lng > 137.8347 || lat < 0.8293 || lat > 55.8271;

  const transformLat = (x, y) => {
    let r = -100 + 2 * x + 3 * y + 0.2 * y * y + 0.1 * x * y + 0.2 * Math.sqrt(Math.abs(x));
    r += (20 * Math.sin(6 * x * PI) + 20 * Math.sin(2 * x * PI)) * 2 / 3;
    r += (20 * Math.sin(y * PI) + 40 * Math.sin(y / 3 * PI)) * 2 / 3;
    r += (160 * Math.sin(y / 12 * PI) + 320 * Math.sin(y * PI / 30)) * 2 / 3;
    return r;
  };

  const transformLng = (x, y) => {
    let r = 300 + x + 2 * y + 0.1 * x * x + 0.1 * x * y + 0.1 * Math.sqrt(Math.abs(x));
    r += (20 * Math.sin(6 * x * PI) + 20 * Math.sin(2 * x * PI)) * 2 / 3;
    r += (20 * Math.sin(x * PI) + 40 * Math.sin(x / 3 * PI)) * 2 / 3;
    r += (150 * Math.sin(x / 12 * PI) + 300 * Math.sin(x / 30 * PI)) * 2 / 3;
    return r;
  };

  // WGS84 -> GCJ-02：画到高德底图上用
  const wgsToGcj = (lng, lat) => {
    if (outOfChina(lng, lat)) return [lng, lat];
    let dLat = transformLat(lng - 105, lat - 35);
    let dLng = transformLng(lng - 105, lat - 35);
    const radLat = lat / 180 * PI;
    let magic = Math.sin(radLat);
    magic = 1 - EE * magic * magic;
    const sqrtMagic = Math.sqrt(magic);
    dLat = (dLat * 180) / ((AXIS * (1 - EE)) / (magic * sqrtMagic) * PI);
    dLng = (dLng * 180) / (AXIS / sqrtMagic * Math.cos(radLat) * PI);
    return [lng + dLng, lat + dLat];
  };

  // GCJ-02 -> WGS84：地图取点后转回存储用
  const gcjToWgs = (lng, lat) => {
    if (outOfChina(lng, lat)) return [lng, lat];
    let wl = lng, wa = lat;
    for (let i = 0; i < 4; i++) {
      const g = wgsToGcj(wl, wa);
      wl += lng - g[0];
      wa += lat - g[1];
    }
    return [wl, wa];
  };

  // 存储用 [经度,纬度] -> 底图用 [纬度,经度]
  const toMapLatLng = p => {
    const g = wgsToGcj(p[0], p[1]);
    return [g[1], g[0]];
  };
  // 底图坐标 -> 存储用 [经度,纬度]
  const fromMapLatLng = latlng => {
    const w = gcjToWgs(latlng.lng, latlng.lat);
    return [round6(w[0]), round6(w[1])];
  };

  const makeMap = (element, center, zoom) => {
    const map = L.map(element, { zoomControl: true }).setView(center, zoom);
    L.tileLayer(TILE_URL, {
      subdomains: ['1', '2', '3', '4'],
      minZoom: 3,
      maxZoom: 18,
      attribution: '底图 © 高德地图'
    }).addTo(map);
    return map;
  };

  const vertexIcon = () => L.divIcon({
    className: '',
    iconSize: [14, 14],
    iconAnchor: [7, 7],
    html: '<div style="width:14px;height:14px;border-radius:50%;background:#fff;' +
        'border:3px solid #0f766e;box-sizing:border-box"></div>'
  });

  const pointIcon = color => L.divIcon({
    className: '',
    iconSize: [14, 14],
    iconAnchor: [7, 7],
    html: '<div style="width:14px;height:14px;border-radius:50%;background:' + color +
        ';border:2px solid #fff;box-shadow:0 0 0 1px ' + color + '"></div>'
  });

  // 请求后端 JSON 接口，协议与 field.js 的 request() 一致
  const api = async url => {
    const response = await fetch(url, { headers: { 'X-Requested-With': 'XMLHttpRequest' } });
    const type = response.headers.get('content-type') || '';
    if (!type.includes('application/json')) throw new Error('登录已失效，请刷新页面');
    const result = await response.json();
    if (!response.ok || result.code !== 0) throw new Error(result.message || '请求失败');
    return result.data;
  };

  /* 克隆节点替换，去掉 field.js 里针对 SVG 绑定的匿名监听，
   * 否则两套逻辑会同时写同一个 textarea，互相覆盖。 */
  const rebind = (selector, handler) => {
    const old = document.querySelector(selector);
    if (!old) return null;
    const fresh = old.cloneNode(true);
    old.replaceWith(fresh);
    fresh.addEventListener('click', handler);
    return fresh;
  };

  const hasSize = element => element.offsetWidth > 0 && element.offsetHeight > 0;

  /* 延迟初始化：容器拿到真实尺寸后再创建地图。
   * 触发点：标签点击、容器尺寸变化、窗口尺寸变化、以及一次兜底延时。 */
  const whenVisible = (host, boot) => {
    let started = false;
    const run = () => {
      if (started || !hasSize(host)) return;
      started = true;
      boot();
    };
    if (window.ResizeObserver) new ResizeObserver(run).observe(host);
    all('[data-draft-tab=planEditor], [data-detail-tab]')
        .forEach(button => button.addEventListener('click', () => setTimeout(run, 0)));
    window.addEventListener('resize', run);
    setTimeout(run, 120);
  };

  // ==================================================================
  // 一、草稿页：绘制任务范围
  // ==================================================================
  function initBoundaryEditor() {
    const host = $('#boundaryEditorLeaflet');
    if (!host) return;
    const form = host.closest('form');
    const svg = $('#boundaryEditor');
    if (!form || !svg) return;

    const input = form.querySelector('textarea[name=boundaryJson]');
    const lonInput = $('#editorLon');
    const latInput = $('#editorLat');
    const message = $('#editorMessage');
    const areaMessage = $('#draftAreaMessage');
    const {workAreaId:areaField, projectId:projectField} = form.elements;
    if (!input) return;

    // 容器默认带 hidden，先去掉这个属性，尺寸仍然取决于外层标签面板是否显示
    host.hidden = false;

    let vertices = [];          // 始终存 WGS84
    let areaPoints = [];        // 分区边界的存储坐标
    let areaLayer = null;
    let shapeLayer = null;
    let markers = [];
    let areaKey = '';
    let areaVersion = 0;
    let map = null;

    const say = text => { if (message) message.textContent = text; };
    const sayArea = text => { if (areaMessage) areaMessage.textContent = text; };

    const mount = () => {
      // 回填库里已有的边界（编辑草稿时）
      try {
        const saved = JSON.parse(input.value.trim() || '[]');
        if (Array.isArray(saved) && saved.every(p => Array.isArray(p) && p.length === 2))
          vertices = saved.length > 1 &&
              saved[0][0] === saved[saved.length - 1][0] &&
              saved[0][1] === saved[saved.length - 1][1]
              ? saved.slice(0, -1) : saved;
      } catch (_) {
        vertices = [];
      }

      const startPoint = vertices.length
          ? toMapLatLng(vertices[vertices.length - 1])
          : [Number(latInput && latInput.value) || 40.01,
             Number(lonInput && lonInput.value) || 116.31];

      // 关键：此时容器已经有真实尺寸，瓦片才能铺满
      map = makeMap(host, startPoint, 14);
      svg.style.display = 'none';

      // 写回表单：闭合环 + 校验 + 同步视图中心
      const syncForm = () => {
        if (vertices.length >= 3) {
          input.value = JSON.stringify(vertices.concat([vertices[0]]));
          input.setCustomValidity('');
        } else if (vertices.length) {
          input.value = JSON.stringify(vertices);
          input.setCustomValidity('请至少绘制三个顶点');
        } else {
          input.value = '';
          input.setCustomValidity('');
        }
        const center = gcjToWgs(map.getCenter().lng, map.getCenter().lat);
        if (lonInput) lonInput.value = round6(center[0]).toFixed(6);
        if (latInput) latInput.value = round6(center[1]).toFixed(6);
        say(vertices.length ? '当前 ' + vertices.length + ' 个顶点。自交和越界由服务器校验。' : '');
      };

      const drawShape = () => {
        if (shapeLayer) { map.removeLayer(shapeLayer); shapeLayer = null; }
        const path = vertices.map(toMapLatLng);
        if (path.length >= 3) {
          shapeLayer = L.polygon(path, {
            color: '#0f766e', weight: 2, fillColor: '#0f766e', fillOpacity: 0.2,
            // 让点击穿透到地图，这样在图形内部点击也能继续加顶点
            interactive: false
          }).addTo(map);
        } else if (path.length === 2) {
          shapeLayer = L.polyline(path, {
            color: '#0f766e', weight: 2, dashArray: '6 4', interactive: false
          }).addTo(map);
        }
      };

      const render = () => {
        drawShape();
        markers.forEach(m => map.removeLayer(m));
        markers = vertices.map((v, index) => {
          const marker = L.marker(toMapLatLng(v), {
            draggable: true,
            icon: vertexIcon(),
            title: '顶点 ' + (index + 1)
          }).addTo(map);
          marker.on('drag', e => {
            vertices[index] = fromMapLatLng(e.target.getLatLng());
            drawShape();          // 拖动中只重画图形，不重建 marker，避免打断拖拽
            syncForm();
          });
          marker.on('dragend', () => {
            render();
            say('顶点已移动，记得点击“保存草稿”写入数据库。');
          });
          return marker;
        });
        syncForm();
      };

      map.on('click', e => {
        vertices.push(fromMapLatLng(e.latlng));
        render();
      });

      // 三个工具按钮：先克隆去掉 field.js 的监听，再绑 Leaflet 版本
      rebind('#centerEditor', () => {
        const lon = Number(lonInput && lonInput.value);
        const lat = Number(latInput && latInput.value);
        if (!Number.isFinite(lon) || !Number.isFinite(lat) ||
            Math.abs(lon) > 179.99 || Math.abs(lat) > 89.99) {
          say('请输入有效的视图中心经纬度。');
          return;
        }
        map.setView(toMapLatLng([lon, lat]), 15);
        say('已定位视图中心。');
      });

      rebind('#undoVertex', () => {
        vertices.pop();
        render();
      });

      rebind('#clearBoundary', () => {
        if (!confirm('清空当前未保存范围并重画？')) return;
        vertices = [];
        render();
      });

      // 作业区/分区参考边界
      const loadArea = async () => {
        if (!projectField || !areaField) return;
        const key = projectField.value + ':' + areaField.value;
        if (key === areaKey) return;
        areaKey = key;
        const version = ++areaVersion;

        if (areaLayer) { map.removeLayer(areaLayer); areaLayer = null; }

        if (!projectField.value || !areaField.value) {
          sayArea('请先在「基本信息」选择项目和区域 / 分区。');
          return;
        }
        sayArea('正在加载作业区 / 分区边界…');
        try {
          const query = new URLSearchParams({
            projectId: projectField.value,
            workAreaId: areaField.value
          });
          const ring = JSON.parse(await api(context + '/field/api/draft-area?' + query));
          if (version !== areaVersion) return;
          areaPoints = ring;

          areaLayer = L.polygon(ring.map(toMapLatLng), {
            color: '#c58b2f', weight: 3, dashArray: '10 7', fillOpacity: 0,
            interactive: false
          }).addTo(map);

          const bounds = L.latLngBounds(ring.map(toMapLatLng));
          if (bounds.isValid()) map.fitBounds(bounds.pad(0.15));
          sayArea('');
        } catch (error) {
          if (version !== areaVersion) return;
          areaKey = '';
          sayArea(error.message);
        }
      };

      const tab = $('[data-draft-tab=planEditor]');
      if (tab) tab.addEventListener('click', loadArea);

      loadArea();
      render();
    };

    whenVisible(host, mount);
  }

  // ==================================================================
  // 二、详情页：任务空间地图（只读）
  // ==================================================================
  function initDetailMap() {
    const section = $('[data-map-task]');
    const host = $('#fieldMapLeaflet');
    if (!section || !host) return;

    const svg = $('#fieldMap');
    const info = $('#mapInfo');
    const say = text => { if (info) info.textContent = text; };
    const taskId = section.dataset.mapTask;

    host.hidden = false;

    const mount = async () => {
      const d = await api(context + '/field/api/task?id=' + taskId);

      const boundary = JSON.parse(d.task.boundaryJson || '[]');
      const areaRing = JSON.parse(d.areaBoundary || '[]');
      const lines = (d.lines || []).map(l => ({
        name: l.name,
        points: JSON.parse(l.coordinatesJson || '[]')
      }));

      const anchor = boundary.length ? boundary[0]
          : areaRing.length ? areaRing[0] : [116.31, 40.01];

      // 容器已可见，尺寸正确
      const map = makeMap(host, toMapLatLng(anchor), 14);
      svg.style.display = 'none';

      const bounds = L.latLngBounds([]);

      // ---- 交互所需元素：只有草稿任务才能继续加点、画样线 ----
      const planForm = $('form[action$="/field/point/save"]');
      const lineField = $('#task-lines textarea[name=coordinatesJson]');
      const draftable = !!(d.task && d.task.status === 'DRAFT');
      const panelOf = el => (el ? el.closest('[data-detail-panel]') : null);
      const planVisible = () => !!(planForm && panelOf(planForm) && !panelOf(planForm).hidden);
      const lineEditing = () => !!(lineField && lineField.closest('details')
          && lineField.closest('details').open
          && panelOf(lineField) && !panelOf(lineField).hidden);

      // 样线草稿预览：折线 + 每个顶点的小圆点，避免第一个点点了没反应
      const draftLine = L.polyline([], {
        color: '#c58b2f', weight: 3, dashArray: '6 4', interactive: false
      }).addTo(map);
      const draftVertexLayer = L.layerGroup().addTo(map);
      const readLine = () => {
        try {
          const v = JSON.parse((lineField && lineField.value) || '[]');
          return Array.isArray(v) && v.every(p => Array.isArray(p) && p.length === 2
              && Number.isFinite(p[0]) && Number.isFinite(p[1])) ? v : [];
        } catch (_) {
          return [];
        }
      };
      const drawLineDraft = () => {
        if (!lineField) return;
        const points = readLine().map(toMapLatLng);
        draftLine.setLatLngs(points);
        draftVertexLayer.clearLayers();
        points.forEach(p => L.marker(p, {
          icon: vertexIcon(), interactive: false, keyboard: false
        }).addTo(draftVertexLayer));
      };
      if (lineField) {
        lineField.addEventListener('input', drawLineDraft);
        drawLineDraft();
      }

      // 计划点草稿标记：手输或点击后立即在图上预览
      let draftMarker = null;
      const showDraftPoint = () => {
        if (!planForm) return;
        const lon = Number(planForm.elements.longitude.value);
        const lat = Number(planForm.elements.latitude.value);
        if (!Number.isFinite(lon) || !Number.isFinite(lat)
            || Math.abs(lon) > 180 || Math.abs(lat) > 90) return;
        const latlng = toMapLatLng([lon, lat]);
        if (draftMarker) draftMarker.setLatLng(latlng);
        else draftMarker = L.marker(latlng, {
          icon: pointIcon('#c58b2f'), interactive: false, keyboard: false
        }).addTo(map);
      };
      if (planForm) {
        planForm.addEventListener('input', event => {
          if (['longitude', 'latitude'].includes(event.target.name)) showDraftPoint();
        });
        showDraftPoint();
      }

      // 到达核验：核验面板可见时，点地图或点计划点即填入核验表单
      const checkForm = $('#task-checks form[action$="/field/check"]');
      const pickingCheck = () => !!(checkForm && panelOf(checkForm) && !panelOf(checkForm).hidden);
      const beijingTime = date => new Date(date.getTime() + 8 * 3600000).toISOString().slice(0, 16);
      // 核验选点的草稿标记：点了地图要能看见点到哪了
      let checkMarker = null;
      const showCheckDraft = (lon, lat) => {
        const latlng = toMapLatLng([lon, lat]);
        if (checkMarker) {
          checkMarker.setLatLng(latlng);
          return;
        }
        checkMarker = L.marker(latlng, {
          icon: vertexIcon(), interactive: false, keyboard: false
        }).addTo(map);
        checkMarker.bindTooltip('核验位置', { direction: 'top', offset: [0, -10] });
      };

      const pickCheck = (lon, lat, pointId) => {
        if (!Number.isFinite(lon) || !Number.isFinite(lat)
            || Math.abs(lon) > 180 || Math.abs(lat) > 90) return;
        const fields = checkForm.elements;
        if (pointId && fields.pointId
            && Array.from(fields.pointId.options).some(option => option.value === pointId))
          fields.pointId.value = pointId;
        fields.longitude.value = Number(lon).toFixed(6);
        fields.latitude.value = Number(lat).toFixed(6);
        // 原来是 GPS 定位的，被地图选点覆盖后清空精度，避免来源与精度不一致
        if (fields.locationSource.value === 'GPS' && fields.accuracy) fields.accuracy.value = '';
        fields.locationSource.value = 'MANUAL';
        fields.locatedAt.value = beijingTime(new Date());
        const status = checkForm.querySelector('[data-location-status]');
        if (status) status.textContent = '';
        showCheckDraft(lon, lat);                 // 图上标出选定位置
        say('已填入地图坐标（图中标记处）。请补充精度和原因，提交后按人工定位例外处理。');
      };

      // 点击底图：核验选点 > 样线顶点 > 计划点坐标；坐标一律转回 WGS84
      map.on('click', event => {
        const wgs = fromMapLatLng(event.latlng);
        if (pickingCheck()) {
          pickCheck(wgs[0], wgs[1], null);
          return;
        }
        if (!draftable) return;
        if (lineEditing()) {
          const vertices = readLine();
          vertices.push([round6(wgs[0]), round6(wgs[1])]);
          lineField.value = JSON.stringify(vertices);
          drawLineDraft();
          say('已选 ' + vertices.length + ' 个样线顶点，填写名称后保存。');
          return;
        }
        if (planVisible()) {
          planForm.elements.longitude.value = round6(wgs[0]).toFixed(6);
          planForm.elements.latitude.value = round6(wgs[1]).toFixed(6);
          const details = planForm.closest('details');
          if (details) details.open = true;
          showDraftPoint();
          say('坐标已填入计划点表单，填写名称和顺序号后保存。');
        }
      });

      // 分区参考边界：金色虚线
      if (areaRing.length) {
        const layer = L.polygon(areaRing.map(toMapLatLng), {
          color: '#c58b2f', weight: 3, dashArray: '10 7', fillOpacity: 0
        }).addTo(map);
        layer.on('click', () => say('分区授权范围（参考边界，只读）'));
        areaRing.forEach(p => bounds.extend(toMapLatLng(p)));
      }

      // 任务执行边界
      if (boundary.length) {
        const layer = L.polygon(boundary.map(toMapLatLng), {
          color: '#0f766e', weight: 2, fillColor: '#0f766e', fillOpacity: 0.08
        }).addTo(map);
        layer.on('click', () => say('任务执行边界（发布时固化）'));
        boundary.forEach(p => bounds.extend(toMapLatLng(p)));
      }

      // 计划样线
      lines.forEach(line => {
        if (line.points.length < 2) return;
        const latlngs = line.points.map(toMapLatLng);
        const layer = L.polyline(latlngs, {
          color: '#0f766e', weight: 3, dashArray: '6 4'
        }).addTo(map);
        layer.on('click', () => say('样线：' + line.name));
        latlngs.forEach(p => bounds.extend(p));
      });

      // 计划点与核验点
      const marks = [
        ...(d.points || []).map(p => ({ ...p, kind: 'plan', label: p.name })),
        ...(d.checks || []).map(c => ({ ...c, kind: 'check', label: '核验#' + c.id }))
      ];
      marks.forEach(p => {
        const color = p.kind === 'plan' ? '#0f766e' : '#dc2626';
        const latlng = toMapLatLng([p.longitude, p.latitude]);
        // 草稿状态下计划点可拖动；拖动只回填表单，点“保存计划点”才写库
        const movable = draftable && p.kind === 'plan' && !!planForm;
        const marker = L.marker(latlng, {
          icon: pointIcon(color), title: p.label, draggable: movable
        }).addTo(map);
        marker.bindTooltip(esc(p.label), { direction: 'right', offset: [8, 0] });
        marker.on('click', () => {
          // 核验选点优先：点计划点即把该点带入核验表单
          if (pickingCheck() && p.kind === 'plan') {
            pickCheck(Number(p.longitude), Number(p.latitude), String(p.id));
            return;
          }
          say(p.label + ' · 经度 ' + Number(p.longitude).toFixed(6) +
              ' 纬度 ' + Number(p.latitude).toFixed(6) + ' WGS84');
        });
        if (movable) {
          marker.on('dragend', () => {
            const moved = fromMapLatLng(marker.getLatLng());
            ['name', 'sortNo', 'pointType', 'requiredFlag', 'arrivalRadius', 'minPhotos',
              'instructions'].forEach(k => {
              if (p[k] !== undefined && planForm.elements[k]) planForm.elements[k].value = p[k];
            });
            planForm.elements.longitude.value = moved[0].toFixed(6);
            planForm.elements.latitude.value = moved[1].toFixed(6);
            const details = planForm.closest('details');
            if (details) details.open = true;
            p.longitude = moved[0];
            p.latitude = moved[1];
            showDraftPoint();
            say('点位已移动，需点击“保存计划点”才会写入数据库。');
          });
        }
        bounds.extend(latlng);
      });

      if (bounds.isValid()) map.fitBounds(bounds.pad(0.15));
      say('共 ' + (d.points || []).length + ' 个计划点，' + lines.length + ' 条样线。');

      // 用地图缩放替换顶部的 SVG 缩放按钮
      all('[data-zoom]').forEach(button => {
        const fresh = button.cloneNode(true);
        button.replaceWith(fresh);
        fresh.addEventListener('click', () => {
          if (Number(fresh.dataset.zoom) > 1) map.zoomIn();
          else map.zoomOut();
        });
      });
      rebind('#mapReset', () => {
        if (bounds.isValid()) map.fitBounds(bounds.pad(0.15));
        else map.setView(toMapLatLng(anchor), 14);
      });

      window.addEventListener('resize', () => map.invalidateSize());
    };

    whenVisible(host, () => {
      mount().catch(error => {
        console.warn('[field-leaflet] 任务地图初始化失败，已回退SVG：', error);
        say('地图加载失败，已使用内置空间视图。');
        host.hidden = true;
        if (svg) svg.style.display = '';
      });
    });
  }

  // ==================================================================
  // 启动
  // ==================================================================
  try {
    initBoundaryEditor();
  } catch (error) {
    console.warn('[field-leaflet] 绘制范围初始化失败，已回退SVG：', error);
    const host = $('#boundaryEditorLeaflet');
    if (host) host.hidden = true;
    const svg = $('#boundaryEditor');
    if (svg) svg.style.display = '';
  }

  try {
    initDetailMap();
  } catch (error) {
    console.warn('[field-leaflet] 任务地图初始化失败，已回退SVG：', error);
    const host = $('#fieldMapLeaflet');
    if (host) host.hidden = true;
    const svg = $('#fieldMap');
    if (svg) svg.style.display = '';
  }
})();
