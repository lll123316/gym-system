// ==================== 经营看板 / 提醒中心 ====================
var overviewData = null;
var ovReminderTab = 'expiring';

var OV_REMINDER_TABS = [
    { key: 'expiring', label: '即将到期', icon: '⏳' },
    { key: 'expired', label: '已过期', icon: '❌' },
    { key: 'lowTimes', label: '次数不足', icon: '🔢' },
    { key: 'lowBalance', label: '余额不足', icon: '💳' },
    { key: 'inactive', label: '30天未到店', icon: '😴' },
    { key: 'birthdays', label: '本月生日', icon: '🎂' },
    { key: 'dueLeads', label: '待跟进线索', icon: '🎯' }
];

function loadOverview() {
    return apiGet('api2/overview').then(function (data) {
        overviewData = data || {};
        renderOverviewKpis(overviewData);
        renderOverviewTabs();
        renderOverviewReminders();
        renderOverviewTrend();
    }).catch(function (err) {
        var k = document.getElementById('ovKpis');
        if (k) k.innerHTML = '<div class="empty-tip" style="grid-column:1/-1;">看板数据加载失败</div>';
        var l = document.getElementById('ovReminderList');
        if (l) l.innerHTML = '<div class="empty-tip">提醒加载失败</div>';
    });
}

function renderOverviewKpis(d) {
    var box = document.getElementById('ovKpis');
    if (!box) return;
    var cards = [
        { label: '今日实收', value: money(d.todayRevenue), cls: 'green', sub: d.todayRefund > 0 ? ('退款 ' + money(d.todayRefund) + '，净收 ' + money(d.todayNet)) : '今日已支付订单' },
        { label: '当前在场', value: d.inGym || 0, cls: 'blue', sub: '今日入场 ' + (d.todayCheckIns || 0) + ' · 散客 ' + (d.todayWalkIns || 0) },
        { label: '今日新增会员', value: d.todayNewMembers || 0, cls: 'blue', sub: '会员总数 ' + (d.totalMembers || 0) },
        { label: '今日课程场次', value: d.todayCourses || 0, cls: 'orange', sub: '待核销预约 ' + (d.pendingCourses || 0) + ' 人次' },
        { label: '即将到期 / 已过期', value: (d.expiring || []).length + ' / ' + (d.expired || []).length, cls: 'orange', sub: '30 天内到期 / 已过期卡' },
        { label: '待跟进线索', value: d.overdueLeads || 0, cls: 'red', sub: '超时未跟进' },
        { label: '库存预警', value: d.lowStockCount || 0, cls: 'red', sub: '低于预警值的商品' },
        { label: '待续费提醒', value: (d.expiring || []).length + (d.expired || []).length + (d.lowTimes || []).length, cls: 'orange', sub: '到期 + 次数不足' }
    ];
    var html = '';
    cards.forEach(function (c) {
        html += '<div class="stat-card ' + c.cls + '">'
            + '<div class="label">' + esc(c.label) + '</div>'
            + '<div class="num">' + c.value + '</div>'
            + '<div class="stat-sub">' + esc(c.sub) + '</div></div>';
    });
    box.innerHTML = html;
}

function renderOverviewTabs() {
    var box = document.getElementById('ovReminderTabs');
    var d = overviewData || {};
    if (box) {
        var html = '';
        OV_REMINDER_TABS.forEach(function (t) {
            var n = (d[t.key] || []).length;
            html += '<button class="chip-btn' + (ovReminderTab === t.key ? ' active' : '') + '" onclick="switchOvReminder(\'' + t.key + '\')">'
                + t.icon + ' ' + t.label + ' <b>' + n + '</b></button>';
        });
        box.innerHTML = html;
    }
    var summary = document.getElementById('ovReminderSummary');
    if (summary) {
        var total = 0;
        OV_REMINDER_TABS.forEach(function (t) { total += (d[t.key] || []).length; });
        summary.textContent = '共 ' + total + ' 条待处理';
    }
}

function switchOvReminder(key) {
    ovReminderTab = key;
    renderOverviewTabs();
    renderOverviewReminders();
}

