/*
 * site-form.js —— 成员7：样点新建 / 编辑（地图取点 + 表单提交）
 *
 * 取点流程：选区域 → 画区域轮廓 → 点地图落一个标记 → 回填经纬度 → 保存。
 * 坐标系：页面显示与提交都是 WGS84（DECIMAL(10,6)），高德瓦片是 GCJ-02，
 * 两者在北京差 300~600 米，所以地图只作"大致位置"参考，精确坐标以输入框为准。
 * 这一点写在页面提示里，验收被问到也能解释清楚。
 */
(function () {
    'use strict';

    /* data-* 挂在 #site-form 容器上：页面壳（顶部栏 / 侧边栏）由公共布局渲染，body 不再承载业务参数 */
    var root = document.getElementById('site-form') || document.body;
    var CTX = root.getAttribute('data-ctx') || '';
    var MODE = root.getAttribute('data-mode') || 'new';
    var SITE_ID = root.getAttribute('data-site-id') || '';

    var areaSelect = document.getElementById('areaSelect');
    var nameInput = document.getElementById('siteName');
    var lngInput = document.getElementById('lng');
    var latInput = document.getElementById('lat');
    var sourceSelect = document.getElementById('locationSource');
    var elevInput = document.getElementById('elevation');
    var habitatInput = document.getElementById('habitat');
    var remarkInput = document.getElementById('remark');
    var btn = document.getElementById('btnSave');
    var stat = document.getElementById('pickStat');
    var err = document.getElementById('formErr');

    /*
     * GPS 来源的防伪标记：
     * 「GPS」这个值只能由浏览器真实定位取得，人工点图 / 改坐标 / 拖标记都会把标记打回 false，
     * 提交时若来源是 GPS 却没有真实定位过，直接拦住——避免手工坐标被打上 GPS 标签。
     */
    var gpsCaptured = false;
    var gpsAccuracy = null;
    var gpsButton = document.getElementById('btnGps');

    var map = null;
    var marker = null;
    var outline = null;

    function fail(msg) {
        if (!err) { window.alert(msg); return; }
        err.textContent = msg;
        err.style.display = 'block';
    }

    function clearFail() {
        if (err) { err.style.display = 'none'; }
    }

    /* ---------- 地图 ---------- */
    function initMap() {
        if (typeof L === 'undefined') {
            if (stat) { stat.textContent = '地图组件没加载出来（可能是外网 CDN 被拦），坐标可以手工填写后保存。'; }
            return;
        }
        map = L.map('map', { center: [40.55, 116.35], zoom: 12, attributionControl: false });
        L.tileLayer('https://webrd0{s}.is.autonavi.com/appmaptile?lang=zh_cn&size=1&scale=1&style=8&x={x}&y={y}&z={z}', {
            subdomains: ['1', '2', '3', '4'], maxZoom: 18
        }).addTo(map);

        map.on('click', function (e) {
            setPoint(e.latlng.lng, e.latlng.lat, false);
        });

        // 编辑进入时先把已有点画出来
        var lng = parseFloat(lngInput.value);
        var lat = parseFloat(latInput.value);
        if (!isNaN(lng) && !isNaN(lat)) {
            setPoint(lng, lat, true, true);
        }
    }

    /**
     * 在地图上落点并回填输入框；moveMap=false 表示是用户点的，不要跳视野。
     * fromGps=true 只有一处调用：定位成功后回填。其余任何来源（点图、拖标记、手填、按坐标定位）
     * 都会把 gpsCaptured 打回 false——坐标一旦被人工改动，它就不再是"GPS 采集的坐标"了。
     */
    function setPoint(lng, lat, moveMap, fromGps) {
        if (!fromGps) { gpsCaptured = false; }
        lngInput.value = lng.toFixed(6);
        latInput.value = lat.toFixed(6);
        if (!map) { return; }
        // Leaflet 是 [纬度, 经度]，写反会把 116 当纬度直接报错
        var ll = [lat, lng];
        if (marker) {
            marker.setLatLng(ll);
        } else {
            marker = L.marker(ll, { draggable: true }).addTo(map);
            marker.on('dragend', function () {
                var p = marker.getLatLng();
                setPoint(p.lng, p.lat, false);
            });
        }
        if (stat) {
            stat.textContent = '已落在 ' + lng.toFixed(6) + ', ' + lat.toFixed(6) +
                '（WGS84），拖动标记可以微调';
        }
        if (moveMap) { map.setView(ll, map.getZoom() || 14); }
    }

    /**
     * 回到打开页面时的状态：
     * 编辑页恢复成库里的坐标，新建页清空，两种情况都顺手把错误提示收掉。
     */
    function resetPoint() {
        clearFail();
        var lng0 = parseFloat(root.getAttribute('data-site-lng'));
        var lat0 = parseFloat(root.getAttribute('data-site-lat'));
        if (!isNaN(lng0) && !isNaN(lat0)) {
            // 编辑页恢复到库里的坐标：它是历史来源，不因"重置"而丢掉 GPS 标记
            setPoint(lng0, lat0, true, true);
            return;
        }
        gpsCaptured = false;
        gpsAccuracy = null;
        lngInput.value = '';
        latInput.value = '';
        if (map && marker) {
            map.removeLayer(marker);
            marker = null;
        }
        if (stat) { stat.textContent = '还没有取点'; }
    }

    /* ---------- 区域轮廓 ---------- */
    function drawArea(areaId) {
        if (!map) { return; }
        if (outline) { map.removeLayer(outline); outline = null; }
        if (!areaId) { return; }

        fetch(CTX + '/api/site/areas', { credentials: 'same-origin' })
            .then(function (r) { return r.json(); })
            .then(function (res) {
                if (!res || res.code !== 0) { return; }
                var area = (res.data || []).filter(function (a) { return String(a.id) === String(areaId); })[0];
                if (!area) { return; }

                if (area.boundaryType === 'CIRCLE' && area.centerLng != null && area.radiusM != null) {
                    outline = L.circle([Number(area.centerLat), Number(area.centerLng)], {
                        radius: Number(area.radiusM),
                        color: '#c0392b', weight: 2, dashArray: '6 4', fill: false
                    }).addTo(map);
                } else if (area.boundaryGeojson) {
                    try {
                        var geo = JSON.parse(area.boundaryGeojson);
                        var ring = geo.coordinates[0].map(function (p) { return [p[1], p[0]]; });
                        outline = L.polygon(ring, {
                            color: '#c0392b', weight: 2, dashArray: '6 4', fill: false
                        }).addTo(map);
                    } catch (e) {
                        // 几何坏了不影响取点，服务端保存时还会兜底校验
                        console.warn('区域边界解析失败', e);
                    }
                }
                if (outline && !marker) {
                    try { map.fitBounds(outline.getBounds(), { padding: [24, 24] }); } catch (e) { /* 忽略 */ }
                }
            })
            .catch(function () { /* 静默：轮廓画不出不影响保存 */ });
    }

    if (areaSelect) {
        var preset = root.getAttribute('data-site-area');
        if (preset) { areaSelect.value = preset; }
        areaSelect.addEventListener('change', function () { drawArea(areaSelect.value); });
    }

    /* ---------- 取点方式（选 GPS 就必须真的定位） ---------- */
    var presetSource = root.getAttribute('data-site-source') || '';
    if (sourceSelect) {
        if (presetSource) { sourceSelect.value = presetSource; }
        // 编辑页原来源就是 GPS：它是当初真实采集的，允许原样保存，不强迫重新定位
        gpsCaptured = (presetSource === 'GPS');
        sourceSelect.addEventListener('change', function () {
            if (sourceSelect.value === 'GPS') {
                requestGps();          // 选中即尝试定位，失败会自动退回地图取点
            } else {
                gpsCaptured = false;
                gpsAccuracy = null;
            }
        });
    }

    /** 定位失败 / 设备不支持 / 权限被拒：把来源退回地图取点，避免"选了 GPS 却提交手工坐标" */
    function fallbackToMapPick() {
        gpsCaptured = false;
        gpsAccuracy = null;
        if (sourceSelect) { sourceSelect.value = 'MAP_PICK'; }
    }

    /** 调浏览器定位回填经纬度；只有成功才把 gpsCaptured 置 true */
    function requestGps() {
        if (!navigator.geolocation) {
            fail('这台设备 / 浏览器不支持定位，已改回「地图取点」。');
            fallbackToMapPick();
            return;
        }
        if (stat) { stat.textContent = '正在获取 GPS，请在弹窗里允许定位权限…'; }
        navigator.geolocation.getCurrentPosition(function (pos) {
            var c = pos.coords;
            clearFail();
            setPoint(c.longitude, c.latitude, true, true);
            gpsCaptured = true;
            gpsAccuracy = c.accuracy;
            if (stat) {
                stat.textContent = 'GPS 已获取：' + c.longitude.toFixed(6) + ', ' + c.latitude.toFixed(6)
                    + '，精度约 ' + c.accuracy.toFixed(1) + ' 米';
            }
            if (c.accuracy > 200) {
                fail('定位精度较差（约 ' + Math.round(c.accuracy) + ' 米）。若这不是现场采集，请改用「地图取点」。');
            }
        }, function (e) {
            var reason = (!e || e.code === 2) ? '定位不可用'
                       : (e.code === 1 ? '定位权限被拒绝' : '定位超时');
            fail(reason + '，已改回「地图取点」。也可以用「手工录入」。');
            fallbackToMapPick();
        }, { enableHighAccuracy: true, timeout: 15000, maximumAge: 0 });
    }

    /* ---------- 按坐标定位 / 重置 ---------- */
    var btnLocate = document.getElementById('btnLocate');
    var btnPickReset = document.getElementById('btnPickReset');

    if (btnLocate) {
        btnLocate.addEventListener('click', function () {
            var lng = parseFloat(lngInput.value);
            var lat = parseFloat(latInput.value);
            if (isNaN(lng) || isNaN(lat)) { fail('先把经度和纬度填上，再点定位'); return; }
            clearFail();
            setPoint(lng, lat, true);
        });
    }

    /* 「获取当前位置」：先切到 GPS 来源，再请求定位；失败会自动回退成地图取点 */
    if (gpsButton) {
        gpsButton.addEventListener('click', function () {
            if (sourceSelect && sourceSelect.value !== 'GPS') { sourceSelect.value = 'GPS'; }
            requestGps();
        });
    }

    if (btnPickReset) {
        btnPickReset.addEventListener('click', resetPoint);
    }

    /* ---------- 保存 ---------- */
    function post(url, payload) {
        return fetch(url, {
            method: 'POST',
            credentials: 'same-origin',
            headers: {
                'Content-Type': 'application/json;charset=UTF-8',
                'X-Requested-With': 'XMLHttpRequest'
            },
            body: JSON.stringify(payload)
        }).then(function (res) {
            if (res.status === 401) { throw new Error('登录已失效，请重新登录'); }
            return res.json();
        });
    }

    if (btn) {
        btn.addEventListener('click', function () {
            clearFail();
            var areaId = areaSelect ? areaSelect.value : '';
            if (!areaId) { fail('请选择所属作业区'); return; }
            var lng = parseFloat(lngInput.value);
            var lat = parseFloat(latInput.value);
            if (isNaN(lng) || isNaN(lat)) { fail('请在地图上取点，或填写经纬度'); return; }
            if (!nameInput.value.trim()) { fail('请填写样点名称'); return; }
            if (sourceSelect && sourceSelect.value === 'GPS' && !gpsCaptured) {
                fail('取点方式是「GPS 定位」，但当前坐标不是定位拿到的。请点「获取当前位置」，'
                     + '或把取点方式改成「地图取点 / 手工录入」。');
                return;
            }

            var payload = {
                areaId: parseInt(areaId, 10),
                siteName: nameInput.value.trim(),
                lng: lng,
                lat: lat,
                locationSource: sourceSelect ? sourceSelect.value : 'MAP_PICK',
                elevation: elevInput && elevInput.value.trim() ? parseFloat(elevInput.value) : null,
                habitat: habitatInput ? habitatInput.value.trim() : '',
                remark: remarkInput ? remarkInput.value.trim() : ''
            };
            var url = CTX + '/api/site/save';
            if (MODE === 'edit') {
                payload.id = parseInt(SITE_ID, 10);
                url = CTX + '/api/site/update';
            }

            var old = btn.textContent;
            btn.disabled = true;
            btn.textContent = '保存中…';
            post(url, payload).then(function (res) {
                if (!res || res.code !== 0) {
                    throw new Error((res && res.message) || '保存失败');
                }
                // 成功要有回执：直接跳走用户不知道存没存上
                var d = res.data || {};
                btn.disabled = false;
                btn.textContent = old;
                window.alert((MODE === 'edit' ? '修改已保存：' : '样点已创建：')
                    + (d.siteCode ? d.siteCode + '　' : '')
                    + (d.siteName || payload.siteName)
                    + '\n即将返回样点列表');
                location.href = CTX + '/admin/site/list';
            }).catch(function (e) {
                btn.disabled = false;
                btn.textContent = old;
                fail('保存失败：' + e.message);
            });
        });
    }

    initMap();
    if (areaSelect && areaSelect.value) { drawArea(areaSelect.value); }
})();
