// ==================== 退场记录 ====================
var checkoutRecords = [];
var pendingCheckIns = [];

function initCheckoutFilterDates() {
    var today = todayStr();
    var start = document.getElementById('checkoutStartDate');
    var end = document.getElementById('checkoutEndDate');
    if (start && !start.value) start.value = today;
    if (end && !end.value) end.value = today;
}

// 进入退场记录页：同时加载「当前在场」与「退场明细」
function loadCheckouts(keepPage) {
    initCheckoutFilterDates();
    loadPendingCheckIns(keepPage);
    return loadCheckoutRecords(keepPage);
}

function loadPendingCheckIns(keepPage) {
    var tbody = document.getElementById('pendingTableBody');
    if (!keepPage) pagerReset('pending');
    if (tbody) tbody.innerHTML = '<tr><td colspan="8" class="empty-tip">查询中...</td></tr>';
    clearPager('pendingPager');
    return apiGet('api/checkins/pending').then(function (list) {
        pendingCheckIns = list || [];
        renderPendingTable(pendingCheckIns);
        renderCheckoutStats();
    }).catch(function (err) {
        showError(err);
        pendingCheckIns = [];
        if (tbody) tbody.innerHTML = '<tr><td colspan="8" class="empty-tip">在场记录加载失败</td></tr>';
        var tip = document.getElementById('pendingResultTip');
        if (tip) tip.textContent = '加载失败';
        clearPager('pendingPager');
        renderCheckoutStats();
    });
}

function loadCheckoutRecords(keepPage) {
    initCheckoutFilterDates();
    var start = document.getElementById('checkoutStartDate');
    var end = document.getElementById('checkoutEndDate');
    var keywordInput = document.getElementById('checkoutKeyword');
    var typeInput = document.getElementById('checkoutTypeFilter');
    var startDate = start ? start.value : '';
    var endDate = end ? end.value : '';
    var keyword = keywordInput ? keywordInput.value.trim() : '';
    var entryType = typeInput ? typeInput.value : '';

    if (!startDate || !endDate) {
        toast('请选择完整的开始日期和结束日期', 'info');
        return;
    }
    if (startDate > endDate) {
        toast('开始日期不能晚于结束日期', 'error');
        return;
    }

    var tbody = document.getElementById('checkoutTableBody');
    var tip = document.getElementById('checkoutResultTip');
    if (!keepPage) pagerReset('checkouts');
    if (tbody) tbody.innerHTML = '<tr><td colspan="10" class="empty-tip">查询中...</td></tr>';
    if (tip) tip.textContent = '查询中...';
    clearPager('checkoutPager');

    var url = 'api/checkouts?limit=500&startDate=' + encodeURIComponent(startDate)
        + '&endDate=' + encodeURIComponent(endDate);
    if (keyword) url += '&keyword=' + encodeURIComponent(keyword);
    if (entryType) url += '&entryType=' + encodeURIComponent(entryType);

    return apiGet(url).then(function (list) {
        checkoutRecords = list || [];
        renderCheckoutTable(checkoutRecords);
        renderCheckoutStats();
        if (tip) {
            tip.textContent = '共 ' + checkoutRecords.length + ' 条记录'
                + (checkoutRecords.length >= 500 ? '（最多显示最近 500 条，请缩小日期范围）' : '');
        }
    }).catch(function (err) {
        showError(err);
        checkoutRecords = [];
        renderCheckoutStats();
        if (tbody) tbody.innerHTML = '<tr><td colspan="10" class="empty-tip">退场记录加载失败</td></tr>';
        if (tip) tip.textContent = '加载失败';
        clearPager('checkoutPager');
    });
}

function renderCheckoutStats() {
    var box = document.getElementById('checkoutStats');
    if (!box) return;
    var memberCount = 0;
    var walkinCount = 0;
    checkoutRecords.forEach(function (r) {
        if (r.entryType === '散客门票') walkinCount++;
        else memberCount++;
    });
    box.innerHTML =
        '<div class="stat-card green"><div class="label">当前在场</div><div class="num">' + pendingCheckIns.length + '</div></div>'
        + '<div class="stat-card blue"><div class="label">退场总数</div><div class="num">' + checkoutRecords.length + '</div></div>'
        + '<div class="stat-card orange"><div class="label">会员退场</div><div class="num">' + memberCount + '</div></div>'
        + '<div class="stat-card red"><div class="label">散客退场</div><div class="num">' + walkinCount + '</div></div>';
}

