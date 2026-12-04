// 浏览器专项回归：无需数据库，不增加帖子或评论。需要本机已安装 Playwright 和 Edge。
// node 成员3/2026-12-04/master-detail-history.verify.cjs
// PLAYWRIGHT_MODULE 可指定现有 Playwright 模块路径；BROWSER_CHANNEL 默认为 msedge。
const { chromium } = require(process.env.PLAYWRIGHT_MODULE || 'playwright');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');
const http = require('node:http');
const source = fs.readFileSync(path.resolve(__dirname,
    '../../src/main/webapp/static/js/master-detail.js'), 'utf8');

function fragment(url) {
    const detail = /\/posts\/\d+/.test(url.pathname);
    const page = Number(url.searchParams.get('commentPageNum') || 1);
    if (!detail) return '<article data-master-fragment><h1>帖子列表</h1>' +
        '<a data-md-open href="/senzhi/community/posts/10;jsessionid=test">打开帖子</a></article>';
    return '<article data-master-fragment><a data-md-back href="/senzhi/community/posts">返回列表</a>' +
        '<h1>帖子详情</h1><section id="post-comments"><p data-test-page="' + page + '">评论页 ' + page + '</p>' +
        (page < 3 ? '<a href="' + url.pathname + '?commentPageNum=' + (page + 1) +
            '#post-comments">下一页</a>' : '') + '</section></article>';
}
function documentHtml(url) {
    return '<!doctype html><html><body><main data-master-detail>' +
        '<aside class="sz-master-aside"><button data-master-drawer-close>关闭</button></aside>' +
        '<button data-master-drawer-open>分类</button><div data-master-drawer-mask hidden></div>' +
        '<p data-master-loading hidden>加载中</p><div data-master-error hidden>' +
        '<p data-master-message></p><button data-master-retry>重试</button>' +
        '<a data-master-fallback>打开完整页面</a></div>' +
        '<section data-master-panel tabindex="-1">' + fragment(url) + '</section></main>' +
        '<script src="/master-detail.js"></script></body></html>';
}

(async () => {
    const server = http.createServer((req, res) => {
        const url = new URL(req.url, 'http://localhost');
        res.setHeader('Content-Type', url.pathname === '/master-detail.js'
            ? 'application/javascript' : 'text/html;charset=utf-8');
        res.end(url.pathname === '/master-detail.js' ? source :
            url.searchParams.get('fragment') === '1' ? fragment(url) : documentHtml(url));
    });
    await new Promise(resolve => server.listen(0, '127.0.0.1', resolve));
    let browser;
    try {
        browser = await chromium.launch({ channel: process.env.BROWSER_CHANNEL || 'msedge', headless: true });
        const base = 'http://127.0.0.1:' + server.address().port;
        async function check(legacy) {
            const context = await browser.newContext();
            try {
                const page = await context.newPage();
                if (legacy) {
                    // 注入原问题行为，证明本用例能捕获“旧详情被标记为列表”。
                    let broken = source.replace('var detail = isDetail(url.href);',
                        'if (push && isDetail(url.href)) history.replaceState({listUrl:lastListUrl}, "", location.href);\n' +
                        'var detail = isDetail(url.href);');
                    broken = broken.replace('function () { load(location.href, false); }',
                        'function (event) { load(event.state && event.state.listUrl || location.href, false); }');
                    assert.notEqual(broken, source);
                    await page.route('**/master-detail.js', route => route.fulfill({
                        status: 200, contentType: 'application/javascript', body: broken
                    }));
                }
                const list = base + '/senzhi/community/posts?keyword=forest&pageSize=20';
                await page.goto(list);
                await page.evaluate(() => window.savedAside = document.querySelector('.sz-master-aside'));
                await page.locator('[data-md-open]').click();
                await page.waitForSelector('[data-test-page="1"]');
                await page.getByRole('link', { name: '下一页', exact: true }).click();
                await page.waitForSelector('[data-test-page="2"]');
                const second = page.url();
                await page.getByRole('link', { name: '下一页', exact: true }).click();
                await page.waitForSelector('[data-test-page="3"]');
                await page.goBack();
                await page.waitForFunction(() => !document.querySelector('[data-master-panel]').hasAttribute('aria-busy'));
                const correct = await page.locator('[data-test-page="2"]').count() === 1;
                if (legacy) return correct;
                assert.ok(correct, '第3页后退应显示第2页详情');
                assert.equal(page.url(), second);
                await page.goBack();
                await page.waitForSelector('[data-test-page="1"]');
                await page.goForward();
                await page.waitForSelector('[data-test-page="2"]');
                await page.reload();
                await page.waitForSelector('[data-test-page="2"]');
                await page.getByRole('link', { name: '返回列表', exact: true }).click();
                await page.waitForURL(list);
                await page.waitForSelector('[data-md-open]');
                // 重新进入后分页仍保持左栏节点，且评论锚点可用。
                await page.evaluate(() => window.savedAside = document.querySelector('.sz-master-aside'));
                await page.locator('[data-md-open]').click();
                await page.waitForSelector('[data-test-page="1"]');
                assert.ok(await page.evaluate(() => window.savedAside === document.querySelector('.sz-master-aside')));
                return true;
            } finally { await context.close(); }
        }
        assert.equal(await check(true), false, '测试必须能够复现原历史记录错误');
        assert.equal(await check(false), true);
        console.log('PASS: 原错误可复现；修复后3→2→1→前进2、刷新详情、返回筛选列表、左栏保持、jsessionid兼容均通过。');
    } finally {
        if (browser) await browser.close();
        await new Promise(resolve => server.close(resolve));
    }
})().catch(error => { console.error(error); process.exitCode = 1; });
