// ==================== 会员管理页（多卡 / 筛选 / 排序） ====================
var memberPageFilter = '';
var memberPageLoaded = false;

var MEMBER_FILTER_CHIPS = [
    { key: '', label: '全部' },
    { key: 'active', label: '🟢 正常持卡' },
    { key: 'expiring', label: '⏳ 30天内到期' },
    { key: 'expired', label: '❌ 已过期' },
    { key: 'low_times', label: '🔢 次数不足' },
    { key: 'low_balance', label: '💳 余额不足' },
    { key: 'inactive', label: '😴 30天未到店' },
    { key: 'birthday', label: '🎂 本月生日' },
    { key: 'no_card', label: '⚪ 未办卡' }
];

function loadMemberPage(keepPage) {
    var input = document.getElementById('memberPageSearch');
    var keyword = input ? input.value.trim() : '';
    var cardType = (document.getElementById('memberCardTypeFilter') || {}).value || '';
    var sort = (document.getElementById('memberSort') || {}).value || '';
    var grid = document.getElementById('memberGrid');
    if (!keepPage) pagerReset('members');
    if (grid) grid.innerHTML = '<div class="empty-tip" style="grid-column:1/-1;">加载中...</div>';
    clearPager('memberPager');
    renderMemberFilterChips();
    var url = 'api2/members?keyword=' + encodeURIComponent(keyword)
        + '&cardType=' + encodeURIComponent(cardType)
        + '&sort=' + encodeURIComponent(sort)
        + '&filter=' + encodeURIComponent(memberPageFilter);
    return apiGet(url).then(function (list) {
        allMembers = list || [];
        memberPageLoaded = true;
        renderMemberGrid(allMembers);
    }).catch(function (err) {
        showError(err);
        if (grid) grid.innerHTML = '<div class="empty-tip" style="grid-column:1/-1;">会员加载失败</div>';
        clearPager('memberPager');
    });
}

function renderMemberFilterChips() {
    var box = document.getElementById('memberFilterChips');
    if (!box) return;
    var html = '';
    MEMBER_FILTER_CHIPS.forEach(function (c) {
        html += '<button class="chip-btn' + (memberPageFilter === c.key ? ' active' : '') + '" onclick="setMemberFilter(\'' + c.key + '\')">' + c.label + '</button>';
    });
    box.innerHTML = html;
}

function setMemberFilter(key) {
    memberPageFilter = key || '';
    loadMemberPage();
}

function memberStatusTag(m) {
    if (m.status === '正常') return '<span class="tag tag-on">正常持卡</span>';
    if (m.status === '已冻结') return '<span class="tag tag-warn">已冻结</span>';
    if (m.status === '已过期' || m.hasExpiredCard) return '<span class="tag tag-off">已过期</span>';
    return '<span class="tag tag-gray">未办卡</span>';
}

function memberRoleCanOperate() {
    var r = window.CURRENT_ROLE || 'staff';
    return r === 'admin' || r === 'staff';
}

function memberRoleCanEdit() {
    var r = window.CURRENT_ROLE || 'staff';
    return r !== 'coach';
}