function renderPendingTable(records) {
    var tbody = document.getElementById('pendingTableBody');
    var tip = document.getElementById('pendingResultTip');
    records = records || [];
    if (tip) tip.textContent = records.length ? ('当前在场 ' + records.length + ' 人') : '当前没有在场人员';
    if (!tbody) return;
    renderPager('pendingPager', 'pending', records.length, function () {
        renderPendingTable(records);
    });
    if (!records.length) {
        tbody.innerHTML = '<tr><td colspan="8" class="empty-tip">当前没有在场人员，所有入场记录均已退场</td></tr>';
        return;
    }
    var pageRows = pagerSlice('pending', records);
    var html = '';
    pageRows.forEach(function (r) {
        var isWalkin = r.entryType === '散客门票';
        var typeTag = isWalkin
            ? '<span class="tag tag-gray">散客门票</span>'
            : '<span class="tag tag-on">会员核销</span>';
        var cardDetail = remainingText(r.cardType, r.remainingTimes, r.entryType);
        html += '<tr>'
            + '<td>' + esc(formatCheckinTime(r.checkInTime)) + '</td>'
            + '<td>' + esc(r.memberName || '-') + '</td>'
            + '<td>' + esc(r.memberNo || '-') + '</td>'
            + '<td>' + esc(r.phone || '-') + '</td>'
            + '<td>' + typeTag + '</td>'
            + '<td>' + esc(cardDetail) + '</td>'
            + '<td>' + esc(r.operator || '-') + '</td>'
            + '<td><button class="btn btn-sm btn-warning" onclick="doCheckout(' + r.id + ')">退场</button></td>'
            + '</tr>';
    });
    tbody.innerHTML = html;
}

function renderCheckoutTable(records) {
    var tbody = document.getElementById('checkoutTableBody');
    if (!tbody) return;
    records = records || [];
    renderPager('checkoutPager', 'checkouts', records.length, function () {
        renderCheckoutTable(records);
    });
    if (!records.length) {
        tbody.innerHTML = '<tr><td colspan="10" class="empty-tip">当前条件下暂无退场记录</td></tr>';
        return;
    }
    var pageRows = pagerSlice('checkouts', records);
    var html = '';
    pageRows.forEach(function (r) {
        var isWalkin = r.entryType === '散客门票';
        var typeTag = isWalkin
            ? '<span class="tag tag-gray">散客门票</span>'
            : '<span class="tag tag-on">会员核销</span>';
        var cardDetail = remainingText(r.cardType, r.remainingTimes, r.entryType);
        html += '<tr>'
            + '<td>' + esc(formatCheckinTime(r.checkOutTime)) + '</td>'
            + '<td>' + esc(formatCheckinTime(r.checkInTime)) + '</td>'
            + '<td>' + esc(r.memberName || '-') + '</td>'
            + '<td>' + esc(r.memberNo || '-') + '</td>'
            + '<td>' + esc(r.phone || '-') + '</td>'
            + '<td>' + typeTag + '</td>'
            + '<td>' + esc(cardDetail) + '</td>'
            + '<td>' + esc(formatStay(r.checkInTime, r.checkOutTime)) + '</td>'
            + '<td>' + esc(r.operator || '-') + '</td>'
            + '<td>' + esc(r.checkOutOperator || '-') + '</td>'
            + '</tr>';
    });
    tbody.innerHTML = html;
}

// 根据 id 跨列表查找入场记录（用于退场确认提示中显示姓名）
function findCheckInRecord(id) {
    var lists = [pendingCheckIns, checkoutRecords];
    if (typeof checkinRecords !== 'undefined') lists.push(checkinRecords);
    if (typeof todayCheckIns !== 'undefined') lists.push(todayCheckIns);
    for (var i = 0; i < lists.length; i++) {
        var list = lists[i] || [];
        for (var j = 0; j < list.length; j++) {
            if (Number(list[j].id) === Number(id)) return list[j];
        }
    }
    return null;
}