function renderOverviewReminders() {
    var box = document.getElementById('ovReminderList');
    if (!box) return;
    var d = overviewData || {};
    var rows = d[ovReminderTab] || [];
    if (!rows.length) {
        var emptyMap = {
            expiring: '近 30 天没有即将到期的会员卡',
            expired: '没有已过期的会员卡',
            lowTimes: '没有次数不足的次卡 / 私教课包',
            lowBalance: '没有余额不足的储值卡',
            inactive: '近 30 天没有沉睡会员',
            birthdays: '本月没有过生日的会员',
            dueLeads: '没有超时未跟进的线索'
        };
        box.innerHTML = '<div class="empty-tip">' + (emptyMap[ovReminderTab] || '暂无数据') + '</div>';
        return;
    }
    var html = '';
    rows.forEach(function (r) {
        var name = esc(r.name || '');
        var phone = esc(r.phone || '');
        var info = '', actions = '';
        var profileBtn = '<button class="btn btn-sm btn-default" onclick="showMemberRecords(' + r.memberId + ')">档案</button>';
        var renewBtn = '<button class="btn btn-sm btn-success" onclick="openRenewById(' + r.memberId + ')">续费</button>';
        if (ovReminderTab === 'expiring') {
            info = esc(r.cardType) + (r.packageName ? '（' + esc(r.packageName) + '）' : '') + ' · 到期 ' + esc(r.expireDate) + ' · <b class="text-red">剩 ' + r.daysLeft + ' 天</b>';
            actions = renewBtn + profileBtn;
        } else if (ovReminderTab === 'expired') {
            info = esc(r.cardType) + (r.packageName ? '（' + esc(r.packageName) + '）' : '') + ' · 到期 ' + esc(r.expireDate) + ' · <b class="text-red">已过期 ' + r.overdueDays + ' 天</b>';
            actions = renewBtn + profileBtn;
        } else if (ovReminderTab === 'lowTimes') {
            info = esc(r.cardType) + ' · 剩余 <b class="text-red">' + r.remainingTimes + '</b> / ' + r.totalTimes + ' 次' + (r.expireDate ? ' · 到期 ' + esc(r.expireDate) : '');
            actions = renewBtn + profileBtn;
        } else if (ovReminderTab === 'lowBalance') {
            info = '储值卡余额 <b class="text-red">' + money(r.balance) + '</b>';
            actions = '<button class="btn btn-sm btn-success" onclick="openCardAction(\'recharge\',' + r.cardId + ',' + r.memberId + ')">充值</button>' + profileBtn;
        } else if (ovReminderTab === 'inactive') {
            info = esc(r.cardType || '会员') + ' · 上次入场 ' + esc(r.lastVisit || '无记录');
            actions = renewBtn + profileBtn;
        } else if (ovReminderTab === 'birthdays') {
            info = '生日 ' + esc(r.birthday) + '（本月 ' + r.day + ' 日）· ' + esc(r.cardType || '未办卡');
            actions = profileBtn;
        } else if (ovReminderTab === 'dueLeads') {
            name = esc(r.name || '');
            phone = esc(r.phone || '');
            info = '归属 ' + esc(r.owner || '-') + ' · ' + esc(r.status) + ' · 约定 ' + esc(r.nextFollowTime || '-')
                + (r.overdueHours > 0 ? ' · <b class="text-red">已超时 ' + Math.floor(r.overdueHours / 24) + ' 天 ' + (r.overdueHours % 24) + ' 小时</b>' : '');
            actions = '<button class="btn btn-sm btn-primary" onclick="openLeadFollow(' + r.id + ',\'' + esc(r.name || '').replace(/'/g, '') + '\')">跟进</button>'
                + '<button class="btn btn-sm btn-default" onclick="switchPage(\'leads\')">线索页</button>';
        }
        html += '<div class="ov-reminder-row">'
            + '<div class="ov-rem-main"><b>' + name + '</b><span class="ov-phone">' + phone + '</span>'
            + '<div class="ov-rem-info">' + info + '</div></div>'
            + '<div class="ov-rem-actions">' + actions + '</div></div>';
    });
    box.innerHTML = html;
}

// ==================== 趋势图：近 7 日 / 周统计 / 月统计 ====================
var ovTrendMode = 'day';
var ovTrendInited = {};
var OV_TREND_CFG = {
    day: { key: 'ovTrendDay', paged: false, title: '近 7 日' },
    week: { key: 'ovTrendWeek', paged: true, title: '近 12 周' },
    month: { key: 'ovTrendMonth', paged: true, title: '近 12 月' }
};
// 周 / 月统计每页 6 期，内容超出时分页
if (typeof PAGER_SIZE_OPTIONS !== 'undefined') {
    PAGER_SIZE_OPTIONS.ovTrendWeek = [6];
    PAGER_SIZE_OPTIONS.ovTrendMonth = [6];
}

function switchOvTrend(mode) {
    if (!OV_TREND_CFG[mode]) return;
    ovTrendMode = mode;
    renderOverviewTrend();
}

function trendItems(mode, d) {
    if (mode === 'week') return d.weekStats || [];
    if (mode === 'month') return d.monthStats || [];
    var labels = d.trendLabels || [], rev = d.trendRevenue || [], chk = d.trendCheckins || [];
    var arr = [];
    for (var i = 0; i < labels.length; i++) {
        arr.push({ label: labels[i], range: labels[i], revenue: rev[i], checkins: chk[i] });
    }
    return arr;
}

function trendShortMoney(v) {
    v = Number(v || 0);
    if (v >= 10000) return (v / 10000).toFixed(1) + 'w';
    if (v >= 1000) return (v / 1000).toFixed(1) + 'k';
    return String(Math.round(v * 100) / 100);
}

// 环比：prev 为 0 时返回 null（表示上期无数据）
function trendPctChange(cur, prev) {
    cur = Number(cur || 0); prev = Number(prev || 0);
    if (prev === 0) return cur > 0 ? null : 0;
    return (cur - prev) / prev * 100;
}

function trendRateText(r) {
    if (r === null) return '新增';
    if (r === 0) return '—';
    return (r > 0 ? '▲ ' : '▼ ') + Math.abs(r).toFixed(1) + '%';
}

function trendRateCls(r) {
    if (r === null) return 'cmp-up';
    if (r === 0) return 'cmp-flat';
    return r > 0 ? 'cmp-up' : 'cmp-down';
}

function renderOvTrendCompare(mode, all) {
    var box = document.getElementById('ovTrendCompare');
    if (!box) return;
    if (mode === 'day' || all.length < 2) {
        box.innerHTML = '';
        box.style.display = 'none';
        return;
    }
    box.style.display = '';
    var isWeek = mode === 'week';
    var cur = all[all.length - 1], prev = all[all.length - 2];
    var curTag = (isWeek ? '本周 ' + cur.range : '本月 ' + cur.label);
    var prevTag = (isWeek ? '上周 ' + prev.range : '上月 ' + prev.label);
    var revRate = trendPctChange(cur.revenue, prev.revenue);
    var chkRate = trendPctChange(cur.checkins, prev.checkins);
    var ordRate = trendPctChange(cur.orders, prev.orders);
    box.innerHTML = '<div class="cmp-item">'
        + '<span class="cmp-tag">' + esc(curTag) + '</span>'
        + '<b>' + money(cur.revenue) + '</b>'
        + '<small>入场 ' + cur.checkins + ' · 订单 ' + cur.orders + '</small>'
        + '<small>新会员 ' + cur.newMembers + '</small></div>'
        + '<div class="cmp-item">'
        + '<span class="cmp-tag">' + esc(prevTag) + '</span>'
        + '<b>' + money(prev.revenue) + '</b>'
        + '<small>入场 ' + prev.checkins + ' · 订单 ' + prev.orders + '</small>'
        + '<small>新会员 ' + prev.newMembers + '</small></div>'
        + '<div class="cmp-item">'
        + '<span class="cmp-tag">营收环比</span>'
        + '<b class="' + trendRateCls(revRate) + '">' + trendRateText(revRate) + '</b>'
        + '<small>入场 <span class="' + trendRateCls(chkRate) + '">' + trendRateText(chkRate) + '</span></small>'
        + '<small>订单 <span class="' + trendRateCls(ordRate) + '">' + trendRateText(ordRate) + '</span></small></div>';
}

function renderOverviewTrend() {
    var box = document.getElementById('ovTrend');
    if (!box) return;
    var d = overviewData || {};
    var mode = ovTrendMode;
    var cfg = OV_TREND_CFG[mode] || OV_TREND_CFG.day;
    var tabs = document.querySelectorAll('#ovTrendTabs .chip-btn');
    for (var t = 0; t < tabs.length; t++) {
        tabs[t].className = 'chip-btn' + (tabs[t].getAttribute('data-mode') === mode ? ' active' : '');
    }
    var pagerEl = document.getElementById('ovTrendPager');
    var sm = document.getElementById('ovTrendSummary');
    var all = trendItems(mode, d);
    if (!all.length) {
        box.innerHTML = '<div class="empty-tip">暂无趋势数据</div>';
        if (pagerEl) { pagerEl.innerHTML = ''; pagerEl.style.display = 'none'; }
        if (sm) sm.textContent = '';
        var emptyCmp = document.getElementById('ovTrendCompare');
        if (emptyCmp) { emptyCmp.innerHTML = ''; emptyCmp.style.display = 'none'; }
        return;
    }
    renderOvTrendCompare(mode, all);

    var rows = all;
    if (cfg.paged) {
        // 首次切换到周/月时定位到最近一期（最后一页），之后保留用户所在页
        if (!ovTrendInited[mode]) { pagerGet(cfg.key).page = 999; ovTrendInited[mode] = true; }
        if (pagerEl) pagerEl.style.display = '';
        renderPager('ovTrendPager', cfg.key, all.length, function () { renderOverviewTrend(); });
        rows = pagerSlice(cfg.key, all);
    } else if (pagerEl) {
        pagerEl.innerHTML = '';
        pagerEl.style.display = 'none';
    }

    var sumRev = 0, sumChk = 0, maxRev = 1, maxChk = 1;
    all.forEach(function (it) {
        sumRev += Number(it.revenue || 0);
        sumChk += Number(it.checkins || 0);
    });
    rows.forEach(function (it) {
        if (Number(it.revenue || 0) > maxRev) maxRev = Number(it.revenue);
        if (Number(it.checkins || 0) > maxChk) maxChk = Number(it.checkins);
    });
    if (sm) sm.textContent = cfg.title + '营收合计 ' + money(sumRev) + ' · 入场 ' + sumChk + ' 人次';

    var html = '';
    rows.forEach(function (it) {
        var rv = Number(it.revenue || 0), ck = Number(it.checkins || 0);
        var tip = esc(it.range || it.label) + '：营收 ' + money(rv) + '，入场 ' + ck + ' 人次'
            + (it.orders !== undefined ? '，订单 ' + it.orders + ' 笔' : '');
        html += '<div class="trend-col" title="' + tip + '">'
            + '<div class="trend-bars">'
            + '<div class="trend-bar rev" style="height:' + Math.max(3, Math.round(rv / maxRev * 100)) + '%"></div>'
            + '<div class="trend-bar chk" style="height:' + Math.max(3, Math.round(ck / maxChk * 100)) + '%"></div>'
            + '</div>';
        if (mode === 'day') {
            html += '<div class="trend-val">' + (rv > 0 ? '¥' + (rv >= 1000 ? (rv / 1000).toFixed(1) + 'k' : rv) : '-') + ' / ' + ck + '</div>';
        } else {
            html += '<div class="trend-val">' + (rv > 0 ? '¥' + trendShortMoney(rv) : '-') + '</div>'
                + '<div class="trend-val trend-val-chk">入场 ' + ck + '</div>';
        }
        html += '<div class="trend-label">' + esc(it.label) + '</div></div>';
    });
    box.innerHTML = '<div class="trend-cols' + (mode === 'day' ? '' : ' tall') + '">' + html + '</div>'
        + '<div class="trend-legend"><span><i class="dot rev"></i>营收</span><span><i class="dot chk"></i>入场人次</span></div>';
}
