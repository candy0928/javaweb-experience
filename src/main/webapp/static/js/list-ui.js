/* 成员3：同页选择、分页、批量删除机制。权限与删除规则始终由服务端校验。 */
(function (global) {
    'use strict';
    var instances = new WeakMap();
    function ListUI(root) {
        this.root = root;
        this.busy = false;
        this.selectedIds = [];
        this.pendingIds = [];
        this.returnFocus = null;
        this.feedback = root.querySelector('[data-list-feedback]');
        this.dialog = root.querySelector('[data-list-dialog]');
        this.storageKey = 'senzhi:list:' + location.pathname + ':' + root.id;
        this.bind();
        this.reset();
        try {
            var notice = sessionStorage.getItem(this.storageKey);
            sessionStorage.removeItem(this.storageKey);
            if (notice) this.showResult(JSON.parse(notice));
        } catch (ignored) { /* 存储被禁用时，仍保留页面内反馈。 */ }
    }
    ListUI.prototype.rows = function () {
        return Array.from(this.root.querySelectorAll('[data-list-row]'));
    };
    ListUI.prototype.reason = function () {
        if (this.busy) return '正在处理，请稍候。';
        if (this.root.dataset.canDelete !== 'true') return this.root.dataset.deleteReason || '当前账号没有删除权限。';
        if (!this.root.dataset.deleteUrl) return '此模块尚未提供删除接口。';
        if (!this.selectedIds.length) return '请先选择需要删除的记录。';
        return '删除前将再次确认，服务端会逐条检查权限与关联数据。';
    };
    ListUI.prototype.update = function () {
        var self = this;
        var rows = this.rows();
        var selectable = rows.filter(function (row) { return !row.disabled || self.busy; });
        this.selectedIds = Array.from(new Set(rows.filter(function (row) { return row.checked; }).map(function (row) { return row.value; })));
        rows.forEach(function (row) {
            var tr = row.closest('tr');
            if (tr) tr.classList.toggle('is-selected', row.checked);
        });
        this.root.querySelectorAll('[data-list-all]').forEach(function (all) {
            all.disabled = self.busy || !selectable.length;
            var count = selectable.filter(function (row) { return row.checked; }).length;
            all.checked = selectable.length > 0 && count === selectable.length;
            all.indeterminate = count > 0 && count < selectable.length;
        });
        this.root.querySelectorAll('[data-list-count]').forEach(function (n) { n.textContent = self.selectedIds.length; });
        this.root.querySelectorAll('[data-list-clear]').forEach(function (button) { button.disabled = self.busy || !self.selectedIds.length; });
        var canDelete = !this.busy && this.root.dataset.canDelete === 'true' && !!this.root.dataset.deleteUrl && this.selectedIds.length > 0;
        this.root.querySelectorAll('[data-list-delete]').forEach(function (button) { button.disabled = !canDelete; button.title = self.reason(); });
        this.root.querySelectorAll('[data-list-delete-one]').forEach(function (button) {
            button.disabled = self.busy || self.root.dataset.canDelete !== 'true' || !self.root.dataset.deleteUrl;
            if (button.disabled) button.title = self.reason();
        });
        var hint = this.root.querySelector('[data-list-delete-reason]');
        if (hint) hint.textContent = this.reason();
    };
    ListUI.prototype.reset = function () {
        this.rows().forEach(function (row) { row.checked = false; });
        this.update();
    };
    ListUI.prototype.tell = function (message, error) {
        if (!this.feedback) return;
        this.feedback.hidden = false;
        this.feedback.classList.toggle('sz-alert-error', !!error);
        this.feedback.classList.toggle('sz-alert-info', !error);
        this.feedback.textContent = message;
    };
    ListUI.prototype.showResult = function (result) {
        this.tell(result.message, result.error || (result.failList && result.failList.length > 0));
        if (this.feedback && result.failList && result.failList.length) {
            var ul = document.createElement('ul');
            result.failList.forEach(function (item) {
                var li = document.createElement('li');
                li.textContent = '记录 ' + item.id + '：' + item.reason;
                ul.appendChild(li);
            });
            this.feedback.appendChild(ul);
        }
    };
    ListUI.prototype.remember = function (result) {
        try { sessionStorage.setItem(this.storageKey, JSON.stringify(result)); } catch (ignored) { this.showResult(result); }
    };
    ListUI.prototype.closeDialog = function () {
        if (this.dialog && this.dialog.open) this.dialog.close();
        this.pendingIds = [];
        if (this.returnFocus) this.returnFocus.focus();
    };
    ListUI.prototype.confirmDelete = function (ids, trigger) {
        if (this.busy || this.root.dataset.canDelete !== 'true' || !this.root.dataset.deleteUrl || !ids.length) return;
        this.pendingIds = ids.slice();
        this.returnFocus = trigger;
        var label = this.root.dataset.objectLabel || '记录';
        var summary = '即将删除 ' + ids.length + ' 条' + label + '。';
        var impact = this.root.dataset.deleteImpact || '删除将按所属模块规则执行，相关历史可能被归档或保留。';
        if (this.dialog && typeof this.dialog.showModal === 'function') {
            this.dialog.querySelector('[data-list-confirm-summary]').textContent = summary;
            this.dialog.querySelector('[data-list-confirm-impact]').textContent = impact;
            this.dialog.showModal();
            this.dialog.querySelector('[data-list-cancel]').focus();
        } else if (global.confirm(summary + '\n' + impact)) {
            this.deleteIds(ids);
        }
    };
    ListUI.prototype.bind = function () {
        var self = this;
        this.root.addEventListener('change', function (event) {
            if (event.target.matches('[data-list-all]')) {
                self.rows().forEach(function (row) { if (!row.disabled) row.checked = event.target.checked; });
            }
            if (event.target.matches('[data-list-all], [data-list-row]')) self.update();
            if (event.target.closest('[data-list-filter]')) {
                self.reset(); self.tell('筛选条件已改变，已清空本页选择。');
            }
        });
        this.root.addEventListener('submit', function (event) {
            if (event.target.matches('[data-list-filter]')) { self.reset(); self.remember({message: '筛选已更新，已清空本页选择。'}); }
        });
        this.root.addEventListener('click', function (event) {
            var button = event.target.closest('button, a');
            if (!button) return;
            if (button.matches('[data-list-clear]')) { self.reset(); self.tell('已取消本页全部选择。'); }
            if (button.matches('[data-list-reset]') && !self.busy) { self.reset(); self.remember({message: '已重置筛选并清空选择。'}); }
            if (button.matches('[data-list-delete]')) self.confirmDelete(self.selectedIds, button);
            if (button.matches('[data-list-delete-one]')) self.confirmDelete([button.dataset.listDeleteOne], button);
            if (button.matches('[data-list-cancel]')) self.closeDialog();
            if (button.matches('[data-list-confirm]')) {
                var ids = self.pendingIds.slice(); self.closeDialog(); self.deleteIds(ids);
            }
            if (button.matches('a[data-list-page]') && !event.ctrlKey && !event.metaKey && !event.shiftKey && !event.altKey) {
                event.preventDefault();
                if (self.busy) return;
                var next = new URL(button.href, location.href);
                var current = new URL(location.href);
                // 同一路径分页时保留关键词、状态等已有筛选。
                if (next.origin === current.origin && next.pathname === current.pathname) {
                    current.searchParams.set('pageNum', button.dataset.listPage);
                    current.searchParams.set('pageSize', button.dataset.listSize);
                    next = current;
                }
                self.reset(); self.remember({message: '已更新分页，选择范围已清空。'});
                location.assign(next.href);
            }
        });
        if (this.dialog) this.dialog.addEventListener('cancel', function (event) { event.preventDefault(); self.closeDialog(); });
    };
    ListUI.prototype.deleteIds = async function (ids) {
        if (this.busy || !ids.length || this.root.dataset.canDelete !== 'true' || !this.root.dataset.deleteUrl) return;
        var endpoint = new URL(this.root.dataset.deleteUrl, location.href);
        if (endpoint.origin !== location.origin) { this.tell('删除接口必须为本站地址。', true); return; }
        this.busy = true;
        var lockedRows = this.rows().map(function (row) { var state = {row: row, disabled: row.disabled}; row.disabled = true; return state; });
        this.root.setAttribute('aria-busy', 'true'); this.update();
        var failures = [], succeeded = 0, uncertain = false;
        try {
            for (var offset = 0; offset < ids.length; offset += 100) {
                var batch = ids.slice(offset, offset + 100);
                this.tell('正在处理第 ' + (Math.floor(offset / 100) + 1) + ' 批记录，请稍候…');
                var body = new URLSearchParams();
                batch.forEach(function (id) { body.append('ids[]', id); });
                var abort = new AbortController();
                var timer = setTimeout(function () { abort.abort(); }, 20000);
                var response;
                try {
                    response = await fetch(endpoint.href, {method: 'POST', credentials: 'same-origin', headers: {'Content-Type': 'application/x-www-form-urlencoded;charset=UTF-8', 'X-Requested-With': 'XMLHttpRequest'}, body: body.toString(), signal: abort.signal});
                } finally { clearTimeout(timer); }
                if (response.status === 401) throw new Error('登录已失效，请重新登录后查看处理结果。');
                var result;
                try { result = await response.json(); } catch (ignored) { throw new Error('服务器返回格式异常，请刷新核实结果。'); }
                if (!response.ok || result.code !== 0) throw new Error(result.message || '删除未完成，请刷新核实结果。');
                var data = result.data;
                if (!data || !Number.isInteger(data.successCount) || data.successCount < 0 || !Array.isArray(data.failList) || data.successCount + data.failList.length !== batch.length) throw new Error('删除结果数量不完整，请刷新核实结果。');
                succeeded += data.successCount;
                failures = failures.concat(data.failList);
            }
        } catch (error) {
            uncertain = true;
            this.showResult({message: (succeeded ? '已确认成功 ' + succeeded + ' 条。' : '') + (error.name === 'AbortError' ? '请求超时，结果尚未确认，请刷新后核实，勿重复提交。' : error.message), failList: failures, error: true});
        } finally {
            lockedRows.forEach(function (state) { state.row.disabled = state.disabled; });
            this.busy = false; this.root.removeAttribute('aria-busy'); this.reset();
        }
        if (uncertain) return;
        var notice = {message: '处理完成：成功 ' + succeeded + ' 条，失败 ' + failures.length + ' 条。', failList: failures};
        this.showResult(notice);
        if (succeeded > 0) {
            // 用真实成功数量计算有效页，保留全部筛选。列表总数还可能受并发变化影响，后端仍需钳制页码。
            var total = Math.max(0, Number(this.root.dataset.total) - succeeded);
            var size = Number(this.root.dataset.pageSize) || 10;
            var page = Math.min(Number(this.root.dataset.pageNum) || 1, Math.max(1, Math.ceil(total / size)));
            var refresh = new URL(location.href); refresh.searchParams.set('pageNum', String(page));
            this.remember(notice); location.assign(refresh.href);
        }
    };
    function init(root) {
        if (!instances.has(root)) instances.set(root, new ListUI(root));
        return instances.get(root);
    }
    global.ListUI = {init: init, initAll: function () { document.querySelectorAll('[data-list-ui]').forEach(init); }};
    if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', global.ListUI.initAll);
    else global.ListUI.initAll();
    global.addEventListener('pageshow', function () { document.querySelectorAll('[data-list-ui]').forEach(function (root) { init(root).reset(); }); });
}(window));

/* 手机端宽表格：自动加“左右滑动”提示，未包裹的 .sz-table 自动套滚动容器（2026-12-20） */
(function () {
    function enhance() {
        if (!window.matchMedia('(max-width: 768px)').matches) return;
        document.querySelectorAll('.sz-table').forEach(function (table) {
            if (table.closest('.sz-table-scroll, .sz-audio-records .m2-table-scroll')) return;
            if (table.classList.contains('sz-table-scroll') || table.closest('dialog')) return;
            var wrap = document.createElement('div');
            wrap.className = 'sz-table-scroll';
            table.parentNode.insertBefore(wrap, table);
            wrap.appendChild(table);
        });
        document.querySelectorAll('.sz-table-scroll').forEach(function (sc) {
            var prev = sc.previousElementSibling;
            if (prev && prev.classList.contains('sz-table-hint')) return;
            var hint = document.createElement('p');
            hint.className = 'sz-table-hint';
            hint.textContent = '左右滑动查看全部列 →';
            sc.parentNode.insertBefore(hint, sc);
        });
    }
    if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', enhance);
    else enhance();
}());
