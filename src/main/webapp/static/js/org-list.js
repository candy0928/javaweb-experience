/*
 * org-list.js —— 成员7：单位列表的「启用 / 停用」按钮
 *
 * 只做一件事：把行内启停按钮 POST 到 /api/org/status，成功后刷新列表。
 * 单位不提供删除（下面挂着成员/项目/作业区，删了 org_id 就指空），
 * 所以本页没有批量删除那套 ListUI 逻辑。
 *
 * 接口地址由 JSP 通过 data-status-url 传进来（2026-12-04 前缀统一为 /api/org/**），
 * 这里不再从 location.pathname 反推，页面路由怎么改都不会把接口算错。
 */
(function () {
    'use strict';

    var panel = document.getElementById('org-list');
    if (!panel) { return; }

    var STATUS_URL = panel.getAttribute('data-status-url') || '/api/org/status';

    function post(url, params) {
        var body = new URLSearchParams();
        Object.keys(params).forEach(function (k) { body.append(k, params[k]); });
        return fetch(url, {
            method: 'POST',
            credentials: 'same-origin',
            headers: {
                'Content-Type': 'application/x-www-form-urlencoded;charset=UTF-8',
                'X-Requested-With': 'XMLHttpRequest'
            },
            body: body.toString()
        }).then(function (res) {
            if (res.status === 401) { throw new Error('登录已失效，请重新登录'); }
            return res.json().catch(function () {
                throw new Error('服务器返回格式异常（HTTP ' + res.status + '）');
            });
        });
    }

    document.addEventListener('click', function (event) {
        var btn = event.target.closest('[data-org-status]');
        if (!btn || btn.disabled) { return; }
        var id = btn.getAttribute('data-org-status');
        var target = btn.getAttribute('data-org-target');
        var word = target === 'INACTIVE' ? '停用' : '启用';
        var tip = target === 'INACTIVE'
            ? '\n停用前会检查：本单位下如果还有启用中的作业区，会被拒绝并提示先停用作业区。'
            : '\n启用后该单位可以继续被选择、建项目与作业区。';
        if (!window.confirm('确定' + word + '这个单位？' + tip)) {
            return;
        }
        btn.disabled = true;
        var oldText = btn.textContent;
        btn.textContent = '处理中…';
        post(STATUS_URL, { id: id, status: target }).then(function (res) {
            if (!res || res.code !== 0) {
                throw new Error((res && res.message) || '操作失败');
            }
            location.reload();
        }).catch(function (error) {
            btn.disabled = false;
            btn.textContent = oldText;
            window.alert(word + '失败：' + error.message);
        });
    });
})();
