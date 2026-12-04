/*
 * org-member.js —— 成员7：单位成员管理页
 *
 * 三件事：① 拉候选人填下拉框（支持关键字）② 加入 / 重新加入 ③ 逐行改职务、移出。
 * 接口地址全部由 JSP 的 data-* 注入（2026-12-04 前缀统一为 /api/org/member/**）。
 */
(function () {
    'use strict';

    var panel = document.getElementById('org-member');
    if (!panel) { return; }

    var ORG_ID = panel.getAttribute('data-org-id');
    var SAVE_URL = panel.getAttribute('data-save-url');
    var DUTY_URL = panel.getAttribute('data-duty-url');
    var REMOVE_URL = panel.getAttribute('data-remove-url');
    var CANDIDATES_URL = panel.getAttribute('data-candidates-url');

    var keywordInput = document.getElementById('memberKeyword');
    var candidateSelect = document.getElementById('memberCandidate');
    var dutySelect = document.getElementById('memberDuty');
    var addBtn = document.getElementById('btnAddMember');
    var errorBox = document.getElementById('memberError');

    function showError(msg) {
        if (!errorBox) { window.alert(msg); return; }
        errorBox.textContent = msg;
        errorBox.hidden = false;
        errorBox.scrollIntoView({ block: 'nearest' });
    }

    function clearError() {
        if (errorBox) { errorBox.hidden = true; }
    }

    function request(url, options) {
        return fetch(url, Object.assign({ credentials: 'same-origin' }, options || {}))
            .then(function (res) {
                if (res.status === 401) { throw new Error('登录已失效，请重新登录'); }
                return res.json().catch(function () {
                    throw new Error('服务器返回格式异常（HTTP ' + res.status + '）');
                });
            });
    }

    function postForm(url, params) {
        var body = new URLSearchParams();
        Object.keys(params).forEach(function (k) {
            if (params[k] !== null && params[k] !== undefined) { body.append(k, params[k]); }
        });
        return request(url, {
            method: 'POST',
            headers: {
                'Content-Type': 'application/x-www-form-urlencoded;charset=UTF-8',
                'X-Requested-With': 'XMLHttpRequest'
            },
            body: body.toString()
        });
    }

    /* ---------- 候选人下拉 ---------- */
    function loadCandidates() {
        if (!candidateSelect) { return; }
        var kw = keywordInput ? keywordInput.value.trim() : '';
        var url = CANDIDATES_URL + '?orgId=' + encodeURIComponent(ORG_ID) +
                  (kw ? '&keyword=' + encodeURIComponent(kw) : '');
        candidateSelect.innerHTML = '<option value="">加载中…</option>';
        request(url).then(function (res) {
            if (!res || res.code !== 0) { throw new Error((res && res.message) || '加载失败'); }
            var list = res.data || [];
            if (!list.length) {
                candidateSelect.innerHTML = '<option value="">没有可加入的用户</option>';
                return;
            }
            candidateSelect.innerHTML = '<option value="">请选择用户</option>' + list.map(function (u) {
                // 曾在本单位的人会带 status=LEFT，标出来，加入时服务端会自动走"恢复"
                var suffix = (u.status === 'LEFT' ? '（曾在本单位，可恢复）' : '');
                return '<option value="' + u.userId + '">' + u.account + ' / ' + (u.realName || '未填姓名') + suffix + '</option>';
            }).join('');
        }).catch(function (e) {
            candidateSelect.innerHTML = '<option value="">加载失败</option>';
            showError('候选人加载失败：' + e.message);
        });
    }

    /* ---------- 加入 / 重新加入 ---------- */
    function join(userId, duty) {
        if (!userId) { showError('请先选择一个用户'); return; }
        clearError();
        addBtn.disabled = true;
        postForm(SAVE_URL, { orgId: ORG_ID, userId: userId, duty: duty }).then(function (res) {
            if (!res || res.code !== 0) { throw new Error((res && res.message) || '加入失败'); }
            location.reload();
        }).catch(function (e) {
            addBtn.disabled = false;
            showError('加入失败：' + e.message);
        });
    }

    if (addBtn) {
        addBtn.addEventListener('click', function () {
            join(candidateSelect ? candidateSelect.value : '', dutySelect ? dutySelect.value : '');
        });
    }

    if (keywordInput) {
        var timer = null;
        keywordInput.addEventListener('input', function () {
            clearTimeout(timer);
            timer = setTimeout(loadCandidates, 350);
        });
    }

    /* ---------- 行内操作（事件委托，行是 JSP 直出的） ---------- */
    panel.addEventListener('click', function (event) {
        var removeBtn = event.target.closest('[data-member-remove]');
        if (removeBtn && !removeBtn.disabled) {
            var memberId = removeBtn.getAttribute('data-member-remove');
            if (!window.confirm('确定把该成员移出本单位？\n移出后状态变「已离岗」，记录保留，需要时可以再点「重新加入」。')) {
                return;
            }
            removeBtn.disabled = true;
            postForm(REMOVE_URL, { memberId: memberId }).then(function (res) {
                if (!res || res.code !== 0) { throw new Error((res && res.message) || '移出失败'); }
                location.reload();
            }).catch(function (e) {
                removeBtn.disabled = false;
                showError('移出失败：' + e.message);
            });
            return;
        }

        var rejoinBtn = event.target.closest('[data-member-rejoin]');
        if (rejoinBtn && !rejoinBtn.disabled) {
            var userId = rejoinBtn.getAttribute('data-member-rejoin');
            if (!window.confirm('把该用户重新加入本单位？\n职务默认「作业人员」，加入后可以在表格里改。')) {
                return;
            }
            rejoinBtn.disabled = true;
            join(userId, '作业人员');
        }
    });

    /* ---------- 职务下拉：改了立刻提交 ---------- */
    panel.addEventListener('change', function (event) {
        var sel = event.target.closest('[data-member-duty]');
        if (!sel) { return; }
        var memberId = sel.getAttribute('data-member-duty');
        var duty = sel.value;
        sel.disabled = true;
        postForm(DUTY_URL, { memberId: memberId, duty: duty }).then(function (res) {
            if (!res || res.code !== 0) { throw new Error((res && res.message) || '修改失败'); }
            location.reload();
        }).catch(function (e) {
            sel.disabled = false;
            showError('修改职务失败：' + e.message);
        });
    });

    loadCandidates();
})();