function renderMemberGrid(list) {
    var grid = document.getElementById('memberGrid');
    if (!grid) return;
    list = list || [];
    renderPager('memberPager', 'members', list.length, function () {
        renderMemberGrid(allMembers);
    });
    if (!list.length) {
        grid.innerHTML = '<div class="empty-tip" style="grid-column:1/-1;">暂无符合条件的会员</div>';
        return;
    }
    var pageRows = pagerSlice('members', list);
    var html = '';
    pageRows.forEach(function (m) {
        var limit = m.cardType === '次卡' || m.cardType === '私教课包';
        var detail = '卡：' + esc(m.cardSummary || m.cardType || '未办卡');
        if (m.nearestExpire) detail += '<br>最近到期：' + esc(m.nearestExpire);
        if (limit && m.remainingTimes > 0) detail += '<br>剩余次数：' + (Number(m.remainingTimes) || 0) + ' 次';
        if (Number(m.totalBalance) > 0) detail += '<br>储值余额：<b class="text-red">' + money(m.totalBalance) + '</b>';
        if (m.lastVisit) detail += '<br>上次入场：' + esc(String(m.lastVisit).substring(0, 10));
        var actions = '';
        if (memberRoleCanEdit()) {
            actions += '<button class="btn btn-sm btn-primary" onclick="openRenewById(' + m.id + ')">办卡/续费</button>';
        }
        actions += '<button class="btn btn-sm btn-success" onclick="showMemberRecords(' + m.id + ')">档案</button>';
        if (memberRoleCanOperate()) {
            actions += '<button class="btn btn-sm btn-default" onclick="checkInMember(' + m.id + ')">入场</button>'
                + '<button class="btn btn-sm btn-default" onclick="useMemberInCart(' + m.id + ')">收银</button>';
        }
        if (memberRoleCanEdit()) {
            actions += '<button class="btn btn-sm btn-default" onclick="showEditMemberModal(' + m.id + ')">编辑</button>';
        }
        if (window.CURRENT_ROLE === 'admin') {
            actions += '<button class="btn btn-sm btn-danger" onclick="deleteMember(' + m.id + ')">删除</button>';
        }
        html += '<div class="member-card">'
            + '<div class="mc-top"><div class="avatar">' + esc((m.name || '?').substring(0, 1)) + '</div>'
            + '<div class="nn"><b>' + esc(m.name) + '</b> ' + memberStatusTag(m)
            + '<div>' + esc(m.memberNo || '-') + ' · ' + esc(m.phone || '无手机号') + '</div></div></div>'
            + '<div class="mc-detail">' + detail + '</div>'
            + '<div class="mc-actions">' + actions + '</div></div>';
    });
    grid.innerHTML = html;
}

function useMemberInCart(id) {
    var m = findMember(id);
    if (!m) return;
    selectedMember = m;
    renderCart();
    switchPage('main');
    toast('已将会员「' + m.name + '」加入收银台', 'success');
}

// ==================== 会员档案 360 ====================
var MEMBER_RECORD_FOLD_LIMIT = 5;
var MEMBER_RECORD_PAGE_SIZE = 3; // 订单流水 / 卡流水 / 预约课程 / 入场记录：每页 3 条
var MEMBER_RECORD_PAGED = { orders: true, checkIns: true, bookings: true, flows: true };
var memberRecordsMemberId = 0;
var memberRecordsLastData = null;
var memberRecordExpanded = { measures: false, follows: false };
var memberRecordPage = { orders: 1, checkIns: 1, bookings: 1, flows: 1 };

function resetMemberRecordPages() {
    memberRecordPage = { orders: 1, checkIns: 1, bookings: 1, flows: 1 };
}

function showMemberRecords(id) {
    var m = findMember(id) || {};
    memberRecordsMemberId = id;
    memberRecordsLastData = null;
    memberRecordExpanded = { measures: false, follows: false };
    resetMemberRecordPages();
    document.getElementById('memberRecordsTitle').textContent = '会员档案' + (m.name ? ' · ' + m.name : '');
    document.getElementById('memberRecordsMeta').innerHTML = '<div class="empty-tip">加载中...</div>';
    document.getElementById('profileCardsBody').innerHTML = '<tr><td colspan="5" class="empty-tip">加载中...</td></tr>';
    document.getElementById('memberRecordsMeasuresBody').innerHTML = '';
    document.getElementById('memberRecordsFollowsBody').innerHTML = '';
    document.getElementById('memberRecordsOrdersBody').innerHTML = '';
    document.getElementById('memberRecordsCheckinsBody').innerHTML = '';
    document.getElementById('memberRecordsBookingsBody').innerHTML = '';
    document.getElementById('memberRecordsFlowsBody').innerHTML = '';
    var mf = document.getElementById('measureForm');
    if (mf) mf.style.display = 'none';
    var rnBtn = document.getElementById('profileRenewBtn');
    if (rnBtn) rnBtn.style.display = memberRoleCanEdit() ? '' : 'none';
    var edBtn = document.getElementById('profileEditBtn');
    if (edBtn) edBtn.style.display = memberRoleCanEdit() ? '' : 'none';
    openModal('memberRecordsModal');
    loadMemberRecords(id, false);
}

