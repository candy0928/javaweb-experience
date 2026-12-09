/*
 * site-list.js —— 成员7：样点列表的删除按钮
 *
 * 样点删除是逻辑删，且服务端会先查 observation 是否引用；
 * 有引用就 409，页面把服务端的话原样告诉用户即可。
 */
(function () {
    'use strict';

    var panel = document.getElementById('site-list');
    if (!panel) { return; }

    // 单条删除走 /api/site/delete；批量删除由公共 list-ui.js 用 data-delete-url 处理
    var DELETE_URL = panel.getAttribute('data-single-delete-url') || panel.getAttribute('data-delete-url');
    var errorBox = document.getElementById('siteError');

    function showError(msg) {
        if (!errorBox) { window.alert(msg); return; }
        errorBox.textContent = msg;
        errorBox.hidden = false;
        errorBox.scrollIntoView({ block: 'nearest' });
    }

    panel.addEventListener('click', function (event) {
        var btn = event.target.closest('[data-site-delete]');
        if (!btn || btn.disabled) { return; }
        var id = btn.getAttribute('data-site-delete');
        if (!window.confirm('确定删除这个样点？\n被观察记录引用过的样点会被拒绝删除，这是保护历史数据。')) {
            return;
        }
        var body = new URLSearchParams();
        body.append('id', id);
        btn.disabled = true;
        fetch(DELETE_URL, {
            method: 'POST',
            credentials: 'same-origin',
            headers: {
                'Content-Type': 'application/x-www-form-urlencoded;charset=UTF-8',
                'X-Requested-With': 'XMLHttpRequest'
            },
            body: body.toString()
        }).then(function (res) {
            if (res.status === 401) { throw new Error('登录已失效，请重新登录'); }
            return res.json();
        }).then(function (res) {
            if (!res || res.code !== 0) { throw new Error((res && res.message) || '删除失败'); }
            location.reload();
        }).catch(function (e) {
            btn.disabled = false;
            showError('删除失败：' + e.message);
        });
    });
})();
