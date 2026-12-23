/* 成员1：登录 / 注册居中弹窗。
 * 用法：在布局里引入本脚本 + auth-dialog.jsp 片段。
 * 打开：点任意 a[href$="/login"] 或 [data-auth-open]；URL 带 ?modal=login|register 自动打开。
 * 提交：登录走表单整页提交（保持现有会话逻辑）；注册走 fetch POST /auth/register。
 */
(function (global) {
  'use strict';
  var root, lastFocus;
  // 游客点到这些前缀的链接时，不跳转而是弹出登录框（任务书 3(1)：公开区只读）
  var PROTECTED = ['/field', '/admin', '/notice', '/home', '/my'];

  var TITLES = {
    login: ['登录', '登录后可上传识别、记录观察、参与社区'],
    register: ['注册', '注册后可保存识别结果、收藏与观察记录']
  };

  var ROLE_DESC = {
    SUPER_ADMIN: '系统概览、账号与权限、全部管理功能',
    ADMIN: '内容审核、基础资料维护、账号治理',
    EXPERT: '专家问答、鉴定与答复',
    ORG_MANAGER: '单位、调查项目与作业区',
    FIELD_WORKER: '野外任务、现场采集与验收',
    USER: '识图、知音、图鉴收藏、提问与社区'
  };

  function q(sel, el) { return (el || document).querySelector(sel); }
  function qa(sel, el) { return Array.prototype.slice.call((el || document).querySelectorAll(sel)); }

  function open(mode) {
    if (!root) return;
    updateRedirect();
    switchTo(mode === 'register' ? 'register' : 'login');
    lastFocus = document.activeElement;
    root.hidden = false;
    root.setAttribute('aria-hidden', 'false');
    document.body.style.overflow = 'hidden';
    var first = q('[data-auth-form="' + mode + '"] input:not([type="hidden"])', root);
    if (first) first.focus();
  }

  function close() {
    if (!root || root.hidden) return;
    root.hidden = true;
    root.setAttribute('aria-hidden', 'true');
    document.body.style.overflow = '';
    if (lastFocus && lastFocus.focus) lastFocus.focus();
  }

  function switchTo(mode) {
    var rolePanel = q('[data-auth-role-panel]', root);
    if (rolePanel) { rolePanel.hidden = true; }
    qa('[data-auth-form]', root).forEach(function (f) {
      f.hidden = f.getAttribute('data-auth-form') !== mode;
    });
    var t = TITLES[mode] || TITLES.login;
    var title = q('[data-auth-title]', root), sub = q('[data-auth-sub]', root);
    if (title) title.textContent = t[0];
    if (sub) sub.textContent = t[1];
    showError('');
  }

  function showError(msg) {
    var box = q('[data-auth-error]', root);
    if (!box) return;
    box.textContent = msg || '';
    box.setAttribute('data-show', msg ? '1' : '0');
  }

  function showRoleError(msg) {
    var box = q('[data-auth-role-error]', root);
    if (!box) return;
    box.textContent = msg || '';
    box.setAttribute('data-show', msg ? '1' : '0');
  }

  function showRoleChooser(account, roles) {
    var panel = q('[data-auth-role-panel]', root);
    if (!panel) return;
    qa('[data-auth-form]', root).forEach(function (f) { f.hidden = true; });
    panel.hidden = false;
    var acc = q('[data-auth-role-account]', panel);
    if (acc) acc.textContent = account || '';
    showRoleError('');
    var list = q('[data-auth-role-list]', panel);
    list.innerHTML = '';
    (roles || []).forEach(function (role) {
      var btn = document.createElement('button');
      btn.type = 'button';
      btn.className = 'sz-auth__role-btn';
      var text = document.createElement('span');
      var name = document.createElement('strong');
      name.textContent = role.roleName || role.roleCode || '';
      text.appendChild(name);
      var desc = document.createElement('span');
      desc.className = 'sz-auth__role-desc';
      desc.textContent = ROLE_DESC[role.roleCode] || '';
      if (desc.textContent) text.appendChild(desc);
      var arrow = document.createElement('i');
      arrow.setAttribute('aria-hidden', 'true');
      arrow.textContent = '→';
      btn.appendChild(text);
      btn.appendChild(arrow);
      btn.addEventListener('click', function () { chooseRole(role.roleCode, btn); });
      list.appendChild(btn);
    });
    var title = q('[data-auth-title]', root), sub = q('[data-auth-sub]', root);
    if (title) title.textContent = '选择登录身份';
    if (sub) sub.textContent = '该账号拥有多个身份，请选择本次进入的身份';
    showError('');
  }

  function chooseRole(roleCode, btn) {
    var base = root.getAttribute('data-context') || '';
    if (btn) btn.disabled = true;
    showRoleError('');
    var body = new URLSearchParams();
    body.set('roleCode', roleCode);
    fetch(base + '/api/auth/choose-role', {
      method: 'POST',
      credentials: 'same-origin',
      headers: { 'X-Requested-With': 'XMLHttpRequest', 'Content-Type': 'application/x-www-form-urlencoded;charset=UTF-8' },
      body: body.toString()
    }).then(function (r) {
      return r.json().catch(function () { throw new Error('服务器返回异常，请稍后重试'); });
    }).then(function (res) {
      if (!res || res.code !== 0) { throw new Error((res && res.message) || '选择身份失败'); }
      if (res.data && res.data.redirect) { location.href = res.data.redirect; return; }
      throw new Error('未能获取跳转地址');
    }).catch(function (e) {
      showRoleError(e.message || '选择身份失败，请稍后重试');
      if (btn) btn.disabled = false;
    });
  }

  function submitLogin(form) {
    var btn = q('button[type=submit]', form);
    var base = root.getAttribute('data-context') || '';
    var data = new URLSearchParams(new FormData(form));
    if (btn) btn.disabled = true;
    showError('');
    return fetch(base + '/api/auth/login', {
      method: 'POST',
      credentials: 'same-origin',
      headers: { 'X-Requested-With': 'XMLHttpRequest', 'Content-Type': 'application/x-www-form-urlencoded;charset=UTF-8' },
      body: data.toString()
    }).then(function (r) {
      return r.json().catch(function () { throw new Error('服务器返回异常，请稍后重试'); });
    }).then(function (res) {
      if (!res || res.code !== 0) { throw new Error((res && res.message) || '登录失败'); }
      if (res.data && res.data.chooseRole) {
        showRoleChooser(res.data.account, res.data.roles || []);
        return;
      }
      if (res.data && res.data.redirect) { location.href = res.data.redirect; return; }
      throw new Error('未能获取跳转地址');
    }).catch(function (e) {
      showError(e.message || '登录失败，请稍后重试');
    }).then(function () {
      if (btn) btn.disabled = false;
    });
  }

  function submitRegister(form) {
    var btn = q('button[type=submit]', form);
    var data = new URLSearchParams(new FormData(form));
    if (btn) btn.disabled = true;
    showError('');
	
	
	
	//提交注册
    return fetch(form.action, {
      method: 'POST',
      credentials: 'same-origin',
      headers: { 'X-Requested-With': 'XMLHttpRequest', 'Content-Type': 'application/x-www-form-urlencoded;charset=UTF-8' },
      body: data.toString()
    }).then(function (r) {
      return r.json().catch(function () { throw new Error('服务器返回异常，请稍后重试'); });
    }).then(function (res) {
      if (res.code !== 0) throw new Error(res.message || '注册失败');
      // 注册成功后跳登录（口令刚设置，直接引导登录最稳）
      switchTo('login');
      var acc = q('#sz-acc', root);
      if (acc) acc.value = res.data && res.data.account ? res.data.account : '';
      showError('注册成功，请使用新账号登录。');
      var pwd = q('#sz-pwd', root);
      if (pwd) pwd.focus();
    }).catch(function (e) {
      showError(e.message || '注册失败，请稍后重试');
    }).then(function () {
      if (btn) btn.disabled = false;
    });
  }

  function bind() {
    root = q('#sz-auth');
    if (!root) return;

    // 游客锁区：点任意按钮/表单一律弹居中登录框（2026-12-06）
  document.addEventListener('click', function (e) {
    var lock = e.target.closest('[data-guest-lock="true"]');
    if (!lock) { return; }
    if (e.target.closest('[data-auth-open], a[href*="/login"]')) { return; }
    // 只有点到按钮/链接/表单控件才提示登录；点空白区域不打扰
    if (!e.target.closest('button, a, input, select, textarea, label, [role="button"]')) { return; }
    e.preventDefault();
    e.stopPropagation();
    // 就在当前页弹登录框，登录成功后停留在本页（不跳回首页）
    open('login');
  }, true);

  document.addEventListener('click', function (e) {
      var trigger = e.target.closest('a[href$="/login"], a[href*="/login?"], [data-auth-open]');
      if (trigger && !trigger.hasAttribute('data-auth-close')) {
        e.preventDefault();
        open(trigger.getAttribute('data-auth-open') || 'login');
        return;
      }
      // 未登录点击"需要登录"的功能入口：弹登录框，不跳页
      if (document.body.getAttribute('data-logged-in') !== 'true') {
        var link = e.target.closest('a[href]');
        // 顶部导航一律正常跳转，是否登录交给服务端判断，不在前端弹框拦截
        if (link && link.closest('.sz-public-nav, .sz-workbench-public-nav, .sz-public-footer')) { return; }
        if (link && !link.target && !e.ctrlKey && !e.metaKey && !e.shiftKey) {
          var path = link.getAttribute('href') || '';
          try { path = new URL(link.href, location.href).pathname; } catch (ignored) { }
          // 去掉 contextPath（如 /senzhi），否则 /senzhi/qa/... 匹配不到 /qa
          var ctx = document.body.getAttribute('data-ctx') || '';
          if (ctx && path.indexOf(ctx) === 0) {
            path = path.substring(ctx.length) || '/';
          }
          for (var i = 0; i < PROTECTED.length; i++) {
            if (path === PROTECTED[i] || path.indexOf(PROTECTED[i] + '/') === 0) {
              e.preventDefault();
              open('login');
              return;
            }
          }
        }
      }
      if (e.target.closest('[data-auth-close]')) { e.preventDefault(); close(); return; }
      var sw = e.target.closest('[data-auth-switch]');
      if (sw) { e.preventDefault(); switchTo(sw.getAttribute('data-auth-switch')); }
    });

    // 注册账号失焦时查重：/auth/check-account 返回 false 表示已存在
    var regAcc = q('[data-auth-form="register"] input[name="account"]', root);
    if (regAcc) {
      regAcc.addEventListener('input', function () { regAcc.setCustomValidity(''); });
      regAcc.addEventListener('blur', function () {
        var val = regAcc.value.trim();
        if (!/^[A-Za-z0-9_]{4,20}$/.test(val)) { regAcc.setCustomValidity(''); return; }
        var base = root.getAttribute('data-context') || '';
        fetch(base + '/auth/check-account?account=' + encodeURIComponent(val), { credentials: 'same-origin' })
          .then(function (r) { return r.json(); })
          .then(function (res) {
            if (res && res.code === 0 && res.data === false) {
              regAcc.setCustomValidity('该账号已被注册');
              showError('该账号已被注册');
            } else {
              regAcc.setCustomValidity('');
              showError('');
            }
          })
          .catch(function () { /* 网络异常时交给提交兜底 */ });
      });
    }

    root.addEventListener('submit', function (e) {
      var form = e.target;
      var mode = form.getAttribute('data-auth-form');
      if (mode === 'register') {
        e.preventDefault();
        submitRegister(form);
        return;
      }
      if (mode === 'login') {
        e.preventDefault();
        submitLogin(form);
      }
    });

    document.addEventListener('keydown', function (e) {
      if (!root || root.hidden) return;
      if (e.key === 'Escape') close();
      if (e.key === 'Tab') {
        var focusable = qa('button:not([disabled]), input:not([type="hidden"]), a[href]', root).filter(function (el) { return el.getClientRects().length; });
        var first = focusable[0], last = focusable[focusable.length - 1];
        if (e.shiftKey && document.activeElement === first) { e.preventDefault(); last.focus(); }
        else if (!e.shiftKey && document.activeElement === last) { e.preventDefault(); first.focus(); }
      }
    });

    var roleBack = q('[data-auth-role-back]', root);
    if (roleBack) {
      roleBack.addEventListener('click', function () { switchTo('login'); });
    }

    // 登录表单：带上当前地址作为 redirect，登录后回到原页面
    updateRedirect();

    // 先打开弹窗，避免切换表单时清除登录失败提示。
    var m = new URLSearchParams(location.search).get('modal');
    if (m === 'login' || m === 'register') open(m);

    // 登录失败回跳：显示错误并预填账号
    var err = new URLSearchParams(location.search).get('loginError');
    if (err) {
      var box = q('[data-auth-error]', root);
      if (box) { box.textContent = err; box.setAttribute('data-show', '1'); }
      var accInput = q('input[name="account"]', root);
      var accVal = new URLSearchParams(location.search).get('account');
      if (accInput && accVal) { accInput.value = accVal; }
    }

  }

  function updateRedirect() {
    var redir = q('[data-auth-redirect]', root);
    if (redir) {
      // Spring的redirect会自动带contextPath；这里传应用内路径，避免/senzhi/senzhi。
      var ctx = root.getAttribute('data-context') || '';
      var path = location.pathname;
      if (ctx && (path === ctx || path.indexOf(ctx + '/') === 0)) path = path.slice(ctx.length) || '/';
      var search = new URLSearchParams(location.search);
      search.delete('modal'); // 登录成功后不再自动打开注册/登录弹窗。
      search.delete('loginError');
      search.delete('account');
      var requested = search.get('redirect');
      if (requested && requested.charAt(0) === '/' && requested.slice(0, 2) !== '//') {
        redir.value = requested;
        return;
      }
      redir.value = path + (search.toString() ? '?' + search.toString() : '');
    }

  }

  if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', bind);
  else bind();

  global.AuthDialog = { open: open, close: close };
}(window));