// 办理退场（会员 / 散客通用）
function doCheckout(recordId) {
    var record = findCheckInRecord(recordId);
    var who = record && record.memberName ? record.memberName : '该人员';
    if (!confirm('确认为「' + who + '」办理退场？')) return;
    apiPost('api/checkin/checkout', { recordId: recordId }).then(function (res) {
        if (res.success) {
            toast(who + ' 退场成功', 'success');
            refreshAfterCheckout();
        } else {
            toast('退场失败，请重试', 'error');
        }
    }).catch(showError);
}

function refreshAfterCheckout() {
    loadDashboard(true);
    if (currentPage === 'checkouts') {
        loadCheckouts(true);
    } else if (currentPage === 'checkins') {
        loadCheckinRecords(true);
    }
}

// 停留时长：入场到退场的间隔
function formatStay(inTime, outTime) {
    var a = parseDateTimeValue(inTime);
    var b = parseDateTimeValue(outTime);
    if (!a || !b || b.getTime() < a.getTime()) return '-';
    var mins = Math.round((b.getTime() - a.getTime()) / 60000);
    if (mins < 1) return '不足 1 分钟';
    var hours = Math.floor(mins / 60);
    var rest = mins % 60;
    if (hours > 0) return hours + ' 小时' + (rest > 0 ? ' ' + rest + ' 分钟' : '');
    return rest + ' 分钟';
}

function parseDateTimeValue(value) {
    if (!value) return null;
    var s = String(value).replace('T', ' ').replace(/\.\d+$/, '').replace(/-/g, '/');
    var d = new Date(s);
    if (isNaN(d.getTime())) return null;
    return d;
}

function resetCheckoutFilters() {
    var today = todayStr();
    var start = document.getElementById('checkoutStartDate');
    var end = document.getElementById('checkoutEndDate');
    var keyword = document.getElementById('checkoutKeyword');
    var type = document.getElementById('checkoutTypeFilter');
    if (start) start.value = today;
    if (end) end.value = today;
    if (keyword) keyword.value = '';
    if (type) type.value = '';
    loadCheckouts();
}

function exportCheckoutRecords() {
    if (!checkoutRecords.length) {
        toast('当前没有可导出的退场记录', 'info');
        return;
    }
    var rows = [['退场时间', '入场时间', '姓名', '会员编号', '手机号', '类型', '卡类型', '剩余次数',
        '停留时长', '入场操作员', '退场操作员']];
    checkoutRecords.forEach(function (r) {
        rows.push([
            formatCheckinTime(r.checkOutTime),
            formatCheckinTime(r.checkInTime),
            r.memberName || '',
            r.memberNo || '',
            r.phone || '',
            r.entryType || '',
            r.cardType || '',
            r.entryType === '散客门票' ? '-'
                : ((r.cardType === '次卡' || r.cardType === '私教课包')
                    ? (Number(r.remainingTimes) || 0) : '不限'),
            formatStay(r.checkInTime, r.checkOutTime),
            r.operator || '',
            r.checkOutOperator || ''
        ]);
    });
    var csv = '\uFEFF' + rows.map(function (row) {
        return row.map(csvCell).join(',');
    }).join('\r\n');
    var start = document.getElementById('checkoutStartDate');
    var end = document.getElementById('checkoutEndDate');
    var name = '退场记录_' + (start ? start.value : todayStr()) + '_' + (end ? end.value : todayStr()) + '.csv';

    if (window.navigator && window.navigator.msSaveBlob) {
        window.navigator.msSaveBlob(new Blob([csv], { type: 'text/csv;charset=utf-8;' }), name);
        return;
    }
    var blob = new Blob([csv], { type: 'text/csv;charset=utf-8;' });
    var link = document.createElement('a');
    link.href = URL.createObjectURL(blob);
    link.download = name;
    document.body.appendChild(link);
    link.click();
    document.body.removeChild(link);
    setTimeout(function () { URL.revokeObjectURL(link.href); }, 1000);
}
