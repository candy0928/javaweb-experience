/*
 * project-list.js —— 成员7：项目列表的停用/启用、删除
 *
 * 两个动作都是 form 方式 POST（项目接口的参数是单个 id，不用 JSON）：
 *   · 停用：项目下还有野外任务时，服务端返回 409，把原话展示给用户
 *   · 删除：同样先查任务；有任务只能停用
 */
(function () {
    'use strict';

    var panel = document.getElementById('project-list');
    if (!panel) { return; }

    var STATUS_URL = panel.getAttribute('data-status-url');
    // 单条删除走 /api/project/delete；批量删除由公共 list-ui.js 用 data-delete-url 处理
    var DELETE_URL = panel.getAttribute('data-single-delete-url') || panel.getAttribute('data-delete-url');
    var errorBox = document.getElementById('projectError');

    function showError(msg) {
        if (!errorBox) { window.alert(msg); return; }
        errorBox.textContent = msg;
        errorBox.hidden = false;
        errorBox.scrollIntoView({ block: 'nearest' });
    }

    function clearError() {
        if (errorBox) { errorBox.hidden = true; }
    }

    function post(url, body) {
        return fetch(url, {
            method: 'POST',
            credentials: 'same-origin',
            headers: {
                'Content-Type': 'application/x-www-form-urlencoded;charset=UTF-8',
                'X-Requested-With': 'XMLHttpRequest'
            },
            body: body
        }).then(function (res) {
            if (res.status === 401) { throw new Error('登录已失效，请重新登录'); }
            return res.json();
        }).then(function (res) {
            if (!res || res.code !== 0) { throw new Error((res && res.message) || '操作失败'); }
            return res;
        });
    }

    panel.addEventListener('click', function (event) {
        var statusBtn = event.target.closest('[data-project-status]');
        if (statusBtn && !statusBtn.disabled) {
            clearError();
            var id = statusBtn.getAttribute('data-project-status');
            var target = statusBtn.getAttribute('data-target-status');
            var word = target === 'INACTIVE' ? '停用' : '启用';
            if (!window.confirm('确定' + word + '这个项目？\n停用后作业人员将看不到该项目下的任务。')) { return; }
            statusBtn.disabled = true;
            post(STATUS_URL, 'id=' + encodeURIComponent(id) + '&status=' + encodeURIComponent(target))
                .then(function () { location.reload(); })
                .catch(function (e) {
                    statusBtn.disabled = false;
                    showError(word + '失败：' + e.message);
                });
            return;
        }

        var delBtn = event.target.closest('[data-project-delete]');
        if (delBtn && !delBtn.disabled) {
            clearError();
            var pid = delBtn.getAttribute('data-project-delete');
            if (!window.confirm('确定删除这个项目？\n下面还挂着野外任务的项目不允许删除，只能停用。')) { return; }
            delBtn.disabled = true;
            post(DELETE_URL, 'id=' + encodeURIComponent(pid))
                .then(function () { location.reload(); })
                .catch(function (e) {
                    delBtn.disabled = false;
                    showError('删除失败：' + e.message);
                });
        }
    });
})();