function loadMemberRecords(id, silent) {
    if (!id) return Promise.resolve();
    return apiGet('api2/member/profile?memberId=' + id).then(function (data) {
        if (memberRecordsMemberId !== id) return;
        data = data || {};
        memberRecordsLastData = data;
        renderMemberRecordsMeta(data.member || findMember(id) || {});
        renderProfileCards(data.cards || []);
        renderMemberRecordMeasures(data.measures || []);
        renderMemberRecordFollows(data.follows || []);
        renderMemberRecordOrders(data.orders || []);
        renderMemberRecordCheckins(data.checkIns || []);
        renderMemberRecordBookings(data.bookings || []);
        renderMemberRecordFlows(data.cardFlows || []);
        var title = document.getElementById('memberRecordsTitle');
        if (title && data.member && data.member.name) title.textContent = '会员档案 · ' + data.member.name;
    }).catch(function (err) {
        if (silent) return;
        showError(err);
        if (memberRecordsMemberId !== id) return;
        document.getElementById('memberRecordsMeta').innerHTML = '<div class="empty-tip">档案加载失败</div>';
    });
}

// 预约/改价/删除/核销课程、办卡续费后，若档案弹窗正打开则同步刷新
function refreshMemberRecordsIfOpen() {
    if (!memberRecordsMemberId) return;
    var modal = document.getElementById('memberRecordsModal');
    if (!modal || !modal.classList.contains('show')) return;
    loadMemberRecords(memberRecordsMemberId, true);
}

function reloadProfileIfOpen() {
    if (memberRecordsMemberId) loadMemberRecords(memberRecordsMemberId, true);
}

function profileRenew() {
    if (!memberRecordsMemberId) return;
    openRenewById(memberRecordsMemberId);
}

function profileEdit() {
    if (!memberRecordsMemberId) return;
    showEditMemberModal(memberRecordsMemberId);
}

function profileOpenRecharge() {
    if (!memberRecordsMemberId) return;
    var cards = (memberRecordsLastData && memberRecordsLastData.cards) || [];
    var target = null;
    cards.forEach(function (c) {
        if (!target && c.cardType === '储值卡' && c.status === '生效') target = c;
    });
    if (target) {
        openCardAction('recharge', target.id, memberRecordsMemberId);
    } else {
        var m = (memberRecordsLastData && memberRecordsLastData.member) || {};
        if (!confirm('该会员暂无生效中的储值卡，充值将自动开立储值卡，继续？')) return;
        openCardAction('recharge', 0, memberRecordsMemberId);
        // 无储值卡时以会员 ID 充值（后端自动开卡）
        document.getElementById('cardActionCardId').value = 0;
        document.getElementById('cardActionMemberId').value = memberRecordsMemberId;
    }
}

function renderMemberRecordsMeta(m) {
    var box = document.getElementById('memberRecordsMeta');
    if (!box) return;
    var parts = [];
    parts.push('<span><b>' + esc(m.name || '-') + '</b> ' + memberStatusTag({ status: m.cardType ? '正常' : '未办卡', hasExpiredCard: false }) + '</span>');
    parts.push('<span>编号 ' + esc(m.memberNo || '-') + '</span>');
    parts.push('<span>📱 ' + esc(m.phone || '-') + '</span>');
    if (m.gender) parts.push('<span>' + esc(m.gender) + '</span>');
    if (m.birthday) parts.push('<span>🎂 ' + esc(m.birthday) + '</span>');
    if (m.source) parts.push('<span>来源 ' + esc(m.source) + '</span>');
    if (m.coachName) parts.push('<span>教练 ' + esc(m.coachName) + '</span>');
    if (m.consultantName) parts.push('<span>会籍 ' + esc(m.consultantName) + '</span>');
    parts.push('<span>入会 ' + esc((m.createTime || '').substring(0, 10)) + '</span>');
    box.innerHTML = parts.join('');
}

