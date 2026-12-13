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
    var backLink = panel.querySelector('[data-md-back]');
    var lastListUrl = (history.state && (history.state.listUrl || history.state.from)) || (backLink ? backLink.href : location.href);
    var side = root.querySelector('.sz-master-aside'), openDrawer = root.querySelector('[data-master-drawer-open]');
    var closeDrawer = root.querySelector('[data-master-drawer-close]'), mask = root.querySelector('[data-master-drawer-mask]');
    var mobile = window.matchMedia('(max-width: 600px)'), previousFocus, previousOverflow;
    root.dataset.masterEnhanced = 'true';
    function drawer(show) {
        var wasOpen = root.classList.contains('is-drawer-open');
        if (show && !wasOpen) { previousOverflow = document.body.style.overflow; document.body.style.overflow = 'hidden'; }
        if (!show && wasOpen) document.body.style.overflow = previousOverflow || '';
        root.classList.toggle('is-drawer-open', show); mask.hidden = !show; openDrawer.setAttribute('aria-expanded', String(show));
        panel.inert = show;
        if (show) { previousFocus = document.activeElement; side.setAttribute('role', 'dialog'); side.setAttribute('aria-modal', 'true'); closeDrawer.focus(); }
        else { side.removeAttribute('role'); side.removeAttribute('aria-modal'); if (previousFocus && previousFocus.isConnected) previousFocus.focus(); }
    }
    function adaptDrawer() { openDrawer.hidden = !mobile.matches; closeDrawer.hidden = !mobile.matches; if (!mobile.matches) drawer(false); }
    openDrawer.addEventListener('click', function () { drawer(true); });
    closeDrawer.addEventListener('click', function () { drawer(false); }); mask.addEventListener('click', function () { drawer(false); });
    mobile.addEventListener('change', adaptDrawer); adaptDrawer();
    document.addEventListener('keydown', function (event) {
        if (!root.classList.contains('is-drawer-open')) return;
        if (event.key === 'Escape') { event.preventDefault(); drawer(false); }
        if (event.key === 'Tab') {
            var focusable = Array.from(side.querySelectorAll('a[href], button:not([disabled]), input, select, summary')).filter(function (el) { return el.getClientRects().length; });
            var first = focusable[0], last = focusable[focusable.length - 1];
            if (event.shiftKey && document.activeElement === first) { event.preventDefault(); last.focus(); }
            else if (!event.shiftKey && document.activeElement === last) { event.preventDefault(); first.focus(); }
        }
    });
    function isDetail(url) { var parsed = new URL(url, location.href); var path = parsed.pathname.replace(/;jsessionid=[^/;]*/gi, ''); return /\/(?:species|community\/posts)\/\d+$/.test(path) || parsed.searchParams.has('item'); }

    function cleanUrl(value) {
        var url = new URL(value, location.href);
        if (url.origin !== location.origin || !/^https?:$/.test(url.protocol)) throw new Error('只能打开本站页面。');
        url.searchParams.delete('fragment');
        return url;
    }
    function markCategory(url, trustServerTaxon) {
        if (url && isDetail(url)) return;
        var fragment = panel.querySelector('[data-master-fragment]');
        var selectedUrl = new URL(url || lastListUrl, location.href);
        var current = fragment && fragment.dataset.masterCategoryValue || selectedUrl.searchParams.get('category') || '';
        // 整页渲染时服务端可能已按“关键词命中节点”标记了物种定位高亮（物种图鉴筛选）；
        // 此时以服务端标记为准，不再按 URL 的 taxonId 重算，避免抹掉定位高亮。AJAX 局部刷新后树未重新渲染，仍按 URL 重算。
        var serverMarkedTaxon = trustServerTaxon ? root.querySelector('.sz-master-aside a[data-taxon-id][aria-current="page"]') : null;
        root.querySelectorAll('[data-master-category], .sz-master-aside a[href*="/community/posts"], .sz-master-aside a[data-taxon-id]').forEach(function (link) {
            if (serverMarkedTaxon && link.hasAttribute('data-taxon-id')) return;
            var params = new URL(link.href).searchParams;
            var selected = link.hasAttribute('data-taxon-id') ? link.dataset.taxonId === selectedUrl.searchParams.get('taxonId') : (params.get('category') || '') === current;
            if (selected) link.setAttribute('aria-current', 'page');
            else link.removeAttribute('aria-current');
            link.classList.toggle('is-active', selected);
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
            if (fragments.length > 1 || parsed.querySelector('script') || /<!doctype|<html[\s>]/i.test(html)) throw new Error('片段格式不符合约定，请打开完整页面。');
            var content;
            if (fragments.length === 1) content = document.importNode(fragments[0], true);
            else { content = document.createElement('section'); content.dataset.masterFragment = ''; Array.from(parsed.body.childNodes).forEach(function (node) { content.appendChild(document.importNode(node, true)); }); }
            [content].concat(Array.from(content.querySelectorAll('*'))).forEach(function (element) {
                Array.from(element.attributes).forEach(function (attribute) {
                    if (/^on/i.test(attribute.name) || /^(href|src|action)$/i.test(attribute.name) && /^\s*javascript:/i.test(attribute.value)) element.removeAttribute(attribute.name);
                });
            });
            panel.replaceChildren(content);
            var detail = isDetail(url.href);
            if (push) {
                // 每条记录都保留"上一页"与"列表页"两个锚点：
                // 详情内翻页时 from 指向上一页详情（后退回到上一页），listUrl 始终指向主列表。
                history.pushState({szMaster: true, from: location.href,
                    listUrl: detail ? lastListUrl : url.href}, '', url.href);
            }
            if (!detail) lastListUrl = url.href;
            markCategory(url.href); panel.focus({preventScroll: true});
            if (push) {
                var anchor = null;
                try { anchor = url.hash && document.getElementById(decodeURIComponent(url.hash.slice(1))); } catch (ignored) { /* 非法锚点仍回内容顶部 */ }
                (anchor && panel.contains(anchor) ? anchor : panel).scrollIntoView({block: 'start', behavior: 'auto'});
            }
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
        var link = event.target.closest('a[data-master-link], a[data-md-open], a[data-md-back], a[data-fragment-url], .sz-master-aside a[href], .sz-pager a, a[data-list-reset], a[data-md-page], a[href*="commentPageNum="]');
        if (!link || event.button !== 0 || event.ctrlKey || event.metaKey || event.shiftKey || event.altKey || link.hasAttribute('download') || link.target && link.target !== '_self') return;
        if (new URL(link.href).origin !== location.origin) return;
        event.preventDefault();
        var state = history.state || {};
        var target = link.hasAttribute('data-md-back')
                ? (state.listUrl || state.from || lastListUrl || link.href)
                : link.href;
        var isTreeSelection = link.hasAttribute('data-atlas-category');
        if (mobile.matches && side.contains(link)) drawer(false);
        load(target, !isTreeSelection);
    });
    root.addEventListener('submit', function (event) {
        var form = event.target;
        if (!form.matches('[data-master-filter], .sz-list-filter') || form.method.toLowerCase() !== 'get') return;
        if (form.hasAttribute('data-master-bypass')) return; // 整页提交：筛选结果需要服务端同步渲染左树（如物种图鉴定位）
        var url = cleanUrl(form.action);
        new FormData(form).forEach(function (value, key) { if (typeof value === 'string') url.searchParams.set(key, value); });
        url.searchParams.set('pageNum', '1'); url.searchParams.delete('item');
        event.preventDefault(); load(url.href, true);
    });
    root.querySelector('[data-master-retry]').addEventListener('click', function () { if (retryUrl) load(retryUrl, retryPush); });
    window.addEventListener('popstate', function () { load(location.href, false); });
    window.addEventListener('pagehide', function () { if (controller) controller.abort(); });
    markCategory(location.href, true);
}());
