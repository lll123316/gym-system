// ==================== 全局状态 ====================
var allMembers = [];
var hotProducts = [];
var otherProducts = [];
var otherProductsExpanded = false;
var manageProducts = [];
var allPackages = [];
var roomList = [];
var manageRooms = [];
var shiftList = [];
var currentBookings = [];
var todayCheckIns = [];
var selectedMember = null;
var cart = [];
var selectedRenewPkg = null;
var currentPage = 'main';

// ==================== 基础工具 ====================
function esc(v) {
    if (v === null || v === undefined) return '';
    return String(v).replace(/&/g, '&amp;').replace(/</g, '&lt;')
        .replace(/>/g, '&gt;').replace(/"/g, '&quot;').replace(/'/g, '&#39;');
}

function money(v) {
    var n = Number(v);
    if (isNaN(n)) n = 0;
    return '¥' + n.toFixed(2);
}

function todayStr() {
    var d = new Date();
    var m = ('0' + (d.getMonth() + 1)).slice(-2);
    var day = ('0' + d.getDate()).slice(-2);
    return d.getFullYear() + '-' + m + '-' + day;
}

function timeOnly(value) {
    if (!value) return '--:--';
    var s = String(value);
    var idx = s.indexOf('T');
    if (idx > 0) {
        s = s.substring(idx + 1);
    } else {
        var sp = s.indexOf(' ');
        if (sp > 0) s = s.substring(sp + 1);
    }
    if (s.length > 5) s = s.substring(0, 5);
    return s;
}

function remainingText(cardType, remainingTimes, entryType) {
    if (entryType === '散客门票') return '-';
    var card = cardType || '会员';
    var limited = card === '次卡' || card === '私教课包';
    var times = Number(remainingTimes) || 0;
    if (limited) {
        return card + ' · 剩余' + (times > 0 ? times + ' 次' : ' 0 次（已用完）');
    }
    return card + ' · 剩余不限';
}

function toast(message, type) {
    var wrap = document.getElementById('toastWrap');
    if (!wrap) return;
    var el = document.createElement('div');
    el.className = 'toast ' + (type || 'info');
    el.textContent = message;
    wrap.appendChild(el);
    setTimeout(function () {
        el.style.transition = 'opacity .25s';
        el.style.opacity = '0';
        setTimeout(function () { if (el.parentNode) el.parentNode.removeChild(el); }, 260);
    }, 2600);
}

function apiGet(url) {
    return fetch(url, { cache: 'no-store' }).then(function (res) {
        if (res.status === 401) { handleUnauthorized(); throw new Error('未登录或登录已过期'); }
        if (!res.ok) throw new Error('请求失败（HTTP ' + res.status + '）');
        return res.json();
    }).then(function (data) {
        if (data && data.error) throw new Error(data.error);
        return data;
    });
}

function apiPost(url, params) {
    var body = new URLSearchParams();
    Object.keys(params || {}).forEach(function (k) {
        if (params[k] !== null && params[k] !== undefined) body.append(k, params[k]);
    });
    return fetch(url, {
        method: 'POST',
        headers: { 'Content-Type': 'application/x-www-form-urlencoded;charset=UTF-8' },
        body: body.toString()
    }).then(function (res) {
        if (res.status === 401) { handleUnauthorized(); throw new Error('未登录或登录已过期'); }
        if (!res.ok) throw new Error('请求失败（HTTP ' + res.status + '）');
        return res.json();
    }).then(function (data) {
        if (data && data.error) throw new Error(data.error);
        return data;
    });
}

function handleUnauthorized() {
    // 登录失效后跳转登录页
    window.location.href = 'login';
}

function showError(err) {
    var msg = err && err.message ? err.message : '操作失败，请稍后重试';
    toast(msg, 'error');
}

// ==================== 通用列表分页（前端分页） ====================
// 每个列表用 key 记录当前页码与每页条数：列表渲染时 pagerSlice(key, list) 取当前页数据，
// 渲染结束后 renderPager(容器id, key, 总条数, 重渲染回调) 输出分页条；
// 查询/筛选/切换页面时调用 pagerReset(key) 回到第 1 页，增删改后的原地刷新不调用以保持当前页。
var pagerState = {};
var pagerCallbacks = {};
var PAGER_SIZES = [10, 20, 50];
// 条数较少的列表（今日课程、购物车、会员查询结果）单独配置每页条数选项，首项为默认每页条数；只配一项即固定每页条数
var PAGER_SIZE_OPTIONS = { todayBookings: [3, 5, 10], cart: [5, 10, 20], memberResult: [4], courseGroups: [5, 10, 20] };

function pagerSizes(key) {
    return PAGER_SIZE_OPTIONS[key] || PAGER_SIZES;
}

function pagerGet(key) {
    if (!pagerState[key]) pagerState[key] = { page: 1, size: pagerSizes(key)[0] };
    return pagerState[key];
}

// 条数超过默认每页条数时才显示分页条（条数很少的列表不必出现分页条）
function pagerNeedPager(key, total) {
    return (Number(total) || 0) > pagerSizes(key)[0];
}

// 查询条件变化时回到第一页
function pagerReset(key) {
    pagerGet(key).page = 1;
}

// 取当前页数据（页码超出范围时自动收敛到最后一页）
function pagerSlice(key, list) {
    var st = pagerGet(key);
    var total = list ? list.length : 0;
    var pages = Math.max(1, Math.ceil(total / st.size));
    if (st.page > pages) st.page = pages;
    if (st.page < 1) st.page = 1;
    var start = (st.page - 1) * st.size;
    return list ? list.slice(start, start + st.size) : [];
}

// 页码序列：页数多时首尾保留，中间用省略号
function pagerPageItems(page, pages) {
    var items = [];
    if (pages <= 7) {
        for (var i = 1; i <= pages; i++) items.push(i);
        return items;
    }
    items.push(1);
    var start = Math.max(2, page - 2);
    var end = Math.min(pages - 1, page + 2);
    if (start > 2) items.push('...');
    for (var j = start; j <= end; j++) items.push(j);
    if (end < pages - 1) items.push('...');
    items.push(pages);
    return items;
}

// 渲染分页条：onChange 为页码/每页条数变化后的重渲染回调
function renderPager(containerId, key, total, onChange) {
    if (onChange) pagerCallbacks[key] = onChange;
    var box = document.getElementById(containerId);
    if (!box) return;
    var st = pagerGet(key);
    var count = Number(total) || 0;
    var pages = Math.max(1, Math.ceil(count / st.size));
    if (st.page > pages) st.page = pages;
    if (st.page < 1) st.page = 1;
    var html = '<span class="pager-total">共 ' + count + ' 条 · 第 ' + st.page + ' / ' + pages + ' 页</span>';
    var sizes = pagerSizes(key);
    if (sizes.length > 1) {
        html += '<select class="pager-size" title="每页条数" onchange="pagerSetSize(\'' + key + '\', this.value)">';
        sizes.forEach(function (n) {
            html += '<option value="' + n + '"' + (n === st.size ? ' selected' : '') + '>' + n + ' 条/页</option>';
        });
        html += '</select>';
    }
    html += '<button type="button" class="pager-btn"' + (st.page <= 1 ? ' disabled' : ' onclick="pagerSetPage(\'' + key + '\',' + (st.page - 1) + ')"') + '>上一页</button>';
    pagerPageItems(st.page, pages).forEach(function (p) {
        if (p === '...') {
            html += '<span class="pager-ellipsis">…</span>';
        } else {
            html += '<button type="button" class="pager-btn' + (p === st.page ? ' active' : '')
                + '" onclick="pagerSetPage(\'' + key + '\',' + p + ')">' + p + '</button>';
        }
    });
    html += '<button type="button" class="pager-btn"' + (st.page >= pages ? ' disabled' : ' onclick="pagerSetPage(\'' + key + '\',' + (st.page + 1) + ')"') + '>下一页</button>';
    html += '<span class="pager-jump">跳至'
        + '<input type="number" class="pager-jump-input" id="pagerJump_' + key + '" min="1" max="' + pages
        + '" value="' + st.page + '" title="输入页码后按回车或点「跳转」"'
        + ' onkeydown="if(event.key===\'Enter\'){pagerJump(\'' + key + '\');}">'
        + '<button type="button" class="pager-btn" onclick="pagerJump(\'' + key + '\')">跳转</button>'
        + '</span>';
    box.innerHTML = html;
}

// 清空分页条（加载中 / 加载失败时）
function clearPager(containerId) {
    var box = document.getElementById(containerId);
    if (box) box.innerHTML = '';
}

function pagerSetPage(key, page) {
    pagerGet(key).page = Number(page) || 1;
    if (pagerCallbacks[key]) pagerCallbacks[key]();
}

// 输入页码跳转：留空/非数字保持当前页，超出范围由 renderPager 收敛到首/末页
function pagerJump(key) {
    var input = document.getElementById('pagerJump_' + key);
    if (!input) return;
    var page = parseInt(input.value, 10);
    if (isNaN(page)) page = pagerGet(key).page;
    pagerSetPage(key, page);
}

function pagerSetSize(key, size) {
    var st = pagerGet(key);
    st.size = Number(size) || pagerSizes(key)[0];
    st.page = 1;
    if (pagerCallbacks[key]) pagerCallbacks[key]();
}

// ==================== 页面切换 / 角色权限 ====================
function roleAllowed(rolesAttr) {
    if (!rolesAttr) return true;
    var r = window.CURRENT_ROLE || 'staff';
    return (' ' + rolesAttr + ',').indexOf(' ' + r + ',') >= 0 || rolesAttr.split(',').indexOf(r) >= 0;
}

// 按当前角色显隐左侧菜单，并记录该角色可进入的第一个页面
function applyRoleNav() {
    var navs = document.querySelectorAll('.nav-btn');
    var first = null;
    for (var i = 0; i < navs.length; i++) {
        var ok = roleAllowed(navs[i].getAttribute('data-roles'));
        navs[i].style.display = ok ? '' : 'none';
        if (ok && !first) first = navs[i];
    }
    window.__firstNavPage = first ? first.getAttribute('data-page') : 'main';
}

// 侧边栏收起/展开：窄屏或矮屏默认收起为图标栏
var SIDE_NAV_KEY = 'gymSideNavCollapsed';
function setSideNavCollapsed(collapsed) {
    var nav = document.getElementById('sideNav');
    var btn = document.getElementById('sideToggle');
    if (!nav) return;
    nav.classList.toggle('collapsed', collapsed);
    if (btn) {
        btn.textContent = '☰ 菜单';
        btn.title = collapsed ? '展开菜单' : '收起菜单';
        btn.classList.toggle('active', !collapsed);
    }
    try { localStorage.setItem(SIDE_NAV_KEY, collapsed ? '1' : '0'); } catch (e) { }
}
function toggleSideNav() {
    var nav = document.getElementById('sideNav');
    setSideNavCollapsed(!(nav && nav.classList.contains('collapsed')));
}
function initSideNav() {
    var navs = document.querySelectorAll('#sideNav .nav-btn');
    for (var i = 0; i < navs.length; i++) {
        var label = navs[i].querySelector('span:not(.ico)');
        if (label && !navs[i].title) navs[i].title = label.textContent;
    }
    var saved = null;
    try { saved = localStorage.getItem(SIDE_NAV_KEY); } catch (e) { }
    var small = window.innerWidth < 1280 || window.innerHeight < 760;
    var collapsed = saved === null ? small : saved === '1';
    setSideNavCollapsed(collapsed);
}

function switchPage(page, btn) {
    var target = document.getElementById('page-' + page);
    // 无权限进入的页面自动回到当前角色首个可访问页面
    if (!target || (btn && !roleAllowed(btn.getAttribute('data-roles')))) {
        var fallback = window.__firstNavPage || 'main';
        if (page !== fallback) { switchPage(fallback, document.querySelector('.nav-btn[data-page="' + fallback + '"]')); }
        return;
    }
    currentPage = page;
    var pages = document.querySelectorAll('.page');
    for (var i = 0; i < pages.length; i++) pages[i].classList.remove('active');
    target.classList.add('active');

    var navs = document.querySelectorAll('.nav-btn');
    for (var j = 0; j < navs.length; j++) navs[j].classList.remove('active');
    if (btn) {
        btn.classList.add('active');
    } else {
        var found = document.querySelector('.nav-btn[data-page="' + page + '"]');
        if (found) found.classList.add('active');
    }

    if (page === 'main') { loadDashboard(); loadHotProducts(); }
    else if (page === 'overview') { if (typeof loadOverview === 'function') loadOverview(); }
    else if (page === 'checkins') loadCheckinRecords();
    else if (page === 'checkouts') loadCheckouts();
    else if (page === 'schedule') loadSchedule();
    else if (page === 'member') loadMemberPage();
    else if (page === 'staff') { if (typeof loadAdminStaff === 'function') loadAdminStaff(); }
    else if (page === 'leads') { if (typeof loadLeads === 'function') loadLeads(); }
    else if (page === 'revenue') loadRevenuePage();
    else if (page === 'reports') {
        if (typeof loadReport === 'function') {
            var s = document.getElementById('reportStart'), e = document.getElementById('reportEnd');
            if (s && e && s.value && e.value) loadReport(); else setReportRange('month');
        }
    }
    else if (page === 'handover') { if (typeof loadHandoverPreview === 'function') loadHandoverPreview(); }
    else if (page === 'shift') loadShifts();
    else if (page === 'manage') {
        loadManageProducts(); loadManagePackages(); loadManageRooms();
    }
    else if (page === 'ops') {
        if (typeof loadAdminOps === 'function') loadAdminOps();
    }
}

function tickClock() {
    var el = document.getElementById('clock');
    if (!el) return;
    var d = new Date();
    var pad = function (n) { return ('0' + n).slice(-2); };
    el.textContent = d.getFullYear() + '-' + pad(d.getMonth() + 1) + '-' + pad(d.getDate())
        + ' ' + pad(d.getHours()) + ':' + pad(d.getMinutes()) + ':' + pad(d.getSeconds());
}

// ==================== 弹窗控制 ====================
function openModal(id) {
    var el = document.getElementById(id);
    if (el) el.classList.add('show');
}

function closeModal(id) {
    var el = document.getElementById(id);
    if (el) el.classList.remove('show');
}
