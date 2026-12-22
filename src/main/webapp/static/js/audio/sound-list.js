/* 知音历史和文件共用单条、批量删除交互。 */
(function () {
    'use strict';
    document.querySelectorAll('[data-sound-list]').forEach(function (root) {
        var busy = false, pending = [], trigger = null;
        var dialog = root.querySelector('[data-list-dialog]');
        var feedback = root.querySelector('[data-list-feedback]');
        var label = root.dataset.objectLabel;
        var storageKey = 'senzhi:audio-list:' + root.id + ':' + location.pathname;
        var rows = function () { return Array.from(root.querySelectorAll('[data-list-row]')); };
        var selected = function () { return rows().filter(function (row) { return row.checked; }).map(function (row) { return row.value; }); };
        var canDelete = function () { return root.dataset.canDelete === 'true' && !!root.dataset.deleteUrl; };
        function tell(message, error) {
            feedback.hidden = false;
            feedback.textContent = message;
            feedback.classList.toggle('sz-alert-error', !!error);
        }
        function remember(message) {
            try { sessionStorage.setItem(storageKey, JSON.stringify(message)); } catch (ignored) { /* 页面内提示仍保留。 */ }
        }
        function showResult(result) {
            tell(result.message, !!(result.failList && result.failList.length));
            if (!result.failList || !result.failList.length) return;
            var list = document.createElement('ul');
            result.failList.forEach(function (item) {
                var li = document.createElement('li');
                li.textContent = label + ' #' + item.id + '：' + item.reason;
                list.appendChild(li);
            });
            feedback.appendChild(list);
        }
        function update() {
            var allRows = rows(), ids = selected();
            root.querySelectorAll('[data-list-all]').forEach(function (input) {
                input.disabled = busy || !allRows.length;
                input.checked = allRows.length > 0 && ids.length === allRows.length;
                input.indeterminate = ids.length > 0 && ids.length < allRows.length;
            });
            root.querySelector('[data-list-count]').textContent = ids.length;
            root.querySelector('[data-list-clear]').disabled = busy || !ids.length;
            var reason = canDelete() ? '' : '当前账号没有删除权限。';
            var batch = root.querySelector('[data-list-delete]');
            batch.disabled = busy || !canDelete() || !ids.length;
            batch.title = reason;
            var hint = root.querySelector('[data-list-delete-reason]');
            hint.textContent = busy ? '正在处理，请稍候。' : reason;
            hint.hidden = !hint.textContent;
            root.querySelectorAll('[data-list-delete-one]').forEach(function (button) {
                button.disabled = busy || !canDelete();
                button.title = reason;
            });
            allRows.forEach(function (row) {
                row.disabled = busy;
                row.closest('tr').classList.toggle('is-selected', row.checked);
            });
        }
        function clearSelection() { rows().forEach(function (row) { row.checked = false; }); update(); }
        function close() {
            if (dialog.open) dialog.close();
            pending = [];
            if (trigger && trigger.isConnected) trigger.focus();
        }
        function confirm(ids, button) {
            if (busy || !canDelete() || !ids.length) return;
            pending = ids.slice(); trigger = button;
            dialog.querySelector('h2').textContent = ids.length === 1 ? '确认删除' : '确认批量删除';
            dialog.setAttribute('aria-label', dialog.querySelector('h2').textContent);
            dialog.querySelector('[data-list-confirm-summary]').textContent = '即将删除 ' + ids.length + ' 条' + label + '。';
            dialog.querySelector('[data-list-confirm-impact]').textContent = root.dataset.deleteImpact;
            dialog.showModal();
            dialog.querySelector('[data-list-cancel]').focus();
        }
        async function remove(ids) {
            if (busy || !canDelete() || !ids.length) return;
            var endpoint = new URL(root.dataset.deleteUrl, location.href);
            if (endpoint.origin !== location.origin || !root.dataset.csrf) { tell('页面已过期，请刷新后重试。', true); return; }
            busy = true; root.setAttribute('aria-busy', 'true'); update();
            var body = new URLSearchParams();
            ids.forEach(function (id) { body.append('ids[]', id); });
            var abort = new AbortController(), timer = setTimeout(function () { abort.abort(); }, 25000);
            try {
                var response = await fetch(endpoint.href, {
                    method: 'POST', credentials: 'same-origin', signal: abort.signal,
                    headers: {'Content-Type': 'application/x-www-form-urlencoded;charset=UTF-8', 'X-Requested-With': 'XMLHttpRequest', 'X-CSRF-Token': root.dataset.csrf},
                    body: body.toString()
                });
                if (response.redirected || response.status === 401) throw new Error('登录已失效，请重新登录并核对任务状态。');
                var result = await response.json();
                if (!response.ok || result.code !== 0) throw new Error(result.message || '删除未完成，请刷新核对。');
                var data = result.data;
                if (!data || !Number.isInteger(data.successCount) || data.successCount < 0 || !Array.isArray(data.failList) || data.successCount + data.failList.length !== ids.length)
                    throw new Error('返回的处理数量不完整，请刷新核对，勿重复提交。');
                var notice = {message: '删除成功 ' + data.successCount + ' 条，失败 ' + data.failList.length + ' 条。', failList: data.failList};
                showResult(notice); clearSelection();
                if (data.successCount > 0) {
                    var size = Number(root.dataset.pageSize), remaining = Math.max(0, Number(root.dataset.total) - data.successCount);
                    var last = Math.max(1, Math.ceil(remaining / size));
                    var url = new URL(location.href);
                    url.searchParams.set('pageNum', Math.min(Number(root.dataset.pageNum), last));
                    url.searchParams.set('pageSize', size);
                    remember(notice); location.assign(url.href);
                }
            } catch (error) {
                tell(error.name === 'AbortError' ? '请求超时，部分任务可能已处理，请刷新核对，勿重复提交。' : '处理未完成：' + error.message, true);
            } finally {
                clearTimeout(timer); busy = false; root.removeAttribute('aria-busy'); update();
            }
        }
        root.addEventListener('change', function (event) {
            if (event.target.matches('[data-list-all]')) rows().forEach(function (row) { row.checked = event.target.checked; });
            if (event.target.matches('[data-list-all], [data-list-row]')) update();
            if (event.target.closest('[data-list-filter]')) { clearSelection(); tell('筛选条件已改变，已清空本页选择。'); }
        });
        root.addEventListener('input', function (event) {
            if (event.target.closest('[data-list-filter]') && selected().length) { clearSelection(); tell('筛选条件已改变，已清空本页选择。'); }
        });
        root.addEventListener('submit', function (event) {
            if (event.target.matches('[data-list-filter]')) { clearSelection(); remember({message: '查询已更新，已清空本页选择。'}); }
        });
        root.addEventListener('click', function (event) {
            var button = event.target.closest('button, a');
            if (!button || busy) return;
            if (button.matches('[data-list-clear]')) { clearSelection(); tell('已取消本页选择。'); }
            if (button.matches('[data-list-delete]')) confirm(selected(), button);
            if (button.matches('[data-list-delete-one]')) confirm([button.dataset.listDeleteOne], button);
            if (button.matches('[data-list-cancel]')) close();
            if (button.matches('[data-list-confirm]')) { var ids = pending.slice(); close(); remove(ids); }
            if (button.matches('[data-list-reset]')) { clearSelection(); remember({message: '已重置查询并清空选择。'}); }
            if (button.matches('a[data-list-page]')) { clearSelection(); remember({message: '分页已更新，已清空本页选择。'}); }
        });
        dialog.addEventListener('cancel', function (event) { event.preventDefault(); close(); });
        window.addEventListener('pageshow', clearSelection);
        clearSelection();
        try { var previous = sessionStorage.getItem(storageKey); sessionStorage.removeItem(storageKey); if (previous) showResult(JSON.parse(previous)); } catch (ignored) { /* 禁用存储时不影响列表操作。 */ }
    });
}());
