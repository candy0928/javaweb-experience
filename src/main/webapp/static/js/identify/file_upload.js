(function () {
  'use strict';
  const form = document.getElementById('m2Upload');
  if (!form) return;
  const input = document.getElementById('m2Image');
  const message = document.getElementById('m2Message');
  const button = document.getElementById('m2Submit');
  const progress = document.getElementById('m2Progress');
  form.addEventListener('submit', async function (event) {
    event.preventDefault();
    const files = Array.from(input.files);
    if (!files.length || button.disabled) return;
    button.disabled = input.disabled = true;
    progress.hidden = false;
    const errors = [];
    for (let i = 0; i < files.length; i++) {
      const file = files[i];
      message.textContent = '正在上传 ' + (i+1) + '/' + files.length + ' · ' + file.name;
      progress.value = 0;
      try { await upload(file); }
      catch (error) { errors.push(file.name + '：' + error.message); }
    }
    if (!errors.length) {
      message.textContent = '上传成功，正在刷新列表…';
      location.assign(form.dataset.listUrl);
      return;
    }
    button.disabled = input.disabled = false;
    progress.hidden = true;
    if (files.length > 1) input.value = '';
    message.textContent = '已成功 ' + (files.length-errors.length) + ' 个。' + errors.join('；');
    const refresh = document.createElement('a');
    refresh.href = form.dataset.listUrl;
    refresh.textContent = ' 刷新列表';
    message.appendChild(refresh);
  });

  function upload(file) {
    return new Promise((resolve, reject) => {
      const fail = text => reject(new Error(text));
      const audio = /\.(mp3|wav)$/i.test(file.name);
      if (form.dataset.audioOnly === 'true' && !audio) return fail('这里只能上传 MP3 或 WAV 音频。');
      if (audio && !input.accept.includes('.mp3')) return fail('请上传 JPG、JPEG 或 PNG 图片。');
      if (!audio && !/\.(jpe?g|png)$/i.test(file.name)) return fail('文件格式不支持。');
      if (!file.size) return fail('不能上传空文件。');
      if (file.size > (audio ? 10485760 : Number(form.dataset.limit))) return fail(audio ? '音频不能超过 10MB' : '图片不能超过 20MB');
      const data = new FormData();
      data.append('file', file);
      const xhr = new XMLHttpRequest();
      xhr.open('POST', form.action);
      xhr.setRequestHeader('X-Requested-With', 'XMLHttpRequest');
      xhr.setRequestHeader('X-CSRF-Token', document.getElementById('m2Csrf').value);
      xhr.timeout = 120000;
      xhr.upload.onprogress = e => { if (e.lengthComputable) progress.value = e.loaded / e.total * 100; };
      xhr.onerror = () => fail('网络连接失败，请刷新列表确认。');
      xhr.ontimeout = () => fail('请求超时，请先刷新列表确认，避免重复上传。');
      xhr.onload = () => {
        try {
          const result = JSON.parse(xhr.responseText);
          if (xhr.status >= 200 && xhr.status < 300 && result.code === 0) resolve();
          else fail(result.message || '上传失败，请稍后重试。');
        } catch (_) { fail('服务返回异常，请刷新后重试。'); }
      };
      xhr.send(data);
    });
  }
}());
