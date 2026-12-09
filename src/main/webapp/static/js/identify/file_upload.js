(function () {
  'use strict';
  const form = document.getElementById('m2Upload');
  if (!form) return;
  const input = document.getElementById('m2Image');
  const message = document.getElementById('m2Message');
  const button = document.getElementById('m2Submit');
  const progress = document.getElementById('m2Progress');
  form.addEventListener('submit', function (event) {
    event.preventDefault();
    const file = input.files[0];
    if (!file) { message.textContent = '请选择文件。'; return; }
    if (form.dataset.audioOnly === 'true' && !/\.(mp3|wav)$/i.test(file.name)) { message.textContent = '这里只能上传 MP3 或 WAV 音频。'; return; }
    if (!/\.(jpe?g|png|mp3|wav)$/i.test(file.name)) { message.textContent = '仅支持 JPG、JPEG、PNG、MP3、WAV。'; return; }
    if (file.size === 0) { message.textContent = '不能上传空文件。'; return; }
    const audio = /\.(mp3|wav)$/i.test(file.name);
    const limit = audio ? 10 * 1024 * 1024 : Number(form.dataset.limit);
    if (file.size > limit) { message.textContent = audio ? '音频文件不能超过 10MB' : '文件不能超过 20MB，请压缩或换一张图片'; return; }
    const data = new FormData(); data.append('file', file);
    const xhr = new XMLHttpRequest(); xhr.open('POST', form.action);
    xhr.setRequestHeader('X-Requested-With', 'XMLHttpRequest');
    xhr.setRequestHeader('X-CSRF-Token', document.getElementById('m2Csrf').value);
    xhr.timeout = 120000;
    button.disabled = true; input.disabled = true; progress.hidden = false; progress.value = 0;
    message.textContent = '正在上传…';
    xhr.upload.onprogress = function (e) { if (e.lengthComputable) progress.value = e.loaded / e.total * 100; };
    function fail(text) { message.textContent = text; button.disabled = false; input.disabled = false; progress.hidden = true; }
    xhr.onerror = function () { fail('网络连接失败，选中的文件已保留，请重试。'); };
    xhr.ontimeout = function () { fail('请求超时，结果可能已保存，请先刷新列表确认，避免重复上传。'); };
    xhr.onload = function () {
      let result;
      try { result = JSON.parse(xhr.responseText); } catch (_) { fail('服务返回异常，请稍后重试。'); return; }
      if (xhr.status >= 200 && xhr.status < 300 && result.code === 0) {
        message.textContent = '文件上传成功，正在刷新列表…'; window.location.assign(form.dataset.listUrl);
      } else { fail(result.message || '上传失败，请稍后重试。'); }
    };
    xhr.send(data);
  });
}());
