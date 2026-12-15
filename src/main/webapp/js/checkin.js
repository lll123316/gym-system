// ==================== 会员查询 / 入场核销 ====================
var memberLookupResults = [];

function findMember(id) {
    for (var i = 0; i < allMembers.length; i++) {
        if (Number(allMembers[i].id) === Number(id)) return allMembers[i];
    }
    return null;
}

function memberLookupTag(m) {
    if (m.status === '正常') return '<span class="tag tag-on">正常持卡</span>';
    if (m.status === '已冻结') return '<span class="tag tag-warn">已冻结</span>';
    if (m.status === '已过期' || m.hasExpiredCard) return '<span class="tag tag-off">已过期</span>';
    return '<span class="tag tag-gray">未办卡</span>';
}

function searchMemberForCheckin() {
    var input = document.getElementById('memberSearchInput');
    var keyword = input ? input.value.trim() : '';
    if (!keyword) {
        toast('请输入会员姓名、手机号或卡号', 'info');
        if (input) input.focus();
        return;
    }
    var box = document.getElementById('memberResult');
    pagerReset('memberResult');
    clearPager('memberResultPager');
    if (box) box.innerHTML = '<div class="empty-tip">查询中...</div>';
    apiGet('api2/members?limit=50&keyword=' + encodeURIComponent(keyword)).then(function (list) {
        memberLookupResults = list || [];
        allMembers = memberLookupResults.slice();
        renderMemberResult();
    }).catch(function (err) {
        showError(err);
        clearPager('memberResultPager');
        if (box) box.innerHTML = '<div class="empty-tip">查询失败</div>';
    });
}

function renderMemberResult() {
    var box = document.getElementById('memberResult');
    if (!box) return;
    if (!memberLookupResults.length) {
        clearPager('memberResultPager');
        box.innerHTML = '<div class="empty-tip">未找到匹配的会员，可点击「新增会员」录入资料。</div>';
        return;
    }
    // 会员查询结果固定每页 4 人
    var pageRows = pagerSlice('memberResult', memberLookupResults);
    if (pagerNeedPager('memberResult', memberLookupResults.length)) {
        renderPager('memberResultPager', 'memberResult', memberLookupResults.length, renderMemberResult);
    } else {
        clearPager('memberResultPager');
    }
    var html = '';
    pageRows.forEach(function (m) {
        var detail = esc(m.cardSummary || m.cardType || '未办卡');
        if (m.nearestExpire) detail += ' · 最近到期 ' + esc(m.nearestExpire);
        if (m.cardType === '次卡' || m.cardType === '私教课包') detail += ' · 剩余 ' + (Number(m.remainingTimes) || 0) + ' 次';
        else if (Number(m.totalBalance) > 0) detail += ' · 储值余额 ' + money(m.totalBalance);
        html += '<div class="member-found" style="margin-bottom:8px;">'
            + '<div class="avatar">' + esc((m.name || '?').substring(0, 1)) + '</div>'
            + '<div class="m-info"><div class="n">' + esc(m.name) + memberLookupTag(m) + '</div>'
            + '<div class="d">' + esc(m.memberNo || '-') + ' · ' + esc(m.phone || '无手机号') + '</div>'
            + '<div class="d">' + detail + '</div></div>'
            + '<div class="m-actions">'
            + '<button class="btn btn-sm btn-success" onclick="checkInMember(' + m.id + ')">入场核销</button>'
            + '<button class="btn btn-sm btn-default" onclick="selectMemberForCart(' + m.id + ')">加入收银</button>'
            + '<button class="btn btn-sm btn-primary" onclick="openRenewById(' + m.id + ')">办卡 / 续费</button>'
            + '<button class="btn btn-sm btn-default" onclick="showMemberRecords(' + m.id + ')">档案</button>'
            + '</div></div>';
    });
    box.innerHTML = html;
}

function selectMemberForCart(id) {
    var m = findMember(id);
    if (!m) return;
    selectedMember = m;
    renderCart();
    toast('已选择会员：' + m.name, 'success');
}

function checkInMember(id) {
    var m = findMember(id);
    apiPost('api2/checkin/member', { memberId: id }).then(function (res) {
        var name = res.memberName || (m ? m.name : '会员');
        var tip = res.limited
            ? ('（' + res.cardType + '，剩余 ' + res.remainingTimes + ' 次）')
            : ('（' + res.cardType + '）');
        toast(name + ' 入场成功 ' + tip, 'success');
        if (m) {
            if (res.limited) m.remainingTimes = res.remainingTimes;
            if (res.cardId) m.lastVisit = new Date().toISOString().substring(0, 10);
        }
        if (typeof renderMemberResult === 'function' && currentPage === 'main' && memberLookupResults.length) renderMemberResult();
        if (currentPage === 'member' && typeof loadMemberPage === 'function') loadMemberPage(true);
        if (typeof loadDashboard === 'function') loadDashboard(true);
        if (typeof refreshCheckinRecordsIfVisible === 'function') refreshCheckinRecordsIfVisible();
        if (memberRecordsMemberId === Number(id) && typeof loadMemberRecords === 'function') loadMemberRecords(id, true);
        if (currentPage === 'overview' && typeof loadOverview === 'function') loadOverview();
    }).catch(function (err) {
        showError(err);
    });
}

function focusMemberSearch() {
    if (currentPage !== 'main') switchPage('main');
    var input = document.getElementById('memberSearchInput');
    if (input) { input.focus(); input.select(); }
}
