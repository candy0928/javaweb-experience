/**
 * 样点区域地图（成员7）——只读总览，把数据范围内所有样点画在一张图上。
 *
 * 数据来源：JSP 里每个样点输出一个 .sz-site-point（data-*），这里只负责画。
 * 区域边界取自 /api/site/areas（新建样点页也用它画轮廓），只作位置参照，填得很淡。
 * 点一下圆点弹资料，再跳 /admin/site/edit?id= 去改坐标。
 */
(function () {
    'use strict';

    var ctxEl = document.getElementById('site-overview-context');
    var mapEl = document.getElementById('overview-map');
    if (!ctxEl || !mapEl) { return; }
    var CTX = ctxEl.getAttribute('data-ctx') || '';

    if (typeof L === 'undefined') {
        mapEl.innerHTML = '<p style="padding:24px;color:#7a8b86">地图底图没有加载成功，请检查网络后刷新。</p>';
        return;
    }

    var map = L.map('overview-map', { zoomControl: true }).setView([40.15, 116.10], 9);
    L.tileLayer('https://webrd0{s}.is.autonavi.com/appmaptile?lang=zh_cn&size=1&scale=1&style=8&x={x}&y={y}&z={z}', {
        subdomains: ['1', '2', '3', '4'],
        maxZoom: 18,
        attribution: '底图 © 高德地图'
    }).addTo(map);

    var SOURCE_TEXT = {
        MAP_PICK: '地图取点',
        GPS: 'GPS 上报',
        MANUAL: '手工录入',
        SIMULATED: '模拟点'
    };

    /* ---------- 样点圆点 ---------- */
    var bounds = L.latLngBounds();
    var drawn = 0, missing = 0;

    function buildPopup(el) {
        var box = document.createElement('div');
        box.className = 'sz-area-pop';
        var title = document.createElement('strong');
        title.textContent = el.getAttribute('data-name') || '未命名样点';
        box.appendChild(title);

        var lines = [
            ['编号', el.getAttribute('data-code')],
            ['所属区域', el.getAttribute('data-area')],
            ['经纬度', el.getAttribute('data-lng') + ', ' + el.getAttribute('data-lat')],
            ['海拔', el.getAttribute('data-elev') ? el.getAttribute('data-elev') + ' m' : ''],
            ['生境', el.getAttribute('data-habitat')],
            ['取点方式', SOURCE_TEXT[el.getAttribute('data-source')] || el.getAttribute('data-source')]
        ];
        lines.forEach(function (pair) {
            if (!pair[1]) { return; }
            var p = document.createElement('p');
            p.textContent = pair[0] + '：' + pair[1];
            box.appendChild(p);
        });

        if (el.getAttribute('data-id')) {
            var link = document.createElement('a');
            link.className = 'sz-area-pop-link';
            link.href = CTX + '/admin/site/edit?id=' + encodeURIComponent(el.getAttribute('data-id'));
            link.textContent = '打开编辑';
            box.appendChild(link);
        }
        return box;
    }

    Array.prototype.forEach.call(document.querySelectorAll('.sz-site-point'), function (el) {
        var lng = parseFloat(el.getAttribute('data-lng'));
        var lat = parseFloat(el.getAttribute('data-lat'));
        if (!isFinite(lng) || !isFinite(lat)) { missing++; return; }

        var popup = buildPopup(el);
        var dot = L.circleMarker([lat, lng], {
            radius: 7,
            color: '#2f6f60',
            weight: 2,
            fillColor: '#5fb3a1',
            fillOpacity: 0.85
        }).addTo(map);

        // 圆点很小，鼠标没对准就容易点空，所以点击和悬停都带上气泡
        dot.bindPopup(popup, { offset: [0, -4] });
        dot.on('mouseover', function () { dot.setStyle({ radius: 9, fillOpacity: 1 }); });
        dot.on('mouseout', function () { dot.setStyle({ radius: 7, fillOpacity: 0.85 }); });

        bounds.extend([lat, lng]);
        drawn++;
    });

    /* ---------- 区域边界（浅色参照） ---------- */
    function parseRing(raw) {
        if (!raw) { return []; }
        try {
            var o = (typeof raw === 'string') ? JSON.parse(raw) : raw;
            var c = o && o.coordinates;
            if (!c) { return []; }
            while (Array.isArray(c) && Array.isArray(c[0]) && typeof c[0][0] !== 'number') { c = c[0]; }
            if (!Array.isArray(c)) { return []; }
            return c.filter(function (p) { return Array.isArray(p) && p.length >= 2; })
                    .map(function (p) { return [p[1], p[0]]; });   // GeoJSON [lng,lat] → Leaflet [lat,lng]
        } catch (e) {
            return [];
        }
    }

    function drawAreas() {
        fetch(CTX + '/api/site/areas', { credentials: 'same-origin' })
            .then(function (r) { return r.json(); })
            .then(function (res) {
                if (!res || res.code !== 0) { return; }
                (res.data || []).forEach(function (a) {
                    var style = {
                        color: '#8fbfb2', weight: 1.5, dashArray: '5 4',
                        fillColor: '#5fb3a1', fillOpacity: 0.06
                    };
                    if (a.boundaryType === 'CIRCLE' && a.centerLng != null && a.radiusM != null) {
                        L.circle([Number(a.centerLat), Number(a.centerLng)], Object.assign({ radius: Number(a.radiusM) }, style))
                            .addTo(map);
                    } else {
                        var ring = parseRing(a.boundaryGeojson);
                        if (ring.length >= 3) { L.polygon(ring, style).addTo(map); }
                    }
                });
            })
            .catch(function () { /* 画不出边界不影响看样点位置 */ });
    }

    if (drawn > 0) {
        map.fitBounds(bounds.pad(0.15), { maxZoom: 15 });
    }
    drawAreas();

    var summary = document.getElementById('overviewSummary');
    if (summary && missing > 0) {
        var note = document.createElement('span');
        note.className = 'sz-overview-missing';
        note.textContent = '　其中 ' + missing + ' 个样点没有坐标，补上经纬度才会出现在地图上';
        summary.appendChild(note);
    }
}());