function renderProfileCards(cards) {
    var tbody = document.getElementById('profileCardsBody');
    if (!tbody) return;
    if (!cards.length) {
        tbody.innerHTML = '<tr><td colspan="5" class="empty-tip">暂无会员卡，点击右上角「办卡 / 续费」办理</td></tr>';
        return;
    }
    var html = '';
    cards.forEach(function (c) {
        var type = c.cardType || '';
        var limited = type === '次卡' || type === '私教课包';
        var val = limited
            ? ('剩余 <b>' + (Number(c.remainingTimes) || 0) + '</b> / ' + (Number(c.totalTimes) || 0) + ' 次')
            : (type === '储值卡' ? ('余额 <b class="text-red">' + money(c.balance) + '</b>') : '不限次');
        var exp = c.expireDate ? (esc(c.expireDate) + (c.daysLeft !== null && c.daysLeft !== undefined && c.status !== '已退' ? '<div class="sub-text">' + (c.daysLeft >= 0 ? '剩 ' + c.daysLeft + ' 天' : '已过期 ' + Math.abs(c.daysLeft) + ' 天') + '</div>' : '')) : '长期有效';
        var eff = c.effectiveStatus || c.status;
        var stCls = eff === '生效' ? 'tag-on' : (eff === '冻结' ? 'tag-warn' : (eff === '已退' ? 'tag-gray' : 'tag-off'));
        var acts = '';
        if (memberRoleCanOperate() && c.status === '生效') {
            if (type === '储值卡') acts += '<button class="btn btn-sm btn-success" onclick="openCardAction(\'recharge\',' + c.id + ',' + c.memberId + ')">充值</button>';
            if (type !== '储值卡') acts += '<button class="btn btn-sm btn-default" onclick="openCardAction(\'freeze\',' + c.id + ',' + c.memberId + ')">停卡</button>';
        }
        if (memberRoleCanOperate() && c.status === '冻结') {
            acts += '<button class="btn btn-sm btn-primary" onclick="openCardAction(\'resume\',' + c.id + ',' + c.memberId + ')">恢复</button>';
        }
        if (window.CURRENT_ROLE === 'admin' && c.status !== '已退') {
            acts += '<button class="btn btn-sm btn-default" onclick="openCardAction(\'transfer\',' + c.id + ',' + c.memberId + ')">转卡</button>'
                + '<button class="btn btn-sm btn-danger" onclick="openCardAction(\'refund\',' + c.id + ',' + c.memberId + ')">退卡</button>';
        }
        html += '<tr>'
            + '<td><b>' + esc(type) + '</b>' + (c.packageName ? '<div class="sub-text">' + esc(c.packageName) + '</div>' : '') + '</td>'
            + '<td>' + val + '</td>'
            + '<td>' + exp + '</td>'
            + '<td><span class="tag ' + stCls + '">' + esc(eff) + '</span></td>'
            + '<td><div class="row-actions">' + (acts || '<span class="text-gray">-</span>') + '</div></td>'
            + '</tr>';
    });
    tbody.innerHTML = html;
}

