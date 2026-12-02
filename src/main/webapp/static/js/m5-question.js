(function () {
    'use strict';
    document.querySelectorAll('[data-question-submit]').forEach(function (form) {
        form.addEventListener('submit', function () {
            form.querySelectorAll('button[type="submit"]').forEach(function (button) { button.disabled = true; });
            var loading = form.querySelector('[data-question-loading]');
            if (loading) loading.hidden = false;
        });
    });
    window.addEventListener('pageshow', function () {
        document.querySelectorAll('[data-question-submit] button[type="submit"]').forEach(function (button) { button.disabled = false; });
        document.querySelectorAll('[data-question-loading]').forEach(function (node) { node.hidden = true; });
    });
}());
