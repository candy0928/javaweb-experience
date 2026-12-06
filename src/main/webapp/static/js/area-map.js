/*
 * area-map.js —— 成员7：区域地图绘制（第一轮竖切）
 *
 * 职责：在地图上取点 → 生成 GeoJSON → 提交 /area/api/save → 回列表
 *
 * 两套渲染：
 *   ① 有 Leaflet 且瓦片能加载 → 真地图（高德底图）
 *   ② CDN 被拦 / 断网        → 内置 Canvas 画板（同样的取点、同样的 GeoJSON）
 * 两套共用同一份 state 和同一套几何计算，所以保存出来的数据完全一致。
 */
(function () {
    'use strict';

    var contextEl = document.getElementById('area-editor-context') || document.body;
    var CTX = contextEl.getAttribute('data-ctx') || '';
    var mapEl = document.getElementById('map');
    var statEl = document.getElementById('stat');
    var tipEl = document.getElementById('modeTip');

    /* 新建 / 编辑 / 新建分区：同一个页面三用，靠 body 上的 data-mode 区分 */
    var MODE = contextEl.getAttribute('data-mode') || 'new';
    var AREA_ID = contextEl.getAttribute('data-area-id') || '';
    var PARENT_ID = contextEl.getAttribute('data-parent-id') || '';
    var isZone = (MODE === 'zone');

    /** 父区轮廓（分区模式才有），只用来当"参考框"，不参与提交 */
    var parentOutline = [];
    /** 父区是圆形时单独记圆心/半径：Leaflet 下直接画真圆，比 64 边形更准也更稳 */
    var parentCircle = null;
    /** 父区边界没取到（父区未绘制/数据异常）——页面上要提示，别让用户盲画 */
    var parentMissing = false;

    /* 画布模式的经纬度范围（北京周边），线性映射到像素 */
    var BBOX = { minLng: 115.20, maxLng: 116.80, minLat: 39.60, maxLat: 40.80 };

    var state = {
        type: 'POLYGON',   // POLYGON / RECTANGLE / CIRCLE
        points: [],        // [[lng, lat], ...] 多边形或矩形的顶点
        center: null,      // 圆心 [lng, lat]
        radiusM: 0,
        rectFirst: null    // 矩形第一下点击的角
    };

    var useLeaflet = !!window.L;
    var map = null, layerGroup = null, canvas = null, cctx = null;

    /* ==================== 几何工具 ==================== */

    function metersPerLng(lat) {
        return 6378137.0 * Math.cos(lat * Math.PI / 180) * Math.PI / 180;
    }
    var M_PER_LAT = 6378137.0 * Math.PI / 180;

    /** 两点球面距离（米） */
    function distM(a, b) {
        var R = 6378137.0;
        var dLat = (b[1] - a[1]) * Math.PI / 180;
        var dLng = (b[0] - a[0]) * Math.PI / 180;
        var la1 = a[1] * Math.PI / 180, la2 = b[1] * Math.PI / 180;
        var h = Math.sin(dLat / 2) * Math.sin(dLat / 2) +
                Math.cos(la1) * Math.cos(la2) * Math.sin(dLng / 2) * Math.sin(dLng / 2);
        return 2 * R * Math.asin(Math.min(1, Math.sqrt(h)));
    }

    /** 多边形面积（平方米）：投影到米制平面后鞋带公式 */
    function areaOf(pts) {
        if (!pts || pts.length < 3) { return 0; }
        var latSum = 0, i;
        for (i = 0; i < pts.length; i++) { latSum += pts[i][1]; }
        var lat0 = latSum / pts.length;
        var mx = metersPerLng(lat0), my = M_PER_LAT;
        var sum = 0;
        for (i = 0; i < pts.length; i++) {
            var p = pts[i], q = pts[(i + 1) % pts.length];
            sum += (p[0] * mx) * (q[1] * my) - (q[0] * mx) * (p[1] * my);
        }
        return Math.abs(sum) / 2;
    }

    /** 圆 → 64 边形，保证「圆形区域也有 GeoJSON 边界」 */
    function circleRing(center, radiusM, n) {
        n = n || 64;
        var pts = [];
        // metersPerLng / M_PER_LAT 已经是「每度多少米」，半径除以它就直接是度数，
        // 不要再乘 180/π（之前踩过这个坑，圆会大 57 倍）
        var dLat = radiusM / M_PER_LAT;
        var dLng = radiusM / metersPerLng(center[1]);
        for (var i = 0; i < n; i++) {
            var t = Math.PI * 2 * i / n;
            pts.push([center[0] + dLng * Math.cos(t), center[1] + dLat * Math.sin(t)]);
        }
        return pts;
    }

    /** 当前应提交的顶点数组 */
    function currentPoints() {
        if (state.type === 'CIRCLE') {
            return (state.center && state.radiusM > 0) ? circleRing(state.center, state.radiusM, 64) : [];
        }
        return state.points || [];
    }

    function toGeoJson(pts) {
        if (pts.length < 3) { return null; }
        var ring = [];
        for (var i = 0; i < pts.length; i++) {
            ring.push([round6(pts[i][0]), round6(pts[i][1])]);
        }
        ring.push([round6(pts[0][0]), round6(pts[0][1])]);   // GeoJSON 要求首尾闭合
        return JSON.stringify({ type: 'Polygon', coordinates: [ring] });
    }

    function round6(v) {
        return Math.round(v * 1e6) / 1e6;
    }

    function centerOf(pts) {
        if (!pts.length) { return null; }
        var sx = 0, sy = 0;
        for (var i = 0; i < pts.length; i++) { sx += pts[i][0]; sy += pts[i][1]; }
        return [sx / pts.length, sy / pts.length];
    }

    function fmtArea(m2) {
        if (!m2 || m2 <= 0) { return '-'; }
        if (m2 < 10000) { return m2.toFixed(0) + ' ㎡'; }
        return (m2 / 10000).toFixed(2) + ' 公顷';
    }

    /* ==================== 取点 ==================== */

    function addPoint(lng, lat) {
        if (state.type === 'CIRCLE') {
            if (!state.center) {
                state.center = [lng, lat];
                state.radiusM = 0;
            } else if (state.radiusM > 0) {
                // 已经画好一个圆，再点就是重设圆心
                state.center = [lng, lat];
                state.radiusM = 0;
            } else {
                state.radiusM = distM(state.center, [lng, lat]);
            }
        } else if (state.type === 'RECTANGLE') {
            if (!state.rectFirst) {
                state.rectFirst = [lng, lat];
                state.points = [[lng, lat]];
            } else {
                var a = state.rectFirst;
                state.points = [
                    [a[0], a[1]],
                    [lng, a[1]],
                    [lng, lat],
                    [a[0], lat]
                ];
                state.rectFirst = null;
            }
        } else {
            state.points.push([lng, lat]);
        }
        render();
    }

    function undo() {
        if (state.type === 'CIRCLE') {
            state.center = null;
            state.radiusM = 0;
        } else if (state.type === 'RECTANGLE') {
            state.rectFirst = null;
            state.points = [];
        } else if (state.points.length) {
            state.points.pop();
        }
        render();
    }

    function clearAll() {
        state.points = [];
        state.center = null;
        state.radiusM = 0;
        state.rectFirst = null;
        render();
    }

    /* ==================== 渲染 ==================== */

    function render() {
        if (useLeaflet) { renderLeaflet(); } else { renderCanvas(); }
        updateStat();
    }

    function updateStat() {
        var pts = currentPoints();
        var area = areaOf(pts);
        var txt;
        if (state.type === 'CIRCLE') {
            if (!state.center) {
                txt = '还没定圆心：点地图第一下';
            } else if (!state.radiusM) {
                txt = '圆心已定，再点一下确定半径';
            } else {
                txt = '圆心 (' + state.center[0].toFixed(5) + ', ' + state.center[1].toFixed(5) +
                      ')　半径 ' + state.radiusM.toFixed(0) + ' 米　面积约 ' + fmtArea(area);
            }
        } else if (state.type === 'RECTANGLE') {
            if (!state.points.length) {
                txt = '点两下画矩形：第一下定一个角';
            } else if (state.points.length < 4) {
                txt = '已定一个角，再点一下确定对角';
            } else {
                txt = '矩形已画好：4 个顶点，面积约 ' + fmtArea(area);
            }
        } else {
            txt = '已取 ' + state.points.length + ' 个点' +
                  (state.points.length >= 3 ? '，面积约 ' + fmtArea(area) : '（至少 3 个点才能保存）');
        }
        statEl.textContent = txt;
    }

    // 项目内部坐标一律存 [经度, 纬度]（GeoJSON / 数据库 / 算面积都是这个顺序），
    // 而 Leaflet 的 API 要 [纬度, 经度]，所以往地图上画之前必须转一次，否则 116.35 会被当成纬度。
    function ll(p) { return [p[1], p[0]]; }
    function llRing(pts) {
        var out = [], i;
        for (i = 0; i < pts.length; i++) { out.push([pts[i][1], pts[i][0]]); }
        return out;
    }

    function renderLeaflet() {
        layerGroup.clearLayers();

        // 分区模式：先把父区轮廓画出来（红色虚线），让用户看得见"边界在哪"
        // 统一包 try/catch：父区参考框画失败不能拖累后面的"画点/连线"，否则用户会以为画板坏了
        try {
            if (parentCircle) {
                // 圆形父区直接画圆：半径是米，视觉上和库里存的 800m 完全一致
                // 注意：Leaflet 的 LatLng 顺序是 [纬度, 经度]，而 parentCircle.center / parentOutline
                // 存的是 [经度, 纬度]，直接传会把 116.35 当成纬度（>90 非法），Leaflet 抛异常。
                L.circle([parentCircle.center[1], parentCircle.center[0]], {
                    radius: parentCircle.radiusM,
                    color: '#c0392b', weight: 1.5, dashArray: '6 4',
                    fillColor: '#c0392b', fillOpacity: .05, interactive: false
                }).addTo(layerGroup);
            } else if (parentOutline.length >= 3) {
                L.polygon(parentOutline.map(function (p) { return [p[1], p[0]]; }), {
                    color: '#c0392b', weight: 1.5, dashArray: '6 4',
                    fillColor: '#c0392b', fillOpacity: .06, interactive: false
                }).addTo(layerGroup);
            }
        } catch (e) {
            parentMissing = true;
            if (window.console) { console.error('[分区] 父区参考框绘制失败', e); }
        }

        if (state.type === 'CIRCLE') {
            if (state.center) {
                if (state.radiusM > 0) {
                    L.circle(ll(state.center), {
                        radius: state.radiusM, color: '#2f7d63', weight: 2,
                        fillColor: '#2f7d63', fillOpacity: .18, interactive: false
                    }).addTo(layerGroup);
                    L.circleMarker(ll(state.center), {
                        radius: 4, color: '#2f7d63', fillColor: '#fff', fillOpacity: 1, interactive: false
                    }).addTo(layerGroup);
                } else {
                    L.circleMarker(ll(state.center), {
                        radius: 5, color: '#2f7d63', fillColor: '#fff', fillOpacity: 1, interactive: false
                    }).addTo(layerGroup);
                }
            }
        } else {
            if (state.points.length >= 2) {
                L.polyline(llRing(state.points), { color: '#2f7d63', weight: 2, interactive: false }).addTo(layerGroup);
            }
            if (state.points.length >= 3) {
                L.polygon(llRing(state.points), {
                    color: '#2f7d63', weight: 2, fillColor: '#2f7d63',
                    fillOpacity: .18, interactive: false
                }).addTo(layerGroup);
            }
            for (var i = 0; i < state.points.length; i++) {
                L.circleMarker(ll(state.points[i]), {
                    radius: 4, color: '#2f7d63', fillColor: '#fff', fillOpacity: 1, interactive: false
                }).addTo(layerGroup);
            }
        }
    }

    function toPx(lng, lat) {
        var w = canvas.width, h = canvas.height;
        return [
            (lng - BBOX.minLng) / (BBOX.maxLng - BBOX.minLng) * w,
            (1 - (lat - BBOX.minLat) / (BBOX.maxLat - BBOX.minLat)) * h
        ];
    }

    function toLngLat(px, py) {
        var w = canvas.width, h = canvas.height;
        return [
            BBOX.minLng + px / w * (BBOX.maxLng - BBOX.minLng),
            BBOX.minLat + (1 - py / h) * (BBOX.maxLat - BBOX.minLat)
        ];
    }

    function renderCanvas() {
        var w = canvas.width, h = canvas.height;
        cctx.clearRect(0, 0, w, h);

        // 底色 + 网格（每 0.2°，最后一行是图注）
        cctx.fillStyle = '#eaf1ee';
        cctx.fillRect(0, 0, w, h);
        cctx.strokeStyle = '#cfe0d8';
        cctx.lineWidth = 1;
        cctx.font = '11px sans-serif';
        cctx.fillStyle = '#6b8378';
        var lngStep = 0.2, latStep = 0.2, i;
        for (i = BBOX.minLng; i <= BBOX.maxLng + 1e-9; i += lngStep) {
            var p = toPx(i, BBOX.minLat);
            cctx.beginPath(); cctx.moveTo(p[0], 0); cctx.lineTo(p[0], h); cctx.stroke();
            cctx.fillText(i.toFixed(1) + '°E', p[0] + 2, h - 6);
        }
        for (i = BBOX.minLat; i <= BBOX.maxLat + 1e-9; i += latStep) {
            var q = toPx(BBOX.minLng, i);
            cctx.beginPath(); cctx.moveTo(0, q[1]); cctx.lineTo(w, q[1]); cctx.stroke();
            cctx.fillText(i.toFixed(1) + '°N', 4, q[1] - 4);
        }

        // 分区模式：先画父区轮廓（红色虚线），当前正在画的形状压在上面
        if (parentOutline.length >= 3) {
            cctx.beginPath();
            var pp = toPx(parentOutline[0][0], parentOutline[0][1]);
            cctx.moveTo(pp[0], pp[1]);
            for (i = 1; i < parentOutline.length; i++) {
                var pq = toPx(parentOutline[i][0], parentOutline[i][1]);
                cctx.lineTo(pq[0], pq[1]);
            }
            cctx.closePath();
            cctx.fillStyle = 'rgba(192,57,43,.06)';
            cctx.fill();
            cctx.strokeStyle = '#c0392b';
            cctx.lineWidth = 1.5;
            if (cctx.setLineDash) { cctx.setLineDash([6, 4]); }
            cctx.stroke();
            if (cctx.setLineDash) { cctx.setLineDash([]); }
        }

        // 已有的区域（从服务端带过来的）不强求画，这里只画当前正在画的图形
        var pts = currentPoints();
        if (pts.length >= 3) {
            cctx.beginPath();
            var s = toPx(pts[0][0], pts[0][1]);
            cctx.moveTo(s[0], s[1]);
            for (i = 1; i < pts.length; i++) {
                var t = toPx(pts[i][0], pts[i][1]);
                cctx.lineTo(t[0], t[1]);
            }
            cctx.closePath();
            cctx.fillStyle = 'rgba(47,125,99,.20)';
            cctx.fill();
            cctx.strokeStyle = '#2f7d63';
            cctx.lineWidth = 2;
            cctx.stroke();
        } else {
            // 顶点不足 3 个时也要连线，让用户看到自己在画什么
            if (pts.length === 2) {
                cctx.beginPath();
                var a = toPx(pts[0][0], pts[0][1]), b = toPx(pts[1][0], pts[1][1]);
                cctx.moveTo(a[0], a[1]); cctx.lineTo(b[0], b[1]);
                cctx.strokeStyle = '#2f7d63'; cctx.lineWidth = 2; cctx.stroke();
            }
        }

        // 顶点
        for (i = 0; i < pts.length; i++) {
            var v = toPx(pts[i][0], pts[i][1]);
            cctx.beginPath();
            cctx.arc(v[0], v[1], 4, 0, Math.PI * 2);
            cctx.fillStyle = '#fff';
            cctx.fill();
            cctx.strokeStyle = '#2f7d63';
            cctx.lineWidth = 2;
            cctx.stroke();
        }

        // 提示水印
        cctx.fillStyle = 'rgba(47,93,81,.55)';
        cctx.font = '13px sans-serif';
        cctx.fillText('内置画板（未能加载在线地图）· 点击取点 · 范围 115.2~116.8°E / 39.6~40.8°N', 10, 20);
    }

    /* ==================== 初始化 ==================== */

    function initLeaflet() {
        map = L.map('map', { zoomControl: true }).setView([40.15, 116.10], 10);
        L.tileLayer('https://webrd0{s}.is.autonavi.com/appmaptile?lang=zh_cn&size=1&scale=1&style=8&x={x}&y={y}&z={z}', {
            subdomains: ['1', '2', '3', '4'],
            maxZoom: 18,
            attribution: '底图 © 高德地图'
        }).addTo(map);
        layerGroup = L.layerGroup().addTo(map);
        map.on('click', function (e) {
            addPoint(e.latlng.lng, e.latlng.lat);
        });
    }

    function initCanvas() {
        canvas = document.createElement('canvas');
        canvas.id = 'drawCanvas';
        mapEl.appendChild(canvas);
        cctx = canvas.getContext('2d');

        function resize() {
            var rect = mapEl.getBoundingClientRect();
            canvas.width = Math.max(320, Math.floor(rect.width));
            canvas.height = Math.max(320, Math.floor(rect.height));
            renderCanvas();
        }
        window.addEventListener('resize', resize);
        resize();

        canvas.addEventListener('click', function (e) {
            var r = canvas.getBoundingClientRect();
            var p = toLngLat(e.clientX - r.left, e.clientY - r.top);
            addPoint(p[0], p[1]);
        });
    }

    function updateTip() {
        var prefix = isZone ? '【分区】必须画在红色虚线范围内，超出会被服务端拒绝。' : '';
        if (isZone && parentMissing) {
            prefix = '⚠ 没有取到所属区域的边界，地图上看不到参考范围（可能是父区未绘制边界）。' + prefix;
        }
        if (state.type === 'POLYGON') {
            tipEl.textContent = prefix + '多边形：在地图上依次点击取点，至少 3 个，点「保存' + (isZone ? '分区' : '区域') + '」提交。';
        } else if (state.type === 'RECTANGLE') {
            tipEl.textContent = prefix + '矩形：点两下，第一下确定一个角，第二下确定对角。';
        } else {
            tipEl.textContent = prefix + '圆形：点一下定圆心，第二下决定半径；半径画好后可以点「撤销」重画。';
        }
    }

    /* ==================== 编辑模式：回填已有区域 ==================== */

    /** 读 body 上的 data-* （JSP 用 c:out 转义过，浏览器取出来已是原文） */
    function attr(name) {
        return contextEl.getAttribute('data-' + name);
    }

    function num(v) {
        var n = parseFloat(v);
        return isNaN(n) ? null : n;
    }

    /** 把 GeoJSON 的 coordinates[0] 还原成 [[lng,lat], ...]，去掉末尾闭合点 */
    function pointsFromGeoJson(text) {
        if (!text) { return []; }
        var obj;
        try { obj = JSON.parse(text); } catch (ignored) { return []; }
        var ring = obj && obj.coordinates && obj.coordinates[0];
        if (!ring || !ring.length) { return []; }
        var pts = [];
        for (var i = 0; i < ring.length; i++) {
            if (ring[i] && ring[i].length >= 2) { pts.push([ring[i][0], ring[i][1]]); }
        }
        // GeoJSON 首尾闭合：第一个点等于最后一个点时去掉尾巴，否则撤销会先"删掉"重复点
        if (pts.length > 1) {
            var a = pts[0], b = pts[pts.length - 1];
            if (a[0] === b[0] && a[1] === b[1]) { pts.pop(); }
        }
        return pts;
    }

    function loadExisting() {
        if (MODE !== 'edit') { return; }

        var nameEl = document.getElementById('areaName');
        if (nameEl) { nameEl.value = attr('area-name') || ''; }

        var type = attr('area-type') || 'POLYGON';
        state.type = type;
        var radios = document.getElementsByName('boundaryType');
        for (var i = 0; i < radios.length; i++) {
            radios[i].checked = (radios[i].value === type);
        }

        if (type === 'CIRCLE') {
            var lng = num(attr('area-lng')), lat = num(attr('area-lat'));
            state.center = (lng !== null && lat !== null) ? [lng, lat] : null;
            state.radiusM = num(attr('area-radius')) || 0;
            // 圆形半径依赖圆心，圆心缺失时退回用 GeoJSON 顶点估算
            if (!state.center) {
                var pts = pointsFromGeoJson(attr('area-geojson'));
                state.center = centerOf(pts);
            }
        } else {
            state.points = pointsFromGeoJson(attr('area-geojson'));
        }

        render();
        updateTip();
    }

    /* ==================== 分区模式：回填父区轮廓 ==================== */

    /**
     * 把父区的边界取出来当参考框。
     *
     * 圆形父区库里没有 GeoJSON（只存圆心+半径），所以这里按 64 边形现算，
     * 算法和保存圆形区域时完全一致，画出来的范围才和真值对得上。
     */
    function loadParentOutline() {
        if (!isZone) { return; }
        var type = attr('parent-type') || 'POLYGON';
        if (type === 'CIRCLE') {
            var lng = num(attr('parent-lng')), lat = num(attr('parent-lat')), r = num(attr('parent-radius'));
            if (lng !== null && lat !== null && r > 0) {
                parentCircle = { center: [lng, lat], radiusM: r };
                parentOutline = circleRing([lng, lat], r, 64);
            } else {
                parentOutline = pointsFromGeoJson(attr('parent-geojson'));
            }
        } else {
            parentOutline = pointsFromGeoJson(attr('parent-geojson'));
        }

        if (!parentCircle && parentOutline.length < 3) {
            parentMissing = true;   // 取不到父区边界：页面上要明确提示，别让用户盲画
        }

        if (!useLeaflet || !map) { return; }
        var bounds = null;
        if (parentCircle) {
            var c = parentCircle.center;
            var dLat = parentCircle.radiusM / M_PER_LAT;
            var dLng = parentCircle.radiusM / metersPerLng(c[1]);
            bounds = L.latLngBounds([[c[1] - dLat, c[0] - dLng], [c[1] + dLat, c[0] + dLng]]);
        } else if (parentOutline.length >= 3) {
            bounds = L.latLngBounds(parentOutline.map(function (p) { return [p[1], p[0]]; }));
        }
        if (bounds) {
            // pad(0.6)：父区只占视野中间一块，四周留出画图空间
            map.fitBounds(bounds.pad(0.6));
        }
    }

    /* ==================== 保存 ==================== */

    function getVal(id) {
        var el = document.getElementById(id);
        return el ? el.value : '';
    }

    function save() {
        var name = (getVal('areaName') || '').replace(/^\s+|\s+$/g, '');
        if (!name) {
            alert('请先填写区域名称');
            document.getElementById('areaName').focus();
            return;
        }
        var pts = currentPoints();
        if (state.type === 'CIRCLE') {
            if (!state.center) { alert('请先在地图上点击确定圆心'); return; }
            if (!(state.radiusM > 0)) { alert('请再点一下地图确定半径'); return; }
        } else if (pts.length < 3) {
            alert('边界至少需要 3 个点，当前只有 ' + pts.length + ' 个');
            return;
        }

        var geojson = toGeoJson(pts);
        if (!geojson) { alert('边界数据生成失败，请重新绘制'); return; }

        var c = (state.type === 'CIRCLE') ? state.center : centerOf(pts);
        var payload = {
            areaName: name,
            boundaryType: state.type,
            boundaryGeojson: geojson,
            centerLng: round6(c[0]),
            centerLat: round6(c[1]),
            radiusM: (state.type === 'CIRCLE') ? Math.round(state.radiusM * 100) / 100 : null
        };
        if (isZone) {
            // 分区：归属由服务端从父区继承，这里不传 orgId/projectId，免得传错被拦
            payload.parentId = parseInt(PARENT_ID, 10);
        } else {
            // 单位由后端按数据范围下发：单位管理者是隐藏域（只有本单位），超管是下拉。
            // 拿不到就直接拦，不要兜底成 1——兜底会把区域建到别的单位去。
            var orgIdVal = parseInt(getVal('orgId'), 10);
            if (!orgIdVal) { alert('没能确定所属单位，请刷新页面后重试'); return; }
            payload.orgId = orgIdVal;
            payload.projectId = getVal('projectId') ? parseInt(getVal('projectId'), 10) : null;
        }
        if (MODE === 'edit') {
            // 只带 id：编码 / 版本号 / 状态都由服务端决定，前端传了也不采信
            payload.id = parseInt(AREA_ID, 10);
        }

        var btn = document.getElementById('btnSave');
        var btnText = (MODE === 'edit') ? '保存修改' : (isZone ? '保存分区' : '保存区域');
        var url = CTX + (MODE === 'edit' ? '/area/api/update'
                                      : (isZone ? '/area/api/zone/save' : '/area/api/save'));
        btn.disabled = true;
        btn.textContent = '保存中…';

        var xhr = new XMLHttpRequest();
        xhr.open('POST', url, true);
        xhr.setRequestHeader('Content-Type', 'application/json;charset=UTF-8');
        xhr.setRequestHeader('X-Requested-With', 'XMLHttpRequest');
        xhr.onreadystatechange = function () {
            if (xhr.readyState !== 4) { return; }
            btn.disabled = false;
            btn.textContent = btnText;
            var res = null;
            try { res = JSON.parse(xhr.responseText); } catch (ignore) { }
            if (!res) {
                alert('保存失败：服务端没有返回 JSON（HTTP ' + xhr.status + '）\n' + xhr.responseText);
                return;
            }
            if (res.code === 0) {
                var head = (MODE === 'edit') ? '修改已保存：'
                         : (isZone ? '分区已创建：' : '保存成功：');
                alert(head + res.data.areaCode + '　' + res.data.areaName +
                      '\n面积约 ' + fmtArea(res.data.areaSize) + '，当前第 ' + res.data.versionNo + ' 版，即将返回列表');
                window.location.href = CTX + '/area/list?pageNum=1&pageSize=10';
            } else {
                alert('保存失败：' + res.message);
            }
        };
        xhr.send(JSON.stringify(payload));
    }

    /* ==================== 事件绑定 ==================== */

    (function bind() {
        var radios = document.getElementsByName('boundaryType');
        for (var i = 0; i < radios.length; i++) {
            radios[i].addEventListener('change', function () {
                state.type = this.value;
                clearAll();
                updateTip();
            });
        }
        document.getElementById('btnUndo').addEventListener('click', undo);
        document.getElementById('btnClear').addEventListener('click', clearAll);
        document.getElementById('btnSave').addEventListener('click', save);
    })();

    if (useLeaflet) {
        try {
            initLeaflet();
        } catch (e) {
            useLeaflet = false;
            initCanvas();
        }
    } else {
        initCanvas();
    }
    loadExisting();       // 编辑模式：把库里的边界回填到地图上
    loadParentOutline();  // 分区模式：把父区轮廓画出来当参考
    updateTip();
    render();
})();