// 通用表格渲染：
//  - 订单流水 / 卡流水 / 预约课程 / 入场记录：分页显示，每页 3 条
//  - 其余（体测 / 跟进）：沿用超过阈值折叠展开
function renderRecordRows(tbodyId, section, colSpan, rows, emptyText) {
    var tbody = document.getElementById(tbodyId);
    if (!tbody) return;
    if (!rows.length) {
        tbody.innerHTML = '<tr><td colspan="' + colSpan + '" class="empty-tip">' + emptyText + '</td></tr>';
        return;
    }
    if (MEMBER_RECORD_PAGED[section]) {
        renderPagedRecordRows(tbody, section, colSpan, rows);
        return;
    }
    var limit = MEMBER_RECORD_FOLD_LIMIT;
    var foldable = rows.length > limit;
    var expanded = memberRecordExpanded[section] === true;
    var shown = (foldable && !expanded) ? rows.slice(0, limit) : rows;
    var html = shown.join('');
    if (foldable) {
        html += '<tr class="record-fold-row"><td colspan="' + colSpan + '">'
            + '<button type="button" class="record-fold-btn" onclick="toggleMemberRecordFold(\'' + section + '\')">'
            + (expanded ? '收起 ▴（共 ' + rows.length + ' 条）' : '展开全部 ▾（共 ' + rows.length + ' 条）')
            + '</button></td></tr>';
    }
    tbody.innerHTML = html;
}

function renderPagedRecordRows(tbody, section, colSpan, rows) {
    var size = MEMBER_RECORD_PAGE_SIZE;
    var pages = Math.max(1, Math.ceil(rows.length / size));
    var page = Number(memberRecordPage[section]) || 1;
    if (page > pages) page = pages;
    if (page < 1) page = 1;
    memberRecordPage[section] = page;
    var start = (page - 1) * size;
    var html = rows.slice(start, start + size).join('');
    if (rows.length > size) {
        html += '<tr class="record-pager-row"><td colspan="' + colSpan + '">'
            + '<div class="pager pager-sm record-pager">'
            + '<span class="pager-total">共 ' + rows.length + ' 条 · 第 ' + page + ' / ' + pages + ' 页</span>'
            + '<button type="button" class="pager-btn"' + (page <= 1 ? ' disabled' : ' onclick="gotoMemberRecordPage(\'' + section + '\',' + (page - 1) + ')"') + '>上一页</button>';
        pagerPageItems(page, pages).forEach(function (p) {
            if (p === '...') {
                html += '<span class="pager-ellipsis">…</span>';
            } else {
                html += '<button type="button" class="pager-btn' + (p === page ? ' active' : '')
                    + '" onclick="gotoMemberRecordPage(\'' + section + '\',' + p + ')">' + p + '</button>';
            }
        });
        html += '<button type="button" class="pager-btn"' + (page >= pages ? ' disabled' : ' onclick="gotoMemberRecordPage(\'' + section + '\',' + (page + 1) + ')"') + '>下一页</button>'
            + '</div></td></tr>';
    }
    tbody.innerHTML = html;
}

function gotoMemberRecordPage(section, page) {
    if (!MEMBER_RECORD_PAGED[section]) return;
    memberRecordPage[section] = page;
    if (!memberRecordsLastData) return;
    if (section === 'orders') renderMemberRecordOrders(memberRecordsLastData.orders || []);
    else if (section === 'checkIns') renderMemberRecordCheckins(memberRecordsLastData.checkIns || []);
    else if (section === 'bookings') renderMemberRecordBookings(memberRecordsLastData.bookings || []);
    else if (section === 'flows') renderMemberRecordFlows(memberRecordsLastData.cardFlows || []);
}

function toggleMemberRecordFold(section) {
    memberRecordExpanded[section] = !memberRecordExpanded[section];
    if (!memberRecordsLastData) return;
    renderMemberRecordMeasures(memberRecordsLastData.measures || []);
    renderMemberRecordFollows(memberRecordsLastData.follows || []);
}

function numOrDash(v, suffix) {
    if (v === null || v === undefined || v === '') return '-';
    return (Number(v) || 0) + (suffix || '');
}

