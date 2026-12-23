/* 手机端顶部“菜单”下拉（2026-12-20）：窄屏隐藏横排模块导航，改由菜单按钮展开 */
(function () {
    function closeAll(except) {
        document.querySelectorAll('[data-header-menu-panel]').forEach(function (panel) {
            if (panel !== except) { panel.hidden = true; }
        });
        document.querySelectorAll('[data-header-menu-toggle]').forEach(function (btn) {
            var ctrl = btn.getAttribute('aria-controls');
            var panel = ctrl ? document.getElementById(ctrl) : null;
            btn.setAttribute('aria-expanded', String(!!panel && !panel.hidden));
        });
    }
    function init() {
        var toggles = document.querySelectorAll('[data-header-menu-toggle]');
        if (!toggles.length) { return; }
        toggles.forEach(function (btn) {
            btn.addEventListener('click', function (e) {
                e.preventDefault();
                e.stopPropagation();
                var ctrl = btn.getAttribute('aria-controls');
                var panel = ctrl ? document.getElementById(ctrl) : null;
                if (!panel) { return; }
                var willOpen = panel.hidden;
                closeAll(panel);
                panel.hidden = !willOpen;
                btn.setAttribute('aria-expanded', String(willOpen));
            });
        });
        document.addEventListener('click', function (e) {
            if (e.target.closest('[data-header-menu-panel]') || e.target.closest('[data-header-menu-toggle]')) { return; }
            closeAll(null);
        });
        document.addEventListener('keydown', function (e) {
            if (e.key === 'Escape') { closeAll(null); }
        });
    }
    if (document.readyState === 'loading') { document.addEventListener('DOMContentLoaded', init); }
    else { init(); }
})();
