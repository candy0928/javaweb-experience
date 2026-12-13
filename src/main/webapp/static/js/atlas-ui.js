/* L3目录与标签交互。只维护界面状态，业务数据由对应模块提供。 */
(function () {
    'use strict';
    document.querySelectorAll('[data-atlas-ui]').forEach(function (root) {
        var tree = root.querySelector('[data-atlas-tree]');
        if (!tree) return;
        var storageKey = 'senzhi:atlas-ui:' + location.pathname;
        var tabs = Array.from(root.querySelectorAll('[data-atlas-tab]'));
        var state = {category: '', tab: 'intro', open: []};
        function save() {
            state.open = Array.from(tree.querySelectorAll('details[open]')).map(function (branch) { return branch.dataset.taxonId; });
            try { sessionStorage.setItem(storageKey, JSON.stringify(state)); } catch (ignored) { /* 禁用存储不影响操作。 */ }
        }
        function selectTab(name, focus) {
            var selected = tabs.find(function (tab) { return tab.dataset.atlasTab === name; });
            if (!selected) return;
            tabs.forEach(function (tab) { var active = tab === selected; tab.setAttribute('aria-selected', String(active)); tab.tabIndex = active ? 0 : -1; });
            root.querySelectorAll('[data-atlas-panel]').forEach(function (panel) { panel.hidden = panel.dataset.atlasPanel !== name; });
            state.tab = name;
            if (focus) selected.focus();
            save();
        }
        function selectNode(category) {
            var speciesView = root.querySelector('[data-atlas-species-view]');
            var categoryView = root.querySelector('[data-atlas-category-view]');
            if (speciesView) speciesView.hidden = !!category;
            if (categoryView) categoryView.hidden = !category;
            var title = root.querySelector('[data-atlas-category-title]');
            if (title) title.textContent = category;
            tree.querySelectorAll('[data-atlas-category], [data-atlas-species]').forEach(function (button) {
                var active = category ? button.dataset.atlasCategory === category : !!button.dataset.atlasSpecies;
                button.classList.toggle('is-active', active); button.setAttribute('aria-pressed', String(active));
            });
            state.category = category;
            save();
        }
        root.addEventListener('click', function (event) {
            var tab = event.target.closest('[data-atlas-tab]');
            if (tab) selectTab(tab.dataset.atlasTab, false);
            var category = event.target.closest('[data-atlas-category]');
            var species = event.target.closest('[data-atlas-species], [data-atlas-open-species]');
            if (category || species) {
                event.preventDefault();
                selectNode(category ? category.dataset.atlasCategory : '');
                root.dispatchEvent(new CustomEvent('atlas:select', {bubbles: true, detail: {category: state.category, speciesKey: species ? species.dataset.atlasSpecies || null : null}}));
            }
        });
        root.addEventListener('keydown', function (event) {
            var tab = event.target.closest('[data-atlas-tab]');
            if (!tab) return;
            var index = tabs.indexOf(tab), next;
            if (event.key === 'ArrowRight') next = (index + 1) % tabs.length;
            if (event.key === 'ArrowLeft') next = (index + tabs.length - 1) % tabs.length;
            if (event.key === 'Home') next = 0;
            if (event.key === 'End') next = tabs.length - 1;
            if (next !== undefined) { event.preventDefault(); selectTab(tabs[next].dataset.atlasTab, true); }
        });
        tree.querySelectorAll('details').forEach(function (branch) { branch.addEventListener('toggle', save); });
        var search = root.querySelector('[data-atlas-search]');
        var empty = root.querySelector('[data-atlas-no-match]');
        var status = root.querySelector('[data-atlas-search-result]');
        if (search) search.addEventListener('input', function () {
            var keyword = search.value.trim().toLowerCase();
            var nodes = Array.from(tree.querySelectorAll('[data-atlas-species]'));
            var found = 0;
            nodes.forEach(function (node) {
                var path = node.dataset.keywords || node.textContent;
                var parent = node.parentElement;
                while (parent && parent !== tree) {
                    if (parent.tagName === 'DETAILS') path += ' ' + parent.querySelector('summary').textContent;
                    parent = parent.parentElement;
                }
                var match = !keyword || path.toLowerCase().includes(keyword);
                node.hidden = !match;
                if (match) {
                    found += 1;
                    parent = node.parentElement;
                    while (parent && parent !== tree) { if (keyword && parent.tagName === 'DETAILS') parent.open = true; parent = parent.parentElement; }
                }
            });
            tree.hidden = found === 0;
            if (empty) empty.hidden = found !== 0;
            if (status) status.textContent = keyword ? '找到 ' + found + ' 个示例物种' : '';
            // 匹配路径自动展开；展开状态仅在当前标签页作为界面偏好保留。
        });
        try {
            var saved = JSON.parse(sessionStorage.getItem(storageKey));
            // 服务端按“关键词命中节点”渲染了定位高亮/祖先展开时（物种图鉴筛选），
            // 不回放缓存里的树展开偏好，避免覆盖定位结果。
            var serverLocated = !!tree.querySelector('[aria-current="page"], .sz-taxon-leaf.is-active, .sz-taxon-link.is-active');
            if (saved && !serverLocated && Array.isArray(saved.open)) {
                tree.querySelectorAll('details').forEach(function (branch) { branch.open = saved.open.includes(branch.dataset.taxonId); });
            }
            if (saved) {
                if (tabs.some(function (tab) { return tab.dataset.atlasTab === saved.tab; })) state.tab = saved.tab;
                if (Array.from(tree.querySelectorAll('[data-atlas-category]')).some(function (button) { return button.dataset.atlasCategory === saved.category; })) state.category = saved.category;
            }
        } catch (ignored) { /* 无有效缓存，使用页面初始状态。 */ }
        selectTab(state.tab, false);
        selectNode(state.category);
    });
}());
