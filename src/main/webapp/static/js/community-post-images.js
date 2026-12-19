(function () {
    var input = document.getElementById('postImageInput');
    if (!input) return;
    var list = document.getElementById('postImageList');
    var hint = document.getElementById('postImageHint');
    var csrf = document.getElementById('postUploadCsrf').value;
    var uploadUrl = input.closest('[data-upload-url]').dataset.uploadUrl;
    var clear = input.form.elements.clearImages;
    var forms = input.closest('section').querySelectorAll('form');
    var pending = 0;
    var errors = [];

    function count() {
        return list.querySelectorAll('figure').length;
    }

    function refresh() {
        forms.forEach(function (form) {
            form.querySelector('button[type="submit"]').disabled = pending > 0;
        });
        var status = pending ? '正在上传 ' + pending + ' 张' : '已选 ' + count() + ' 张';
        hint.textContent = [status].concat(errors).join('。');
    }

    forms.forEach(function (form) {
        form.addEventListener('submit', function (event) {
            if (pending) event.preventDefault();
        });
    });

    function addImage(fileId, file) {
        var figure = document.createElement('figure');
        figure.className = 'sz-post-image-item';
        var hidden = document.createElement('input');
        hidden.type = 'hidden';
        hidden.name = 'imageFileId';
        hidden.value = fileId;
        var img = document.createElement('img');
        img.src = URL.createObjectURL(file);
        img.alt = '帖子图片';
        var button = document.createElement('button');
        button.type = 'button';
        button.className = 'sz-post-image-remove';
        button.setAttribute('data-remove-image', '');
        button.textContent = '移除';
        figure.append(hidden, img, button);
        list.appendChild(figure);
        clear.value = 'false';
    }

    list.addEventListener('click', function (event) {
        var button = event.target.closest('[data-remove-image]');
        if (!button) return;
        var figure = button.closest('figure');
        var src = figure.querySelector('img').src;
        if (src.indexOf('blob:') === 0) URL.revokeObjectURL(src);
        figure.remove();
        clear.value = String(count() === 0);
        refresh();
    });

    async function upload(file) {
        pending++;
        refresh();
        try {
            var data = new FormData();
            data.append('file', file);
            var response = await fetch(uploadUrl, {method: 'POST', body: data,
                headers: {'X-CSRF-Token': csrf}, credentials: 'same-origin'});
            var json = await response.json();
            var view = json && (json.data || json);
            if (!response.ok || !view || !view.fileId) throw new Error((json && json.message) || '上传失败');
            addImage(view.fileId, file);
        } catch (error) {
            errors.push(file.name + ' 上传失败：' + error.message);
        } finally {
            pending--;
            refresh();
        }
    }

    input.addEventListener('change', function () {
        if (!pending) errors = [];
        Array.from(input.files).forEach(function (file) {
            if (!['image/jpeg', 'image/png'].includes(file.type) || !/\.(jpe?g|png)$/i.test(file.name)) {
                errors.push(file.name + ' 格式不支持，请选择 JPG / PNG');
            } else if (count() + pending >= 6) {
                if (!errors.includes('最多 6 张图片')) errors.push('最多 6 张图片');
            } else {
                upload(file);
            }
        });
        input.value = '';
        refresh();
    });
})();
