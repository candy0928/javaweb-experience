/* M1/M2：底部导航由服务端链接驱动；抽屉维护界面状态，不处理业务权限。 */
(function () {
    'use strict';
    document.querySelectorAll('[data-mobile-shell]').forEach(function (root) {
        var drawer = root.querySelector('[data-mobile-drawer]');
        if (!drawer) return;
        var opener = null, backgroundState = [], isOpen = false;
        var tabs = Array.from(drawer.querySelectorAll('[data-drawer-tab]'));
        function selectMode(mode, focus) {
            var selected = tabs.find(function (tab) { return tab.dataset.drawerTab === mode; });
            if (!selected) return;
            tabs.forEach(function (tab) { var active = tab === selected; tab.setAttribute('aria-selected', String(active)); tab.tabIndex = active ? 0 : -1; });
            drawer.querySelectorAll('[data-drawer-panel]').forEach(function (panel) { panel.hidden = panel.dataset.drawerPanel !== mode; });
            if (focus) selected.focus();
        }
        function cleanup() {
            if (!isOpen) return;
            isOpen = false;
            document.body.classList.remove('sz-drawer-open');
            backgroundState.forEach(function (state) { if (!state.inert) state.element.removeAttribute('inert'); });
            backgroundState = [];
            root.querySelectorAll('[data-drawer-open]').forEach(function (button) { button.setAttribute('aria-expanded', 'false'); });
            if (opener && opener.isConnected) opener.focus();
        }
        function close() {
            if (typeof drawer.close === 'function') drawer.close();
            else drawer.removeAttribute('open');
            cleanup();
        }
        function open(mode, trigger) {
            selectMode(mode, false);
            if (drawer.open || drawer.hasAttribute('open')) return;
            isOpen = true;
            opener = trigger || root.querySelector('[data-drawer-open]');
            backgroundState = Array.from(root.querySelectorAll('[data-mobile-background]')).map(function (element) { return {element: element, inert: element.hasAttribute('inert')}; });
            if (typeof drawer.showModal === 'function') drawer.showModal();
            else { drawer.setAttribute('open', ''); drawer.setAttribute('role', 'dialog'); drawer.setAttribute('aria-modal', 'true'); }
            backgroundState.forEach(function (state) { state.element.setAttribute('inert', ''); });
            document.body.classList.add('sz-drawer-open');
            root.querySelectorAll('[data-drawer-open]').forEach(function (button) { button.setAttribute('aria-expanded', 'true'); });
            drawer.querySelector('[data-drawer-close]').focus();
        }
        root.addEventListener('click', function (event) {
            var trigger = event.target.closest('[data-drawer-open]');
            if (trigger) open(trigger.dataset.drawerOpen, trigger);
            if (event.target.closest('[data-drawer-close]')) close();
            var tab = event.target.closest('[data-drawer-tab]');
            if (tab) selectMode(tab.dataset.drawerTab, false);
            var stateButton = event.target.closest('[data-mobile-state]');
            if (stateButton) root.querySelectorAll('[data-mobile-state-panel]').forEach(function (panel) { panel.hidden = panel.dataset.mobileStatePanel !== stateButton.dataset.mobileState; });
        });
        drawer.addEventListener('close', cleanup);
        drawer.addEventListener('cancel', function (event) { event.preventDefault(); close(); });
        drawer.addEventListener('click', function (event) {
            if (event.target !== drawer) return;
            var rect = drawer.getBoundingClientRect();
            if (event.clientX < rect.left || event.clientX > rect.right || event.clientY < rect.top || event.clientY > rect.bottom) close();
        });
        drawer.addEventListener('keydown', function (event) {
            if (event.key === 'Escape') { event.preventDefault(); close(); return; }
            var tab = event.target.closest('[data-drawer-tab]');
            if (tab) {
                var index = tabs.indexOf(tab), next;
                if (event.key === 'ArrowRight') next = (index + 1) % tabs.length;
                if (event.key === 'ArrowLeft') next = (index + tabs.length - 1) % tabs.length;
                if (event.key === 'Home') next = 0;
                if (event.key === 'End') next = tabs.length - 1;
                if (next !== undefined) { event.preventDefault(); selectMode(tabs[next].dataset.drawerTab, true); }
            }
            if (event.key === 'Tab') {
                var focusable = Array.from(drawer.querySelectorAll('a[href], button:not([disabled]), input:not([disabled]), summary, [tabindex="0"]')).filter(function (element) { return element.getClientRects().length > 0; });
                var first = focusable[0], last = focusable[focusable.length - 1];
                if (event.shiftKey && document.activeElement === first) { event.preventDefault(); last.focus(); }
                else if (!event.shiftKey && document.activeElement === last) { event.preventDefault(); first.focus(); }
            }
        });
        root.addEventListener('atlas:select', function () {
            if (root.dataset.mobileSection === 'atlas') { close(); return; }
            var target = new URL(root.dataset.mobileAtlasUrl, location.href);
            if (target.origin !== location.origin) return;
            // 独立M2预览页进入M1时，仅转移目录的界面偏好。
            try {
                var state = sessionStorage.getItem('senzhi:atlas-ui:' + location.pathname);
                if (state) sessionStorage.setItem('senzhi:atlas-ui:' + target.pathname, state);
            } catch (ignored) { /* 存储禁用时仍可进入详情。 */ }
            location.assign(target.href);
        });
        if (root.dataset.autoDrawer === 'taxonomy' || root.dataset.autoDrawer === 'menu') open(root.dataset.autoDrawer, null);
    });
}());
