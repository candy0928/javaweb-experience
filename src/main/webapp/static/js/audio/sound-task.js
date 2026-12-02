(function () {
    'use strict';
    var root = document.querySelector('[data-sound-page]');
    if (!root) return;
    var upload = root.querySelector('[data-sound-upload]'), fileInput = root.querySelector('[data-sound-file]');
    var uploadButton = root.querySelector('[data-sound-upload-button]'), start = root.querySelector('[data-sound-create-button]');
    var fileId = root.querySelector('[data-sound-file-id]'), feedback = root.querySelector('[data-sound-feedback]');
    var player = root.querySelector('[data-sound-player]'), audio = root.querySelector('[data-sound-audio]');
    var filename = root.querySelector('[data-sound-filename]'), progress = root.querySelector('[data-sound-progress]');
    var busy = false, localUrl = null;
    function message(text, error) { feedback.textContent = text; feedback.classList.toggle('is-error', !!error); }
    function release() { if (localUrl) URL.revokeObjectURL(localUrl); localUrl = null; }
    fileInput.addEventListener('change', function () {
        release(); fileId.value = ''; start.disabled = true;
        var file = fileInput.files[0];
        player.hidden = !file;
        if (!file) { audio.removeAttribute('src'); audio.load(); return; }
        filename.textContent = file.name; localUrl = URL.createObjectURL(file); audio.src = localUrl;
        message('可以本地试听；上传成功后才会创建识别任务。');
    });
    audio.addEventListener('error', function () { var hint = root.querySelector('[data-sound-playback-hint]'); hint.textContent = '浏览器暂不能播放此音频，请尝试标准PCM WAV文件。'; });
    upload.addEventListener('submit', async function (event) {
        event.preventDefault(); if (busy) return;
        var file = fileInput.files[0];
        if (!file) { message('请选择音频文件。', true); return; }
        if (!/\.(mp3|wav)$/i.test(file.name)) { message('仅支持 MP3 或 WAV 音频。', true); return; }
        if (!file.size) { message('不能上传空音频。', true); return; }
        if (file.size > 10 * 1024 * 1024) { message('音频文件不能超过 10MB', true); return; }
        busy = true; fileInput.disabled = true; uploadButton.disabled = true; start.disabled = true;
        fileId.value = ''; progress.hidden = false; progress.value = 0; message('正在准备上传…');
        function finish() { busy = false; fileInput.disabled = false; uploadButton.disabled = false; progress.hidden = true; }
        try {
            // 使用成员2页面生成的上传令牌，不私自定义第二套文件上传鉴权。
            var tokenResponse = await fetch(root.dataset.csrfPage, {credentials: 'same-origin', headers: {'X-Requested-With': 'XMLHttpRequest'}});
            if (!tokenResponse.ok || tokenResponse.redirected) throw new Error('登录已失效，请重新登录。');
            var tokenDocument = new DOMParser().parseFromString(await tokenResponse.text(), 'text/html');
            var token = tokenDocument.getElementById('m2Csrf');
            if (!token || !token.value) throw new Error('无法取得上传令牌，请刷新页面重试。');
            var data = new FormData(); data.append('file', file);
            var xhr = new XMLHttpRequest(); xhr.open('POST', upload.action); xhr.timeout = 120000;
            xhr.setRequestHeader('X-Requested-With', 'XMLHttpRequest'); xhr.setRequestHeader('X-CSRF-Token', token.value);
            xhr.upload.onprogress = function (event) { if (event.lengthComputable) progress.value = event.loaded / event.total * 100; };
            xhr.onerror = function () { finish(); message('上传连接失败，文件已保留，请重试。', true); };
            xhr.ontimeout = function () { finish(); message('上传超时，文件可能已保存，请先到“我的文件”核对。', true); };
            xhr.onload = function () {
                finish(); var result;
                try { result = JSON.parse(xhr.responseText); } catch (ignored) { message('文件服务响应异常，请稍后重试。', true); return; }
                if (xhr.status < 200 || xhr.status >= 300 || result.code !== 0) { message(result.message || '上传失败，请重试。', true); return; }
                if (!result.data || result.data.mediaType !== 'AUDIO' || !/^\d+$/.test(String(result.data.fileId))) { message('返回的文件信息无效，请刷新重试。', true); return; }
                release(); fileId.value = result.data.fileId; filename.textContent = result.data.originalName;
                audio.src = root.dataset.context + '/api/file/' + result.data.fileId + '/content'; player.hidden = false; start.disabled = false;
                message('音频上传成功，可以试听并开始模拟辨识。');
            };
            message('正在上传音频…'); xhr.send(data);
        } catch (error) { finish(); message(error.message || '上传失败，请重试。', true); }
    });
    root.querySelector('[data-sound-create]').addEventListener('submit', function (event) {
        if (busy || !fileId.value) { event.preventDefault(); message('请先完成音频上传。', true); return; }
        if (start.disabled) { event.preventDefault(); return; }
        start.disabled = true; uploadButton.disabled = true; fileInput.disabled = true; start.textContent = '正在创建并处理任务…';
    });
    window.addEventListener('pagehide', release);
}());
