(function () {
    'use strict';

    document.addEventListener('submit', async function (event) {
        var form = event.target.closest('form[data-community-action]');
        if (!form) return;
        event.preventDefault();

        var button = form.querySelector('button[type=submit]');
        var status = form.querySelector('[role=status]');
        if (button.disabled) return;
        button.disabled = true;
        status.textContent = '';
        try {
            var response = await fetch(form.action, {
                method: 'POST',
                credentials: 'same-origin',
                body: new URLSearchParams(new FormData(form))
            });
            var result = await response.json();
            if (!response.ok || result.code !== 0) {
                status.textContent = result.message || '操作失败，请重试';
                return;
            }
            if (form.dataset.communityAction === 'comment') {
                window.location.reload();
                return;
            }
            // 使用服务端状态和计数回显。
            var data = result.data;
            form.elements.liked.value = String(!data.liked);
            form.closest('article').querySelector('[data-community-like-count]').textContent = data.likeCount;
            button.textContent = data.liked ? '取消点赞' : '点赞';
        } catch (error) {
            status.textContent = '操作结果未确认，请刷新后重试';
        } finally {
            button.disabled = false;
        }
    });
})();
