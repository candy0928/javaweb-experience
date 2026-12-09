/*
 * project-form.js —— 成员7：项目新建 / 编辑
 *
 * 三个联动：
 *   1) 换承担单位 → 重新拉「负责人候选」（该单位在岗成员）和「作业区候选」
 *   2) 负责人下拉保留"暂不指定"，负责人必须是本单位在岗成员（服务端也会再校验一次）
 *   3) 作业区多选，编辑进入时按 data 里已绑定的 id 勾上
 *
 * 区域候选只给 node_type=AREA 的节点：分区跟着父区域走，不单独挂项目。
 */
(function () {
    'use strict';

    var panel = document.getElementById('project-form');
    if (!panel) { return; }

    var MODE = panel.getAttribute('data-mode') || 'new';
    var PROJECT_ID = panel.getAttribute('data-project-id') || '';
    var SAVE_URL = panel.getAttribute('data-save-url');
    var UPDATE_URL = panel.getAttribute('data-update-url');
    var LEADERS_URL = panel.getAttribute('data-leaders-url');
    var AREAS_URL = panel.getAttribute('data-areas-url');

    var orgSelect = document.getElementById('orgId');
    var leaderSelect = document.getElementById('leaderId');
    var leaderHint = document.getElementById('leaderHint');
    var areaPicker = document.getElementById('areaPicker');
    var areaHint = document.getElementById('areaHint');
    var nameInput = document.getElementById('projectName');
    var codeInput = document.getElementById('projectCode');
    var startInput = document.getElementById('startDate');
    var endInput = document.getElementById('endDate');
    var descInput = document.getElementById('description');
    var btn = document.getElementById('btnSaveProject');
    var err = document.getElementById('projectFormError');

    // 编辑时已绑定的区域 id（JSP 写在 #checkedAreas 里，逗号分隔）
    var checkedBox = document.getElementById('checkedAreas');
    var checkedIds = [];
    if (checkedBox && checkedBox.textContent.trim()) {
        checkedIds = checkedBox.textContent.trim().split(',').map(function (s) { return s.trim(); });
    }

    // 编辑时的原负责人：从 data 里取（下拉是 JS 异步重建的，不能靠 select.value 拿初值）
    var originalLeader = panel.getAttribute('data-leader-id') || '';

    function fail(msg) {
        if (!err) { window.alert(msg); return; }
        err.textContent = msg;
        err.style.display = 'block';
        err.scrollIntoView({ block: 'nearest' });
    }

    function clearFail() {
        if (err) { err.style.display = 'none'; }
    }

    function getJson(url) {
        return fetch(url, { credentials: 'same-origin' })
            .then(function (r) {
                if (r.status === 401) { throw new Error('登录已失效，请重新登录'); }
                return r.json();
            })
            .then(function (res) {
                if (!res || res.code !== 0) { throw new Error((res && res.message) || '加载失败'); }
                return res.data || [];
            });
    }

    /* ---------- 负责人 ---------- */
    function loadLeaders(orgId, keepLeaderId) {
        if (!leaderSelect) { return; }
        if (!orgId) {
            leaderSelect.innerHTML = '<option value="">暂不指定</option>';
            if (leaderHint) { leaderHint.textContent = '负责人从该单位的在岗成员里选'; }
            return;
        }
        getJson(LEADERS_URL + '?orgId=' + encodeURIComponent(orgId))
            .then(function (list) {
                var html = '<option value="">暂不指定</option>';
                var found = false;
                list.forEach(function (u) {
                    var duty = u.duty ? '（' + u.duty + '）' : '';
                    if (keepLeaderId && String(u.id) === String(keepLeaderId)) { found = true; }
                    html += '<option value="' + u.id + '">' + escapeHtml(u.name) + duty + '</option>';
                });
                // 库里的负责人可能已经离岗（不在本单位在岗成员里）：保留一个占位项，
                // 否则一进编辑页就会静默把负责人改成"暂不指定"
                if (keepLeaderId && !found) {
                    html += '<option value="' + keepLeaderId + '">原负责人（不在本单位在岗成员中）</option>';
                }
                leaderSelect.innerHTML = html;
                if (keepLeaderId) { leaderSelect.value = String(keepLeaderId); }
                if (leaderHint) {
                    leaderHint.textContent = list.length
                        ? '该单位在岗成员 ' + list.length + ' 人'
                        : '该单位还没有在岗成员，可先留空，去「单位成员」里加人';
                }
            })
            .catch(function (e) { fail('加载负责人失败：' + e.message); });
    }

    /* ---------- 作业区多选 ---------- */
    function loadAreas(orgId) {
        if (!areaPicker) { return; }
        if (!orgId) {
            areaPicker.innerHTML = '<p class="sz-count" id="areaHint">先选择承担单位</p>';
            return;
        }
        areaPicker.innerHTML = '<p class="sz-count">加载中…</p>';
        getJson(AREAS_URL + '?orgId=' + encodeURIComponent(orgId))
            .then(function (list) {
                if (!list.length) {
                    areaPicker.innerHTML = '<p class="sz-count">该单位暂无作业区。可以先去「作业区」新建，再回来绑定项目。</p>';
                    return;
                }
                var html = '<div class="sz-checkbox-grid">';
                list.forEach(function (a) {
                    var checked = checkedIds.indexOf(String(a.id)) >= 0 ? ' checked' : '';
                    var status = a.status === 'ACTIVE' ? '' : '（已停用）';
                    html += '<label class="sz-checkbox"><input type="checkbox" name="areaIds" value="' + a.id + '"' + checked + '> '
                        + '<code>' + escapeHtml(a.code) + '</code> ' + escapeHtml(a.name) + status + '</label>';
                });
                html += '</div>';
                areaPicker.innerHTML = html;
            })
            .catch(function (e) { fail('加载作业区失败：' + e.message); });
    }

    function escapeHtml(s) {
        return String(s == null ? '' : s)
            .replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;')
            .replace(/"/g, '&quot;').replace(/'/g, '&#39;');
    }

    if (orgSelect) {
        orgSelect.addEventListener('change', function () {
            loadLeaders(orgSelect.value, '');
            loadAreas(orgSelect.value);
        });
        // 初次进入：编辑时按项目单位加载；新建时如果预设了单位也加载
        if (orgSelect.value) {
            loadLeaders(orgSelect.value, originalLeader);
            loadAreas(orgSelect.value);
        }
    }

    /* ---------- 保存 ---------- */
    function collect() {
        var areaIds = [];
        Array.prototype.forEach.call(
            document.querySelectorAll('#areaPicker input[name="areaIds"]:checked'),
            function (cb) { areaIds.push(parseInt(cb.value, 10)); });

        return {
            projectName: nameInput ? nameInput.value.trim() : '',
            projectCode: codeInput ? codeInput.value.trim() : '',
            orgId: orgSelect && orgSelect.value ? parseInt(orgSelect.value, 10) : null,
            leaderId: leaderSelect && leaderSelect.value ? parseInt(leaderSelect.value, 10) : null,
            startDate: startInput && startInput.value ? startInput.value : null,
            endDate: endInput && endInput.value ? endInput.value : null,
            description: descInput ? descInput.value.trim() : '',
            areaIds: areaIds
        };
    }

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

    /* ---------- 重置：回到刚打开页面时的样子 ---------- */
    // 编辑页恢复成库里的值（含负责人和已勾作业区），新建页清空；右上角已有「返回列表」，
    // 原来的「取消」和它重复，所以换成这个真正有用的按钮。
    var INITIAL = {
        projectName: nameInput ? nameInput.value : '',
        projectCode: codeInput ? codeInput.value : '',
        orgId: orgSelect ? orgSelect.value : '',
        leaderId: originalLeader,
        startDate: startInput ? startInput.value : '',
        endDate: endInput ? endInput.value : '',
        description: descInput ? descInput.value : '',
        checkedIds: checkedIds.slice()
    };

    var btnReset = document.getElementById('btnResetProject');
    if (btnReset) {
        btnReset.addEventListener('click', function () {
            clearFail();
            if (nameInput) { nameInput.value = INITIAL.projectName; }
            if (codeInput) { codeInput.value = INITIAL.projectCode; }
            if (startInput) { startInput.value = INITIAL.startDate; }
            if (endInput) { endInput.value = INITIAL.endDate; }
            if (descInput) { descInput.value = INITIAL.description; }
            checkedIds = INITIAL.checkedIds.slice();

            if (orgSelect) { orgSelect.value = INITIAL.orgId; }
            if (!INITIAL.orgId) {
                // 没有承担单位：负责人只剩占位项，作业区回到"先选择承担单位"
                if (leaderSelect) { leaderSelect.innerHTML = '<option value="">暂不指定</option>'; }
                if (leaderHint) { leaderHint.textContent = '负责人从该单位的在岗成员里选'; }
                if (areaPicker) { areaPicker.innerHTML = '<p class="sz-count" id="areaHint">先选择承担单位</p>'; }
                return;
            }
            // 有承担单位：按原单位重新拉负责人和作业区，并恢复原来的勾选
            loadLeaders(INITIAL.orgId, INITIAL.leaderId);
            loadAreas(INITIAL.orgId);
        });
    }

    if (btn) {
        btn.addEventListener('click', function () {
            clearFail();
            var payload = collect();
            if (!payload.projectName) { fail('请填写项目名称'); return; }
            if (!payload.orgId) { fail('请选择承担单位'); return; }
            if (payload.startDate && payload.endDate && payload.endDate < payload.startDate) {
                fail('结束日期不能早于开始日期');
                return;
            }
            var url = SAVE_URL;
            if (MODE === 'edit') {
                payload.id = parseInt(PROJECT_ID, 10);
                url = UPDATE_URL;
            }
            var old = btn.textContent;
            btn.disabled = true;
            btn.textContent = '保存中…';
            post(url, payload).then(function (res) {
                if (!res || res.code !== 0) { throw new Error((res && res.message) || '保存失败'); }
                location.href = panel.getAttribute('data-back-url');
            }).catch(function (e) {
                btn.disabled = false;
                btn.textContent = old;
                fail('保存失败：' + e.message);
            });
        });
    }
})();
