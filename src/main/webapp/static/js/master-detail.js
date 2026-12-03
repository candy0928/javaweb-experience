(function () {
    'use strict';
    var root = document.querySelector('[data-master-detail]');
    if (!root) return;
    var panel = root.querySelector('[data-master-panel]');
    var loading = root.querySelector('[data-master-loading]');
    var error = root.querySelector('[data-master-error]');
    var fallback = root.querySelector('[data-master-fallback]');
    var controller, serial = 0, retryUrl = null, retryPush = false;
    if (!panel || !loading || !error || !fallback || !window.fetch || !window.AbortController) return;

    function cleanUrl(value) {
        var url = new URL(value, location.href);
        if (url.origin !== location.origin || !/^https?:$/.test(url.protocol)) throw new Error('只能打开本站页面。');
        url.searchParams.delete('fragment');
        return url;
    }
    function markCategory() {
        var fragment = panel.querySelector('[data-master-fragment]');
        var current = fragment && fragment.dataset.masterCategoryValue;
        root.querySelectorAll('[data-master-category]').forEach(function (link) {
            var selected = new URL(link.href).searchParams.get('category') === current;
            if (selected) link.setAttribute('aria-current', 'page');
            else link.removeAttribute('aria-current');
        });
    }
    async function load(value, push) {
        var url;
        try { url = cleanUrl(value); } catch (ignored) { return; }
        if (controller) controller.abort();
        controller = new AbortController();
        var ownController = controller, ticket = ++serial;
        var timer = setTimeout(function () { ownController.abort(); }, 15000);
        retryUrl = url.href; retryPush = push; fallback.href = url.href;
        loading.hidden = false; error.hidden = true; panel.setAttribute('aria-busy', 'true');
        var fragmentUrl = new URL(url.href); fragmentUrl.searchParams.set('fragment', '1');
        try {
            var response = await fetch(fragmentUrl.href, {credentials: 'same-origin', signal: ownController.signal, headers: {'X-Requested-With': 'XMLHttpRequest', 'Accept': 'text/html'}});
            if (response.status === 401 || response.status === 403 || response.redirected) throw new Error('页面访问状态已变化，请打开完整页面继续。');
            if (!response.ok) throw new Error('内容加载失败（' + response.status + '），请重试。');
            if (!/text\/html/i.test(response.headers.get('Content-Type') || '')) throw new Error('接口没有返回HTML片段。');
            var html = await response.text();
            if (ticket !== serial) return;
            var parsed = new DOMParser().parseFromString(html, 'text/html');
            var fragments = parsed.querySelectorAll('[data-master-fragment]');
            if (fragments.length !== 1 || parsed.querySelector('script') || /<!doctype|<html[\s>]/i.test(html)) throw new Error('片段格式不符合约定，请打开完整页面。');
            var content = document.importNode(fragments[0], true);
            [content].concat(Array.from(content.querySelectorAll('*'))).forEach(function (element) {
                Array.from(element.attributes).forEach(function (attribute) {
                    if (/^on/i.test(attribute.name) || /^(href|src|action)$/i.test(attribute.name) && /^\s*javascript:/i.test(attribute.value)) element.removeAttribute(attribute.name);
                });
            });
            panel.replaceChildren(content);
            if (push) history.pushState({szMaster: true}, '', url.href);
            markCategory(); panel.focus({preventScroll: true});
            if (push) panel.scrollIntoView({block: 'start', behavior: 'auto'});
        } catch (failure) {
            if (ticket !== serial) return;
            error.querySelector('[data-master-message]').textContent = failure.name === 'AbortError' ? '加载超时，请重试或打开完整页面。' : failure.message;
            error.hidden = false;
        } finally {
            clearTimeout(timer);
            if (ticket === serial) { loading.hidden = true; panel.removeAttribute('aria-busy'); }
        }
    }
    root.addEventListener('click', function (event) {
        var link = event.target.closest('a[data-master-link]');
        if (!link || event.button !== 0 || event.ctrlKey || event.metaKey || event.shiftKey || event.altKey || link.hasAttribute('download') || link.target && link.target !== '_self') return;
        if (new URL(link.href).origin !== location.origin) return;
        event.preventDefault(); load(link.href, true);
    });
    root.addEventListener('submit', function (event) {
        var form = event.target;
        if (!form.matches('[data-master-filter]') || form.method.toLowerCase() !== 'get') return;
        var url = cleanUrl(form.action);
        new FormData(form).forEach(function (value, key) { if (typeof value === 'string') url.searchParams.set(key, value); });
        url.searchParams.set('pageNum', '1'); url.searchParams.delete('item');
        event.preventDefault(); load(url.href, true);
    });
    root.querySelector('[data-master-retry]').addEventListener('click', function () { if (retryUrl) load(retryUrl, retryPush); });
    window.addEventListener('popstate', function () { load(location.href, false); });
    window.addEventListener('pagehide', function () { if (controller) controller.abort(); });
    markCategory();
}());