function renderMemberRecordMeasures(list) {
    var rows = (list || []).map(function (r) {
        var parts = [numOrDash(r.waist), numOrDash(r.chest), numOrDash(r.hip), numOrDash(r.arm)];
        return '<tr><td>' + esc(r.measureDate || '-') + '</td>'
            + '<td>' + numOrDash(r.weight) + '</td>'
            + '<td>' + numOrDash(r.bodyFat) + '</td>'
            + '<td>' + parts.join(' / ') + '</td>'
            + '<td>' + esc(r.coach || r.operator || '-') + '</td></tr>';
    });
    renderRecordRows('memberRecordsMeasuresBody', 'measures', 5, rows, '暂无体测记录');
}

function renderMemberRecordFollows(list) {
    var rows = (list || []).map(function (r) {
        return '<tr><td>' + esc(r.createTime || '-') + '</td>'
            + '<td>' + esc(r.content || '') + '</td>'
            + '<td>' + esc(r.nextTime || '-') + '</td>'
            + '<td>' + esc(r.operator || '-') + '</td></tr>';
    });
    renderRecordRows('memberRecordsFollowsBody', 'follows', 4, rows, '暂无跟进记录');
}

function renderMemberRecordOrders(orders) {
    var rows = (orders || []).map(function (o) {
        var status = o.status === '已退款'
            ? '<span class="tag tag-off" title="' + esc(o.refundReason || '') + '">已退款</span>'
            : esc(o.status);
        return '<tr>'
            + '<td>' + esc(o.orderNo) + '</td>'
            + '<td>' + esc(o.orderType) + '</td>'
            + '<td>' + esc(o.itemSummary || '-') + '</td>'
            + '<td class="text-red">' + money(o.totalAmount) + '</td>'
            + '<td>' + (Number(o.discountAmount) > 0 ? money(o.discountAmount) + (o.couponName ? '<div class="sub-text">' + esc(o.couponName) + '</div>' : '') : '-') + '</td>'
            + '<td>' + esc(o.payMethod) + '</td>'
            + '<td>' + status + '</td>'
            + '<td>' + esc(o.createTime || '-') + '</td>'
            + '</tr>';
    });
    renderRecordRows('memberRecordsOrdersBody', 'orders', 8, rows, '暂无订单流水');
}

function renderMemberRecordCheckins(checkIns) {
    var rows = (checkIns || []).map(function (c) {
        return '<tr>'
            + '<td>' + esc(c.checkInTime || '-') + '</td>'
            + '<td>' + esc(c.entryType) + '</td>'
            + '<td>' + esc(c.cardType || '-') + '</td>'
            + '<td>' + (c.entryType === '散客门票' ? '-' : (Number(c.remainingTimes) || 0)) + '</td>'
            + '<td>' + (c.checkOutTime ? esc(c.checkOutTime) : '<span class="tag tag-on">在场</span>') + '</td>'
            + '</tr>';
    });
    renderRecordRows('memberRecordsCheckinsBody', 'checkIns', 5, rows, '暂无入场记录');
}

function memberBookingStatusTag(status) {
    if (status === '已核销') return '<span class="tag tag-on">已核销</span>';
    if (status === '已取消') return '<span class="tag tag-off">已取消</span>';
    return '<span class="tag tag-warn">' + esc(status || '已预约') + '</span>';
}

function renderMemberRecordBookings(bookings) {
    var rows = (bookings || []).map(function (b) {
        return '<tr>'
            + '<td>' + esc(b.courseName || '-') + '</td>'
            + '<td>' + esc(b.coachName || '-') + '</td>'
            + '<td>' + esc(b.roomName || '-') + '</td>'
            + '<td>' + esc(b.bookingDate || '-') + '</td>'
            + '<td>' + esc(b.startTime || '') + ' - ' + esc(b.endTime || '') + '</td>'
            + '<td class="text-red">' + money(b.amount) + '</td>'
            + '<td>' + memberBookingStatusTag(b.status) + '</td>'
            + '</tr>';
    });
    renderRecordRows('memberRecordsBookingsBody', 'bookings', 7, rows, '暂无预约课程');
}

