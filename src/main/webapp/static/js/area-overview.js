/**
 * 区域地图总览（成员7）——只读页面，把当前数据范围内所有作业区和分区的边界画在同一条地图上。
 *
 * 数据来源：JSP 里每个区域输出一个 .sz-area-shape（data-*），这里只负责画，不请求接口——
 * 页面加载后不再发请求，也就不存在"画到一半数据变了"的问题。
 * 点击图形弹气泡显示资料，「打开编辑」跳到 /area/edit?id=（编辑页才是可改的那一版）。
 */
(function () {
    'use strict';

    var ctxEl = document.getElementById('area-overview-context');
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

    var bounds = L.latLngBounds();
    var drawn = 0, missing = 0;

    function parseRing(raw) {
        if (!raw) { return []; }
        try {
            var o = (typeof raw === 'string') ? JSON.parse(raw) : raw;
            var c = o && o.coordinates;
            if (!c) { return []; }
            // Polygon=[ring]，MultiPolygon=[[ring]]，统一剥到"一串点"
            while (Array.isArray(c) && Array.isArray(c[0]) && typeof c[0][0] !== 'number') { c = c[0]; }
            if (!Array.isArray(c)) { return []; }
            return c.filter(function (p) { return Array.isArray(p) && p.length >= 2; })
                    .map(function (p) { return [p[1], p[0]]; });   // GeoJSON [lng,lat] → Leaflet [lat,lng]
        } catch (e) {
            return [];
        }
    }

    function buildPopup(el) {
        var box = document.createElement('div');
        box.className = 'sz-area-pop';
        var title = document.createElement('strong');
        title.textContent = el.getAttribute('data-name') || '未命名';
        box.appendChild(title);

        var lines = [
            ['编码', el.getAttribute('data-code')],
            ['所属项目', el.getAttribute('data-project')],
            ['面积', el.getAttribute('data-size')],
            ['状态', el.getAttribute('data-status') === 'ACTIVE' ? '在用' : '停用']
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
            link.href = CTX + '/area/edit?id=' + encodeURIComponent(el.getAttribute('data-id'));
            link.textContent = '打开编辑';
            box.appendChild(link);
        }
        return box;
    }

    Array.prototype.forEach.call(document.querySelectorAll('.sz-area-shape'), function (el) {
        var type = el.getAttribute('data-type') || 'POLYGON';
        var isZone = el.getAttribute('data-zone') === 'true';
        var lng = parseFloat(el.getAttribute('data-lng'));
        var lat = parseFloat(el.getAttribute('data-lat'));
        var radius = parseFloat(el.getAttribute('data-radius'));
        var layer = null;

        if (type === 'CIRCLE' && isFinite(lng) && isFinite(lat) && radius > 0) {
            layer = L.circle([lat, lng], {
                radius: radius,
                color: isZone ? '#8fbfb2' : '#3d8b78',
                weight: 2,
                dashArray: isZone ? '5 4' : null,
                fillColor: '#5fb3a1',
                fillOpacity: isZone ? 0.10 : 0.18
            });
        } else {
            var ring = parseRing(el.getAttribute('data-geojson'));
            if (ring.length >= 3) {
                layer = L.polygon(ring, {
                    color: isZone ? '#8fbfb2' : '#3d8b78',
                    weight: 2,
                    dashArray: isZone ? '5 4' : null,
                    fillColor: '#5fb3a1',
                    fillOpacity: isZone ? 0.10 : 0.18
                });
            }
        }

        if (!layer) { missing++; return; }
        layer.addTo(map).bindPopup(buildPopup(el));
        if (typeof layer.getBounds === 'function') { bounds.extend(layer.getBounds()); }
        drawn++;
    });

    if (drawn > 0) {
        map.fitBounds(bounds.pad(0.15), { maxZoom: 15 });
    }

    var summary = document.getElementById('overviewSummary');
    if (summary && missing > 0) {
        var note = document.createElement('span');
        note.className = 'sz-overview-missing';
        note.textContent = '　其中 ' + missing + ' 个还没画边界，画好后才会出现在地图上';
        summary.appendChild(note);
    }
}());
