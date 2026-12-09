/*
 * m7-list.js —— 成员7 列表页版式交互
 * 只用一件事：点「筛选查询」卡片，展开/收起筛选表单。
 * 为什么默认收起：12-08 版式要求模块入口排第一屏，筛选点开才出现，
 * 四个页面（单位 / 作业区 / 样点 / 项目）共用这一段，避免各写一遍。
 */
(function () {
    'use strict';

    var toggles = document.querySelectorAll('[data-filter-toggle]');
    if (!toggles.length) { return; }

    function panelOf(toggle) {
        // 同页只放一个筛选面板；卡片带 data-filter-panel-id 时可指定
        var id = toggle.getAttribute('data-filter-panel-id');
        if (id) { return document.getElementById(id); }
        return document.querySelector('[data-filter-panel]');
    }

    for (var i = 0; i < toggles.length; i++) {
        toggles[i].addEventListener('click', function () {
            var panel = panelOf(this);
            if (!panel) { return; }
            var willOpen = panel.hasAttribute('hidden');
            if (willOpen) {
                panel.removeAttribute('hidden');
            } else {
                panel.setAttribute('hidden', '');
            }
            this.setAttribute('aria-expanded', willOpen ? 'true' : 'false');
            if (willOpen) {
                var first = panel.querySelector('input:not([type=hidden]), select');
                if (first) { first.focus(); }
            }
        });
    }
})();
