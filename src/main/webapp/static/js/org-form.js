/*
 * org-form.js —— 成员7：单位新建 / 编辑表单提交
 *
 * 为什么走 JSON 接口而不是传统表单 POST：
 *   ① 和作业区模块一致，错误能用 Result{code,message} 统一回显，不用整页刷新丢输入；
 *   ② 服务端校验（重名、长度）返回 409/422 时，用户还留在原页面，改一个字再提交即可。
 */
(function () {
    'use strict';

    var panel = document.getElementById('org-form');
    if (!panel) { return; }

    var mode = panel.getAttribute('data-mode') || 'new';
    var orgId = panel.getAttribute('data-org-id');
    var saveUrl = panel.getAttribute('data-save-url');
    var updateUrl = panel.getAttribute('data-update-url');
    var backUrl = panel.getAttribute('data-back-url');
    var errorBox = document.getElementById('orgFormError');
    var btn = document.getElementById('btnSaveOrg');

    function value(id) {
        var el = document.getElementById(id);
        return el ? el.value.trim() : '';
    }

    function showError(msg) {
        if (!errorBox) { window.alert(msg); return; }
        errorBox.textContent = msg;
        errorBox.hidden = false;
    }

    function clearError() {
        if (errorBox) { errorBox.hidden = true; }
    }

    /* ---------- 重置：回到刚打开页面时的样子 ---------- */
    // 编辑页恢复成库里的值，新建页清空；不再用"取消"跳回列表，那和右上角「返回列表」重了
    var INITIAL = {
        orgName: value('orgName'),
        orgCode: value('orgCode'),
        contact: value('contact'),
        intro: value('intro')
    };

    function resetForm() {
        clearError();
        ['orgName', 'orgCode', 'contact', 'intro'].forEach(function (id) {
            var el = document.getElementById(id);
            if (el) { el.value = INITIAL[id]; }
        });
    }

    var btnReset = document.getElementById('btnResetOrg');
    if (btnReset) { btnReset.addEventListener('click', resetForm); }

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
            return res.json().catch(function () {
                throw new Error('服务器返回格式异常（HTTP ' + res.status + '）');
            });
        });
    }

    if (btn) {
        btn.addEventListener('click', function () {
            clearError();
            var name = value('orgName');
            if (!name) { showError('请填写单位名称'); return; }

            var payload = {
                orgName: name,
                orgCode: value('orgCode'),
                contact: value('contact'),
                intro: value('intro')
            };
            var url = saveUrl;
            if (mode === 'edit') {
                if (!orgId) { showError('缺少单位 id，请返回列表重新进入'); return; }
                payload.id = parseInt(orgId, 10);
                url = updateUrl;
            }

            var oldText = btn.textContent;
            btn.disabled = true;
            btn.textContent = '保存中…';
            post(url, payload).then(function (res) {
                if (!res || res.code !== 0) {
                    throw new Error((res && res.message) || '保存失败');
                }
                // 成功要有回执：直接跳走用户不知道存没存上
                var d = res.data || {};
                btn.disabled = false;
                btn.textContent = oldText;
                window.alert((mode === 'edit' ? '修改已保存：' : '单位已创建：')
                    + (d.orgName || payload.orgName)
                    + '\n即将返回单位列表');
                location.href = backUrl;
            }).catch(function (error) {
                btn.disabled = false;
                btn.textContent = oldText;
                showError('保存失败：' + error.message);
            });
        });
    }
})();
