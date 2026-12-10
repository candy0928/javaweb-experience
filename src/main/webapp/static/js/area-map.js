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
    var rangeEl = document.getElementById('rangeStat');
    var coordEl = document.getElementById('coordTip');
    var srcEl = document.getElementById('coordSource');
    var lngEl = document.getElementById('centerLng');
    var latEl = document.getElementById('centerLat');

    /**
     * 位置来源：页面要能说清"当前中心经纬度是怎么来的"。
     * 三种情况分开报：从数据库读出来的已保存边界 / 地图上点或拖出来的 / 手输数字后定位的。
     */
    function setSource(src) {
        if (!srcEl) { return; }
        srcEl.textContent = 'WGS84，' + src;
    }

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
    var map = null, layerGroup = null, graticuleLayer = null, canvas = null, cctx = null;

    /**
     * 是否有未保存的改动：拖完顶点、手输完坐标一刷新就全丢，演示时最容易翻车。
     * 只用来在关页面/刷新时提醒，不参与提交逻辑。
     */
    var dirty = false;
    function markDirty() { dirty = true; }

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

    /* ==================== 经纬度范围与光标读数 ==================== */

    /** 一组顶点 [lng,lat] 的外包矩形；空数组返回 null */
    function bboxOf(pts) {
        if (!pts || !pts.length) { return null; }
        var b = {
            minLng: pts[0][0], maxLng: pts[0][0],
            minLat: pts[0][1], maxLat: pts[0][1]
        };
        for (var i = 1; i < pts.length; i++) {
            if (pts[i][0] < b.minLng) { b.minLng = pts[i][0]; }
            if (pts[i][0] > b.maxLng) { b.maxLng = pts[i][0]; }
            if (pts[i][1] < b.minLat) { b.minLat = pts[i][1]; }
            if (pts[i][1] > b.maxLat) { b.maxLat = pts[i][1]; }
        }
        return b;
    }

    /** 范围文案：经纬度 + 实际尺寸（米制），别人拿这个范围就能去画任务范围了 */
    function fmtRange(b) {
        if (!b) { return '-'; }
        var midLat = (b.minLat + b.maxLat) / 2;
        var wM = (b.maxLng - b.minLng) * metersPerLng(midLat);
        var hM = (b.maxLat - b.minLat) * M_PER_LAT;
        var size = (wM >= 1000 || hM >= 1000)
            ? (wM / 1000).toFixed(2) + ' × ' + (hM / 1000).toFixed(2) + ' 公里'
            : wM.toFixed(0) + ' × ' + hM.toFixed(0) + ' 米';
        return b.minLng.toFixed(5) + '~' + b.maxLng.toFixed(5) + '°E　' +
               b.minLat.toFixed(5) + '~' + b.maxLat.toFixed(5) + '°N（' + size + '）';
    }

    /**
     * 把范围写到左侧面板。
     *
     * 分区模式下额外显示所属区域的范围——成员8 反馈"选了分区却不知道分区在哪、
     * 画任务范围只能盲画"，根因就是页面上从来没把这块地的经纬度写出来。
     */
    function updateRange() {
        if (!rangeEl) { return; }
        var txt = fmtRange(bboxOf(currentPoints()));
        if (isZone && parentOutline.length >= 3) {
            txt += '　｜　所属区域：' + fmtRange(bboxOf(parentOutline));
        }
        rangeEl.textContent = txt;
    }

    /** 光标实时经纬度：画的时候能看着数走，不用凭感觉点 */
    function updateCoord(lng, lat) {
        if (!coordEl || !isFinite(lng) || !isFinite(lat)) { return; }
        coordEl.textContent = lng.toFixed(6) + '°E, ' + lat.toFixed(6) + '°N';
    }

    /** 把范围文本复制走：成员8 画任务范围时要的正是这几个数 */
    function copyRange() {
        var b = bboxOf(currentPoints());
        if (!b) { alert('还没画出边界，没有范围可复制'); return; }
        var txt = '经度 ' + b.minLng.toFixed(5) + '~' + b.maxLng.toFixed(5) + '°E，' +
                  '纬度 ' + b.minLat.toFixed(5) + '~' + b.maxLat.toFixed(5) + '°N';
        var done = function () { alert('已复制：\n' + txt); };
        var fallback = function () {
            // 内网 http 下 navigator.clipboard 可能不可用，退回 textarea + execCommand
            var ta = document.createElement('textarea');
            ta.value = txt;
            ta.style.position = 'fixed';
            ta.style.left = '-9999px';
            document.body.appendChild(ta);
            ta.select();
            try { document.execCommand('copy'); done(); } catch (e) { alert(txt); }
            document.body.removeChild(ta);
        };
        if (navigator.clipboard && navigator.clipboard.writeText) {
            navigator.clipboard.writeText(txt).then(done, fallback);
        } else {
            fallback();
        }
    }

    /* ==================== 中心经纬度（数字 ↔ 地图 双向同步） ==================== */

    /** 当前图形的中心：圆形取圆心；多边形/矩形取顶点平均（与服务端 centerOf 同算法） */
    function currentCenter() {
        if (state.type === 'CIRCLE') { return state.center; }
        return centerOf(state.points);
    }

    /**
     * 地图 → 数字：画完、拖完、清空后把中心回填到输入框。
     * 用户正在输入框里打字时不覆盖（否则光标会被抢走）。
     */
    function syncCenterInputs(force) {
        if (!lngEl || !latEl) { return; }
        var typing = (document.activeElement === lngEl || document.activeElement === latEl);
        if (typing && !force) { return; }
        var c = currentCenter();
        if (!c) {
            if (!typing || force) { lngEl.value = ''; latEl.value = ''; }
            return;
        }
        lngEl.value = c[0].toFixed(6);
        latEl.value = c[1].toFixed(6);
    }

    function warnCenter(msg) {
        var tip = document.getElementById('centerTip');
        if (tip) { tip.textContent = msg; }
    }

    /** 把多边形/矩形整体平移，使中心落到 target；任一点越界就整单放弃 */
    function shiftPoints(target) {
        var c = centerOf(state.points);
        if (!c) { return false; }
        var dx = target[0] - c[0], dy = target[1] - c[1], moved = [], i;
        for (i = 0; i < state.points.length; i++) {
            var p = state.points[i];
            var q = [p[0] + dx, p[1] + dy];
            if (q[0] < -180 || q[0] > 180 || q[1] < -90 || q[1] > 90) { return false; }
            moved.push([round6(q[0]), round6(q[1])]);
        }
        state.points = moved;
        if (state.rectFirst) {
            // 矩形只点下一个角的情况：第一角跟着平移，第二下点击仍然成立
            state.rectFirst = [round6(state.rectFirst[0] + dx), round6(state.rectFirst[1] + dy)];
        }
        return true;
    }

    /** 数字 → 地图：手输中心点后定位。圆形改圆心、多边形/矩形整体平移、空图形只移视野 */
    function applyCenterInput() {
        if (!lngEl || !latEl) { return; }
        var lng = parseFloat(lngEl.value), lat = parseFloat(latEl.value);
        if (isNaN(lng) || isNaN(lat)) {
            alert('请把经度和纬度都填上（十进制度，如 115.494000 / 40.517000）');
            syncCenterInputs(true);
            return;
        }
        if (lng < -180 || lng > 180) {
            alert('经度超出范围：应在 -180 ~ 180 之间，当前 ' + lng);
            syncCenterInputs(true);
            return;
        }
        if (lat < -90 || lat > 90) {
            alert('纬度超出范围：应在 -90 ~ 90 之间，当前 ' + lat);
            syncCenterInputs(true);
            return;
        }
        // 6 位小数 ≈ 0.1 米，和数据库 DECIMAL(10,6) 对齐；多给的位直接四舍五入
        var target = [round6(lng), round6(lat)];

        if (state.type === 'CIRCLE') {
            state.center = target;   // 半径保留：圆心搬家 = 圆整体平移
        } else if (state.points.length >= 3) {
            if (!shiftPoints(target)) {
                alert('平移后会有顶点超出经纬度允许范围，已取消。请换个中心点或缩小图形。');
                syncCenterInputs(true);
                return;
            }
        } else if (state.points.length === 1) {
            state.points = [target];
            if (state.type === 'RECTANGLE') { state.rectFirst = target; }
        }

        if (useLeaflet && map) {
            map.panTo(ll(target));
            if (!state.points.length && !state.center) { map.setView(ll(target), map.getZoom()); }
        } else if (!useLeaflet) {
            // 内置画板视野固定在北京周边，落在视野外的点要明确提示，别让用户以为没生效
            if (target[0] < BBOX.minLng || target[0] > BBOX.maxLng ||
                target[1] < BBOX.minLat || target[1] > BBOX.maxLat) {
                warnCenter('⚠ 该坐标不在内置画板视野（115.2~116.8°E / 39.6~40.8°N）内，画板上看不到');
            }
        }

        if (state.type === 'CIRCLE' || state.points.length) {
            markDirty();   // 只有真的改了图形才标脏；空图形只移动视野不算改动
        }
        render();
        syncCenterInputs(true);
        setSource('手工输入');
        warnCenter('已定位到 ' + target[0].toFixed(6) + '°E, ' + target[1].toFixed(6) + '°N' +
                   (state.type === 'CIRCLE' ? '（圆心已移动，半径不变）' : ''));
    }

    /** 重置：放弃输入框里的改动，恢复成图形真实中心 */
    function resetCenterInput() {
        syncCenterInputs(true);
        warnCenter('已恢复为当前图形的实际中心');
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
        markDirty();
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
        markDirty();
        render();
    }

    function clearAll() {
        state.points = [];
        state.center = null;
        state.radiusM = 0;
        state.rectFirst = null;
        markDirty();
        render();
    }

    /* ==================== 渲染 ==================== */

    function render() {
        if (useLeaflet) { renderLeaflet(); } else { renderCanvas(); }
        updateStat();
        updateRange();
        syncCenterInputs(false);   // 地图 → 数字：画完/拖完/清空后中心自动回填
    }

    /* 拖拽时只改几何、不重建图层（重建会把正在拖的 marker 一起删掉，拖动会断） */
    var dragShape = { line: null, poly: null, circle: null };
    var vertexMarkers = [];

    /**
     * 顶点/圆心被拖动 → 改 state → 就地更新线面 → 刷新读数。
     * 矩形特殊：拖一个角，对角不动，另外两个角跟着对齐，保证仍是轴对齐矩形。
     */
    function moveVertex(idx, lng, lat, live) {
        if (lng < -180 || lng > 180 || lat < -90 || lat > 90) { return; }
        markDirty();
        if (state.type === 'RECTANGLE' && state.points.length === 4) {
            var X = round6(lng), Y = round6(lat);
            var p = state.points;
            var opp = p[(idx + 2) % 4];              // 对角点不动
            var prevIdx = (idx + 3) % 4, nextIdx = (idx + 1) % 4;
            // 相邻点与拖动点原本共享经度还是纬度：决定各自继承对角点的哪一轴
            var shareLng = p[prevIdx][0] === p[idx][0];
            var pts = [[p[0][0], p[0][1]], [p[1][0], p[1][1]], [p[2][0], p[2][1]], [p[3][0], p[3][1]]];
            pts[idx] = [X, Y];
            pts[prevIdx] = shareLng ? [X, opp[1]] : [opp[0], Y];
            pts[nextIdx] = shareLng ? [opp[0], Y] : [X, opp[1]];
            state.points = pts;                      // 索引顺序不动，顶点标记与坐标始终一一对应
        } else {
            state.points[idx] = [round6(lng), round6(lat)];
        }
        updateStat();
        updateRange();
        syncCenterInputs(false);
        if (!live) { return; }
        if (useLeaflet) {
            if (dragShape.line) { dragShape.line.setLatLngs(llRing(state.points)); }
            if (dragShape.poly) { dragShape.poly.setLatLngs(llRing(state.points)); }
            for (var k = 0; k < vertexMarkers.length && k < state.points.length; k++) {
                if (k !== idx) { vertexMarkers[k].setLatLng(ll(state.points[k])); }
            }
        } else {
            renderCanvas();   // 内置画板没有图层对象，整体重绘最省事
        }
    }

    /** 可拖拽的顶点标记：方块比小圆点更明确"这里能抓" */
    function vertexIcon(extraClass) {
        return L.divIcon({
            className: 'sz-vertex' + (extraClass ? ' ' + extraClass : ''),
            iconSize: [12, 12], iconAnchor: [6, 6]
        });
    }

    function makeVertexMarker(idx) {
        var m = L.marker(ll(state.points[idx]), {
            draggable: true, keyboard: false, title: '按住拖动可调整顶点',
            icon: vertexIcon()
        }).addTo(layerGroup);
        m.on('drag', function (e) {
            var p = e.target.getLatLng();
            moveVertex(idx, p.lng, p.lat, true);
        });
        m.on('dragend', function () {
            render();
            warnCenter('顶点已拖动，面积和中心已重算；确认无误再保存');
        });
        return m;
    }

    /** 圆形的两个把手：圆心（拖动=整体平移）、东侧把手（拖动=改半径） */
    function makeCircleHandles() {
        if (!state.center) { return; }
        var c = L.marker(ll(state.center), {
            draggable: true, keyboard: false, title: '按住拖动可移动圆心',
            icon: vertexIcon()
        }).addTo(layerGroup);
        c.on('drag', function (e) {
            var p = e.target.getLatLng();
            if (p.lng < -180 || p.lng > 180 || p.lat < -90 || p.lat > 90) { return; }
            state.center = [round6(p.lng), round6(p.lat)];
            if (dragShape.circle) { dragShape.circle.setLatLng(ll(state.center)); }
            updateStat();
            updateRange();
            syncCenterInputs(false);
        });
        c.on('dragend', function () { render(); });

        if (state.radiusM > 0) {
            var edge = [state.center[0] + state.radiusM / metersPerLng(state.center[1]), state.center[1]];
            var h = L.marker(ll(edge), {
                draggable: true, keyboard: false, title: '按住拖动可调整半径',
                icon: vertexIcon('sz-vertex-radius')
            }).addTo(layerGroup);
            h.on('drag', function (e) {
                var p = e.target.getLatLng();
                state.radiusM = distM(state.center, [p.lng, p.lat]);
                if (dragShape.circle) { dragShape.circle.setRadius(state.radiusM); }
                updateStat();
                updateRange();
            });
            h.on('dragend', function () { render(); });
        }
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
                txt = '点两下就能画矩形，第一下先定一个角';
            } else if (state.points.length < 4) {
                txt = '已经定了一个角，再点一下就是对角';
            } else {
                txt = '矩形画好了：4 个顶点，面积约 ' + fmtArea(area);
            }
        } else {
            txt = '已取 ' + state.points.length + ' 个点' +
                  (state.points.length >= 3 ? '，面积约 ' + fmtArea(area) : '，至少 3 个点才能保存');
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

        dragShape.line = null;
        dragShape.poly = null;
        dragShape.circle = null;
        vertexMarkers = [];

        if (state.type === 'CIRCLE') {
            if (state.center) {
                if (state.radiusM > 0) {
                    dragShape.circle = L.circle(ll(state.center), {
                        radius: state.radiusM, color: '#5fb3a1', weight: 2,
                        fillColor: '#5fb3a1', fillOpacity: .18, interactive: false
                    }).addTo(layerGroup);
                }
                // 圆心把手（拖动 = 整体平移）+ 东侧半径把手（拖动 = 改半径）
                makeCircleHandles();
            }
        } else {
            if (state.points.length >= 2) {
                dragShape.line = L.polyline(llRing(state.points), { color: '#5fb3a1', weight: 2, interactive: false }).addTo(layerGroup);
            }
            if (state.points.length >= 3) {
                dragShape.poly = L.polygon(llRing(state.points), {
                    color: '#5fb3a1', weight: 2, fillColor: '#5fb3a1',
                    fillOpacity: .18, interactive: false
                }).addTo(layerGroup);
            }
            // 顶点改成可拖拽标记：任务书 7(2)(3) 要求"拖动顶点核对边界"
            for (var i = 0; i < state.points.length; i++) {
                vertexMarkers.push(makeVertexMarker(i));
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
        cctx.fillStyle = '#efefef';
        cctx.fillRect(0, 0, w, h);
        cctx.strokeStyle = '#dcdcdc';
        cctx.lineWidth = 1;
        cctx.font = '11px sans-serif';
        cctx.fillStyle = '#7d7d7d';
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
            cctx.fillStyle = 'rgba(95,179,161,.20)';
            cctx.fill();
            cctx.strokeStyle = '#5fb3a1';
            cctx.lineWidth = 2;
            cctx.stroke();
        } else {
            // 顶点不足 3 个时也要连线，让用户看到自己在画什么
            if (pts.length === 2) {
                cctx.beginPath();
                var a = toPx(pts[0][0], pts[0][1]), b = toPx(pts[1][0], pts[1][1]);
                cctx.moveTo(a[0], a[1]); cctx.lineTo(b[0], b[1]);
                cctx.strokeStyle = '#5fb3a1'; cctx.lineWidth = 2; cctx.stroke();
            }
        }

        // 顶点
        for (i = 0; i < pts.length; i++) {
            var v = toPx(pts[i][0], pts[i][1]);
            cctx.beginPath();
            cctx.arc(v[0], v[1], 4, 0, Math.PI * 2);
            cctx.fillStyle = '#fff';
            cctx.fill();
            cctx.strokeStyle = '#5fb3a1';
            cctx.lineWidth = 2;
            cctx.stroke();
        }

        // 提示水印
        cctx.fillStyle = 'rgba(95,179,161,.55)';
        cctx.font = '13px sans-serif';
        cctx.fillText('内置画板（未能加载在线地图）· 点击取点 · 范围 115.2~116.8°E / 39.6~40.8°N', 10, 20);
    }

    /* ==================== 初始化 ==================== */

    /* ---------- 经纬网（graticule）----------
     * 在线地图本身不带经纬线，只能看到底色图，画完不知道自己在哪一格。
     * 这里自己按当前视野算一组 经线/纬线 + 度数标注，跟着缩放和拖动重画。
     */

    /** 取一个"好看"的间隔：1/2/5 × 10^n，让视野里大约出现 target 条线 */
    function niceStep(span, target) {
        var raw = span / target;
        if (!(raw > 0)) { return 0.01; }
        var pow = Math.pow(10, Math.floor(Math.log(raw) / Math.LN10));
        var steps = [1, 2, 5, 10], i;
        for (i = 0; i < steps.length; i++) {
            if (raw <= steps[i] * pow) { return steps[i] * pow; }
        }
        return 10 * pow;
    }

    /** 度数标注（小方块白底，压在地图上也看得清） */
    function graticuleLabel(lng, lat, text) {
        var html = '<span style="display:inline-block;padding:1px 3px;border-radius:2px;' +
                   'background:rgba(255,255,255,.8);color:#5fb3a1;font-size:11px;' +
                   'line-height:1.2;white-space:nowrap">' + text + '</span>';
        L.marker([lat, lng], {
            icon: L.divIcon({ className: 'sz-graticule-label', html: html, iconSize: null, iconAnchor: [0, 0] }),
            interactive: false,
            keyboard: false
        }).addTo(graticuleLayer);
    }

    function drawGraticule() {
        if (!useLeaflet || !map || !graticuleLayer) { return; }
        graticuleLayer.clearLayers();

        var b = map.getBounds();
        var west = b.getWest(), east = b.getEast(), south = b.getSouth(), north = b.getNorth();
        var lngStep = niceStep(east - west, 6);
        var latStep = niceStep(north - south, 6);
        // 越放大间隔越小，小数位跟着变，否则会出现两条线都标"115.5"
        var lngDigits = lngStep < 0.001 ? 4 : (lngStep < 0.01 ? 3 : 2);
        var latDigits = latStep < 0.001 ? 4 : (latStep < 0.01 ? 3 : 2);
        var style = { color: '#737373', weight: 0.8, opacity: 0.5, dashArray: '4 4', interactive: false };

        var v, i;
        // 经线：竖线，标注放视野底部
        for (v = Math.ceil(west / lngStep) * lngStep; v <= east + 1e-9; v += lngStep) {
            L.polyline([[south, v], [north, v]], style).addTo(graticuleLayer);
            // 标注放在距底边 3% 处：贴边会被地图容器裁掉一半，看着像没画
            graticuleLabel(v, south + (north - south) * 0.03, v.toFixed(lngDigits) + '°E');
        }
        // 纬线：横线，标注放视野左侧
        for (v = Math.ceil(south / latStep) * latStep; v <= north + 1e-9; v += latStep) {
            L.polyline([[v, west], [v, east]], style).addTo(graticuleLayer);
            graticuleLabel(west + (east - west) * 0.008, v, v.toFixed(latDigits) + '°N');
        }
    }

    function initLeaflet() {
        map = L.map('map', { zoomControl: true }).setView([40.15, 116.10], 10);
        L.tileLayer('https://webrd0{s}.is.autonavi.com/appmaptile?lang=zh_cn&size=1&scale=1&style=8&x={x}&y={y}&z={z}', {
            subdomains: ['1', '2', '3', '4'],
            maxZoom: 18,
            attribution: '底图 © 高德地图'
        }).addTo(map);
        // 先建经纬网、再建图形层：保证线在底图之上、画的边界仍压在最上面
        graticuleLayer = L.layerGroup().addTo(map);
        layerGroup = L.layerGroup().addTo(map);
        map.on('click', function (e) {
            addPoint(e.latlng.lng, e.latlng.lat);
            setSource('地图点击');
        });
        map.on('mousemove', function (e) {
            updateCoord(e.latlng.lng, e.latlng.lat);
        });
        // 视野变了就要重算间隔，否则缩放到街道级时线会挤成一团
        map.on('moveend zoomend', drawGraticule);
        drawGraticule();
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

        /*
         * 内置画板上的拖拽：canvas 没有图层对象，只能"按下位置附近有没有顶点"来判断拖谁。
         * 命中 9px 内算拖拽，否则算取点——这样点空白处仍然是加点，抓顶点才移动。
         */
        var drag = { kind: '', index: -1, moved: false, hit: false };

        function hitVertex(px, py) {
            var pts = state.points;
            for (var i = 0; i < pts.length; i++) {
                var v = toPx(pts[i][0], pts[i][1]);
                if (Math.abs(v[0] - px) <= 9 && Math.abs(v[1] - py) <= 9) { return i; }
            }
            return -1;
        }

        function circleHandleAt(px, py) {
            if (!state.center) { return ''; }
            var c = toPx(state.center[0], state.center[1]);
            if (Math.abs(c[0] - px) <= 9 && Math.abs(c[1] - py) <= 9) { return 'center'; }
            if (state.radiusM > 0) {
                var ex = state.center[0] + state.radiusM / metersPerLng(state.center[1]);
                var h = toPx(ex, state.center[1]);
                if (Math.abs(h[0] - px) <= 9 && Math.abs(h[1] - py) <= 9) { return 'radius'; }
            }
            return '';
        }

        canvas.addEventListener('mousedown', function (e) {
            var r = canvas.getBoundingClientRect();
            var px = e.clientX - r.left, py = e.clientY - r.top;
            drag.moved = false;
            drag.hit = false;
            drag.kind = '';
            drag.index = -1;
            if (state.type === 'CIRCLE') {
                var kind = circleHandleAt(px, py);
                if (kind) { drag.kind = kind; drag.hit = true; }
                return;
            }
            var idx = hitVertex(px, py);
            if (idx >= 0) { drag.kind = 'vertex'; drag.index = idx; drag.hit = true; }
        });

        canvas.addEventListener('mousemove', function (e) {
            var r = canvas.getBoundingClientRect();
            var px = e.clientX - r.left, py = e.clientY - r.top;
            if (!drag.kind) {
                updateCoord(toLngLat(px, py)[0], toLngLat(px, py)[1]);
                return;
            }
            var p = toLngLat(px, py);
            drag.moved = true;
            if (drag.kind === 'vertex') {
                moveVertex(drag.index, p[0], p[1], true);
            } else if (drag.kind === 'center') {
                state.center = [round6(p[0]), round6(p[1])];
                renderCanvas();
                updateStat();
                updateRange();
                syncCenterInputs(false);
            } else if (drag.kind === 'radius') {
                state.radiusM = distM(state.center, p);
                renderCanvas();
                updateStat();
                updateRange();
            }
        });

        function endDrag() {
            if (!drag.kind) { return; }
            drag.kind = '';
            drag.index = -1;
            render();   // 拖动过程只重绘画布，松手后再走一次完整 render（刷新范围/中心输入框）
        }
        canvas.addEventListener('mouseup', endDrag);
        window.addEventListener('mouseup', endDrag);

        canvas.addEventListener('click', function (e) {
            if (drag.moved) { drag.moved = false; return; }   // 刚拖过顶点，别再顺手加一个点
            if (drag.hit) { drag.hit = false; return; }       // 点在顶点上：只选中，不加点
            var r = canvas.getBoundingClientRect();
            var p = toLngLat(e.clientX - r.left, e.clientY - r.top);
            addPoint(p[0], p[1]);
            setSource('地图点击');
        });
    }

    function updateTip() {
        var prefix = isZone ? '【分区】必须画在红色虚线范围内，超出会被服务端拒绝。' : '';
        if (isZone && parentMissing) {
            prefix = '⚠ 没有取到所属区域的边界，地图上看不到参考范围（可能是父区未绘制边界）。' + prefix;
        }
        if (state.type === 'POLYGON') {
            tipEl.textContent = prefix + '多边形：顺着地块边界点 3 个以上的点，画完可以拖动顶点微调，也可以直接改上面的中心经纬度。';
        } else if (state.type === 'RECTANGLE') {
            tipEl.textContent = prefix + '矩形：点两下就行，第一下是一个角，第二下是对角；画完拖角点能改大小。';
        } else {
            tipEl.textContent = prefix + '圆形：先点一下圆心，再点一下定半径；画完能拖圆心整体挪，拖东侧那个点改半径。';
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

        // 编辑模式：把视野对准已有边界，否则打开页面看到的是默认的北京全景，找不到自己那块地
        if (useLeaflet && map) {
            var fit = bboxOf(currentPoints());
            if (fit) {
                map.fitBounds(L.latLngBounds([fit.minLat, fit.minLng], [fit.maxLat, fit.maxLng]).pad(0.4));
                drawGraticule();
            }
        }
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
            drawGraticule();   // fitBounds 会改视野，经纬网要按新视野重算一遍间隔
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
        // 前端先拦一道"退化图形"，省一次往返；服务端用同一个 1 ㎡ 阈值再判（前端可绕过）
        if (state.type !== 'CIRCLE' && areaOf(pts) < 1) {
            alert('这几个点几乎在一条直线上，围不出有效面积，请把点拉开重画');
            return;
        }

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
                dirty = false;   // 已经落库，离开页面不用再提醒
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
        document.getElementById('btnCopyRange').addEventListener('click', copyRange);
        // 中心经纬度：点按钮或输入框回车（number 输入的 change 在回车/失焦时触发）
        var applyBtn = document.getElementById('btnCenterApply');
        if (applyBtn) { applyBtn.addEventListener('click', applyCenterInput); }
        var resetBtn = document.getElementById('btnCenterReset');
        if (resetBtn) { resetBtn.addEventListener('click', resetCenterInput); }
        if (lngEl) { lngEl.addEventListener('change', applyCenterInput); }
        if (latEl) { latEl.addEventListener('change', applyCenterInput); }
        document.getElementById('btnSave').addEventListener('click', save);
    })();

    // 有未保存改动时离开页面先提醒：拖了半天顶点、手输完坐标，一刷新就全丢
    window.addEventListener('beforeunload', function (e) {
        if (!dirty) { return; }
        e.preventDefault();
        e.returnValue = '还没保存，确定离开？';
        return e.returnValue;
    });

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
    /* 编辑模式回填的是库里已保存的边界；新建时还没有来源，等用户点地图或手输再更新 */
    if (MODE === 'edit' && AREA_ID) { setSource('已保存边界'); }
    updateTip();
    render();
})();
