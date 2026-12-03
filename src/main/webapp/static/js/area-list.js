/*
 * area-list.js —— 成员7：作业区列表的「启用 / 停用」按钮
 *
 * 只做一件事：把行内启停按钮 POST 到 /area/api/status，成功后刷新列表。
 * 批量删除不在这里：那是成员3 的 ListUI 统一机制（list-ui.js），
 * 本页只负责把 data-can-delete / data-delete-url 等属性喂给它。
 */
(function () {
    'use strict';

    var CTX = (function () {
        // 列表页路径是 /上下文/area/list，取 /上下文 这一段
        var path = location.pathname;
        var idx = path.indexOf('/area/list');
        return idx > 0 ? path.substring(0, idx) : (document.body.getAttribute('data-ctx') || '');
    })();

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
        var btn = event.target.closest('[data-area-status]');
        if (!btn || btn.disabled) { return; }
        var id = btn.getAttribute('data-area-status');
        var target = btn.getAttribute('data-area-target');
        var word = target === 'INACTIVE' ? '停用' : '启用';
        if (!window.confirm('确定' + word + '这个作业区？\n停用后不能再为它建新任务，已有任务与边界版本都会保留。')) {
            return;
        }
        btn.disabled = true;
        var oldText = btn.textContent;
        btn.textContent = '处理中…';
        post(CTX + '/area/api/status', { id: id, status: target }).then(function (res) {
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
