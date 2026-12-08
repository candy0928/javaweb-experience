/* 超管概览地图：与作业区模块同一底图与同一份边界数据（work_area.boundary_geojson）
 * 只读模式：不提供绘制/编辑，只做缩放、拖动、点位提示与点击筛选。 */
(function () {
  'use strict';

  var el = document.getElementById('sz-ov-map');
  var dataEl = document.getElementById('sz-ov-areas');
  if (!el || !dataEl || typeof L === 'undefined') { return; }

  var areas = [];
  try { areas = JSON.parse(dataEl.textContent || '[]'); } catch (ignored) { areas = []; }

  // 与 area-map.js 同一套瓦片，保证两个页面看起来是同一张图
  var map = L.map(el, { zoomControl: true, attributionControl: false })
             .setView([40.15, 116.10], 9);
  L.tileLayer('https://webrd0{s}.is.autonavi.com/appmaptile?lang=zh_cn&size=1&scale=1&style=8&x={x}&y={y}&z={z}', {
    subdomains: ['1', '2', '3', '4'],
    maxZoom: 18
  }).addTo(map);

  var bounds = [];
  var SZ = (window.SZ_OV || {});
  var current = (SZ.filters || {}).areaId || '';

  function targetUrl(areaId) {
    var f = SZ.filters || {};
    var params = ['areaId=' + encodeURIComponent(areaId)];
    ['category', 'orgId', 'from', 'to'].forEach(function (key) {
      if (f[key]) { params.push(key + '=' + encodeURIComponent(f[key])); }
    });
    return (SZ.base || '/admin/overview') + '?' + params.join('&');
  }

  function tooltipOf(area) {
    var kind = area.nodeType === 'ZONE' ? '分区' : '区域';
    return area.name + '（' + kind + '）\n任务 ' + (area.tasks || 0) + ' 个 · 观察 ' + (area.observations || 0) + ' 条\n点击按此作业区筛选';
  }

  function bind(obj, area) {
    obj.bindTooltip(tooltipOf(area), { sticky: true });
    obj.on('click', function () { window.location.href = targetUrl(area.id); });
    if (String(area.id) === String(current)) {
      obj.setStyle && obj.setStyle({ weight: 4, color: '#424242' });
    }
  }

  areas.forEach(function (area) {
    var geometry = null;
    if (area.boundary) {
      try {
        var parsed = typeof area.boundary === 'string' ? JSON.parse(area.boundary) : area.boundary;
        geometry = toGeoJsonFeature(parsed, area);
      } catch (ignored) { geometry = null; }
    }
    if (geometry) {
      var layer = L.geoJSON(geometry, {
        style: { color: '#5fb3a1', weight: 2, fillColor: '#5fb3a1', fillOpacity: 0.16 }
      }).addTo(map);
      bind(layer, area);
      try { bounds.push(layer.getBounds()); } catch (ignored) { }
    } else if (area.lng != null && area.lat != null) {
      var marker = L.circleMarker([Number(area.lat), Number(area.lng)], {
        radius: 8, color: '#5fb3a1', weight: 2, fillColor: '#a3a3a3', fillOpacity: 0.9
      }).addTo(map);
      bind(marker, area);
      bounds.push(L.latLngBounds([Number(area.lat), Number(area.lng)],
                                 [Number(area.lat), Number(area.lng)]));
    }
  });

  if (bounds.length) {
    var merged = bounds[0];
    for (var i = 1; i < bounds.length; i++) { merged = merged.extend(bounds[i]); }
    map.fitBounds(merged.pad(0.25), { maxZoom: 14 });
  }

  // 归一化坐标兼容：没有边界也没有中心点的数据不参与渲染（后端已过滤）
  function toGeoJsonFeature(parsed, area) {
    if (!parsed) { return null; }
    if (parsed.type === 'Feature') { return parsed; }
    if (parsed.type === 'Polygon' || parsed.type === 'MultiPolygon') {
      return { type: 'Feature', properties: { id: area.id, name: area.name }, geometry: parsed };
    }
    // 兼容边界存成 {points:[{lng,lat}...]} 的历史数据
    if (parsed.points && parsed.points.length > 2) {
      var ring = parsed.points.map(function (p) {
        return [Number(p.lng != null ? p.lng : p[0]), Number(p.lat != null ? p.lat : p[1])];
      });
      ring.push(ring[0]);
      return {
        type: 'Feature',
        properties: { id: area.id, name: area.name },
        geometry: { type: 'Polygon', coordinates: [ring] }
      };
    }
    return null;
  }

  setTimeout(function () { map.invalidateSize(); }, 200);
})();
