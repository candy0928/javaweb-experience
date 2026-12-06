(function () {
    'use strict';
    document.querySelectorAll('[data-question-submit]').forEach(function (form) {
        form.addEventListener('submit', function (event) {
            var pending = document.querySelector('[data-m5-upload] [data-m5-upload-input]');
            if (pending && pending.files && pending.files.length) {
                event.preventDefault();
                var pendingStatus = document.querySelector('[data-m5-upload] [data-m5-upload-status]');
                if (pendingStatus) pendingStatus.textContent = '请先点“上传附件”完成上传，再提交。';
                return;
            }
            form.querySelectorAll('button[type="submit"]').forEach(function (button) { button.disabled = true; });
            var loading = form.querySelector('[data-question-loading]');
            if (loading) loading.hidden = false;
        });
    });
    window.addEventListener('pageshow', function () {
        document.querySelectorAll('[data-question-submit] button[type="submit"]').forEach(function (button) { button.disabled = false; });
        document.querySelectorAll('[data-question-loading]').forEach(function (node) { node.hidden = true; });
    });

    // 附件上传：只提交 file 字段，CSRF 走请求头；上传完成前禁用提交按钮。
    var block = document.querySelector('[data-m5-upload]');
    if (!block) return;
    var input = block.querySelector('[data-m5-upload-input]');
    var button = block.querySelector('[data-m5-upload-button]');
    var status = block.querySelector('[data-m5-upload-status]');
    var list = block.querySelector('[data-m5-upload-list]');
    var ids = document.querySelector('[data-m5-upload-ids]');
    var form = ids ? ids.form : null;
    var uploading = 0;
    var attached = [];

    function setBusy(busy) {
        uploading += busy ? 1 : -1;
        if (uploading < 0) uploading = 0;
        var disabled = uploading > 0;
        if (button) button.disabled = disabled;
        if (form) form.querySelectorAll('button[type="submit"]').forEach(function (submit) { submit.disabled = disabled; });
    }
    function syncIds() { if (ids) ids.value = attached.join(','); }
    function render() {
        if (!list) return;
        list.textContent = '';
        attached.forEach(function (fileId) {
            var item = document.createElement('li');
            item.setAttribute('data-file-id', fileId);
            item.textContent = '附件 #' + fileId;
            list.appendChild(item);
        });
    }
    function upload() {
        var file = input && input.files && input.files[0];
        if (!file) { if (status) status.textContent = '请选择要上传的文件。'; return; }
        var body = new FormData();
        body.append('file', file);
        setBusy(true);
        if (status) status.textContent = '正在上传…';
        fetch(block.getAttribute('data-upload-url'), {
            method: 'POST',
            credentials: 'same-origin',
            headers: { 'X-CSRF-Token': block.getAttribute('data-upload-csrf') },
            body: body
        }).then(function (response) {
            return response.json().catch(function () { return null; }).then(function (data) {
                if (!response.ok || !data || !data.data || !data.data.fileId) {
                    throw new Error(data && data.message ? data.message : '上传失败，请重试。');
                }
                return data.data.fileId;
            });
        }).then(function (fileId) {
            if (attached.indexOf(fileId) < 0) attached.push(fileId);
            syncIds(); render();
            if (input) input.value = '';
            if (status) status.textContent = '已上传 ' + attached.length + ' 个附件。';
        }).catch(function (error) {
            if (status) status.textContent = error.message || '上传失败，请重试。';
        }).then(function () { setBusy(false); });
    }
    if (button) button.addEventListener('click', upload);
    if (input) input.addEventListener('change', function () { if (input.files && input.files.length) upload(); });
    var clear = block.querySelector('[data-m5-upload-clear]');
    if (clear) clear.addEventListener('click', function () {
        if (input) input.value = '';
        if (status) status.textContent = '';
    });
}());
