(function () {
  'use strict';
  const gallery = document.getElementById('gallery');
  if (!gallery) return;
  const toggle = document.getElementById('toggleUpload');
  const upload = document.getElementById('galleryUpload');
  toggle.onclick = () => {
    upload.hidden = !upload.hidden;
    toggle.setAttribute('aria-expanded', String(!upload.hidden));
  };
  const all = document.getElementById('galleryAll');
  const batch = document.getElementById('galleryDelete');
  const status = document.getElementById('galleryStatus');
  const preview = document.getElementById('galleryPreview');
  const boxes = Array.from(gallery.querySelectorAll('.gallery-pick'));
  const chosen = () => boxes.filter(box => box.checked);
  let pending = false;

  function update() {
    const count = chosen().length;
    all.disabled = !boxes.length;
    all.checked = count > 0 && count === boxes.length;
    all.indeterminate = count > 0 && count < boxes.length;
    batch.disabled = !count || pending;
    batch.textContent = count ? '删除所选（' + count + '）' : '批量删除';
  }
  gallery.addEventListener('change', event => {
    if (event.target === all) boxes.forEach(box => { box.checked = all.checked; });
    update();
  });
  update();

  const rename = document.getElementById('galleryRename');
  const base = document.getElementById('renameBase');
  const renameError = document.getElementById('renameError');
  document.getElementById('renameCancel').onclick = () => rename.close();
  document.getElementById('renameForm').onsubmit = event => {
    event.preventDefault();
    const value = base.value.trim();
    if (!value) {
      renameError.textContent = '请输入图片名称';
      base.focus();
      return;
    }
    submit('/' + rename.dataset.id + '/rename', new URLSearchParams({base:value}), renameError);
  };

  async function submit(path, body, feedback = status) {
    if (pending) return;
    pending = true;
    update();
    feedback.textContent = '正在保存…';
    try {
      const response = await fetch(gallery.dataset.api + path, {
        method: 'POST', body,
        headers: {'X-Requested-With': 'XMLHttpRequest', 'X-CSRF-Token': document.getElementById('m2Csrf').value}
      });
      const result = await response.json();
      if (!response.ok || result.code !== 0) {
        feedback.textContent = result.message || '操作失败，请刷新后重试。';
      } else {
        location.reload();
        return;
      }
    } catch (_) {
      feedback.textContent = '未收到操作结果，请刷新列表确认。';
    }
    feedback.scrollIntoView({block: 'nearest'});
    pending = false;
    update();
  }

  function remove(ids) {
    if (!ids.length || !confirm('确定从图库删除这 ' + ids.length + ' 张图片？删除后将无法在图库中恢复。')) return;
    const body = new URLSearchParams();
    ids.forEach(id => body.append('ids', id));
    submit('/batchDelete', body);
  }
  batch.onclick = () => remove(chosen().map(box => box.value));
  preview.onclose = () => preview.querySelector('img').removeAttribute('src');
  gallery.addEventListener('click', event => {
    const button = event.target.closest('[data-action]');
    if (!button || pending) return;
    const card = button.closest('article');
    const id = card.dataset.id;
    const name = card.querySelector('strong').textContent;
    switch (button.dataset.action) {
      case 'preview':
        preview.querySelector('img').src = gallery.dataset.api + '/' + id + '/content';
        document.getElementById('galleryCaption').textContent = name + ' · ' + card.querySelector('small').innerText;
        preview.showModal();
        break;
      case 'rename': {
        const dot = name.lastIndexOf('.');
        rename.dataset.id = id;
        base.value = name.slice(0, dot);
        base.maxLength = 200 - name.slice(dot).length;
        document.getElementById('renameExt').textContent = name.slice(dot);
        renameError.textContent = '';
        rename.showModal();
        base.focus();
        base.select();
        break;
      }
      case 'delete': remove([id]); break;
    }
  });
}());