function renderMemberRecordFlows(flows) {
    var rows = (flows || []).map(function (f) {
        var amt = Number(f.amount) || 0;
        var td = Number(f.timesDelta) || 0;
        return '<tr>'
            + '<td>' + esc(f.createTime || '-') + '</td>'
            + '<td>' + esc(f.flowType || '-') + (f.cardType ? '<div class="sub-text">' + esc(f.cardType) + '</div>' : '') + '</td>'
            + '<td class="' + (amt > 0 ? 'text-green' : (amt < 0 ? 'text-red' : '')) + '">' + (amt === 0 ? '-' : (amt > 0 ? '+' : '') + money(amt)) + '</td>'
            + '<td>' + (td === 0 ? '-' : (td > 0 ? '+' : '') + td) + '</td>'
            + '<td>' + money(f.balanceAfter) + '</td>'
            + '<td>' + esc(f.operator || '-') + '</td>'
            + '<td>' + esc(f.remark || '-') + '</td>'
            + '</tr>';
    });
    renderRecordRows('memberRecordsFlowsBody', 'flows', 7, rows, '暂无卡流水');
}

// ==================== 体测 / 跟进录入 ====================
function toggleMeasureForm() {
    var form = document.getElementById('measureForm');
    if (!form) return;
    var show = form.style.display === 'none';
    form.style.display = show ? '' : 'none';
    if (show) {
        var d = document.getElementById('measureDate');
        if (d && !d.value) d.value = todayStr();
        ['measureWeight', 'measureBodyFat', 'measureHeight', 'measureWaist', 'measureChest', 'measureHip', 'measureArm', 'measureRemark'].forEach(function (id) {
            var el = document.getElementById(id);
            if (el) el.value = '';
        });
        var w = document.getElementById('measureWeight');
        if (w) w.focus();
    }
}

function readNum(id) {
    var el = document.getElementById(id);
    if (!el || el.value === '') return '';
    return el.value;
}

function saveMeasure() {
    if (!memberRecordsMemberId) return;
    var date = (document.getElementById('measureDate') || {}).value;
    if (!date) { toast('请选择测量日期', 'error'); return; }
    var params = {
        memberId: memberRecordsMemberId,
        measureDate: date,
        weight: readNum('measureWeight'),
        bodyFat: readNum('measureBodyFat'),
        height: readNum('measureHeight'),
        waist: readNum('measureWaist'),
        chest: readNum('measureChest'),
        hip: readNum('measureHip'),
        arm: readNum('measureArm'),
        remark: (document.getElementById('measureRemark') || {}).value || ''
    };
    if (params.weight === '' && params.bodyFat === '' && params.waist === '' && params.chest === '' && params.hip === '' && params.arm === '') {
        toast('请至少填写一项体测数据', 'error');
        return;
    }
    apiPost('api2/member/measure/add', params).then(function () {
        toast('体测记录已保存', 'success');
        toggleMeasureForm();
        loadMemberRecords(memberRecordsMemberId, true);
    }).catch(showError);
}

function saveMemberFollow() {
    if (!memberRecordsMemberId) return;
    var content = (document.getElementById('memberFollowContent') || {}).value || '';
    if (!content.trim()) { toast('请填写跟进内容', 'error'); return; }
    apiPost('api2/member/follow/add', {
        memberId: memberRecordsMemberId,
        content: content.trim(),
        nextTime: (document.getElementById('memberFollowNext') || {}).value || ''
    }).then(function () {
        toast('跟进已记录', 'success');
        document.getElementById('memberFollowContent').value = '';
        document.getElementById('memberFollowNext').value = '';
        loadMemberRecords(memberRecordsMemberId, true);
    }).catch(showError);
}
