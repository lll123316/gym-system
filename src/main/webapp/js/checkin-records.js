// ==================== 入场核销记录 ====================
var checkinRecords = [];

function initCheckinFilterDates() {
    var today = todayStr();
    var start = document.getElementById('checkinStartDate');
    var end = document.getElementById('checkinEndDate');
    if (start && !start.value) start.value = today;
    if (end && !end.value) end.value = today;
}

function loadCheckinRecords(keepPage) {
    initCheckinFilterDates();
    var start = document.getElementById('checkinStartDate');
    var end = document.getElementById('checkinEndDate');
    var keywordInput = document.getElementById('checkinKeyword');
    var typeInput = document.getElementById('checkinTypeFilter');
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

    var tbody = document.getElementById('checkinTableBody');
    var tip = document.getElementById('checkinResultTip');
    if (!keepPage) pagerReset('checkins');
    if (tbody) tbody.innerHTML = '<tr><td colspan="11" class="empty-tip">查询中...</td></tr>';
    if (tip) tip.textContent = '查询中...';
    clearPager('checkinPager');

    var url = 'api/checkins?limit=500&startDate=' + encodeURIComponent(startDate)
        + '&endDate=' + encodeURIComponent(endDate);
    if (keyword) url += '&keyword=' + encodeURIComponent(keyword);
    if (entryType) url += '&entryType=' + encodeURIComponent(entryType);

    return apiGet(url).then(function (list) {
        checkinRecords = list || [];
        renderCheckinStats(checkinRecords);
        renderCheckinTable(checkinRecords);
        if (tip) {
            tip.textContent = '共 ' + checkinRecords.length + ' 条记录'
                + (checkinRecords.length >= 500 ? '（最多显示最近 500 条，请缩小日期范围）' : '');
        }
    }).catch(function (err) {
        showError(err);
        checkinRecords = [];
        renderCheckinStats([]);
        if (tbody) tbody.innerHTML = '<tr><td colspan="11" class="empty-tip">入场记录加载失败</td></tr>';
        if (tip) tip.textContent = '加载失败';
        clearPager('checkinPager');
    });
}

function renderCheckinStats(records) {
    var box = document.getElementById('checkinStats');
    if (!box) return;
    var memberCount = 0;
    var walkinCount = 0;
    var walkinAmount = 0;
    records.forEach(function (r) {
        if (r.entryType === '散客门票') {
            walkinCount++;
            walkinAmount += Number(r.amount) || 0;
        } else {
            memberCount++;
        }
    });
    box.innerHTML =
        '<div class="stat-card blue"><div class="label">记录总数</div><div class="num">' + records.length + '</div></div>'
        + '<div class="stat-card green"><div class="label">会员核销</div><div class="num">' + memberCount + '</div></div>'
        + '<div class="stat-card orange"><div class="label">散客门票</div><div class="num">' + walkinCount + '</div></div>'
        + '<div class="stat-card red"><div class="label">门票收入</div><div class="num">' + money(walkinAmount) + '</div></div>';
}

function renderCheckinTable(records) {
    var tbody = document.getElementById('checkinTableBody');
    if (!tbody) return;
    records = records || [];
    renderPager('checkinPager', 'checkins', records.length, function () {
        renderCheckinTable(records);
    });
    if (!records.length) {
        tbody.innerHTML = '<tr><td colspan="11" class="empty-tip">当前条件下暂无入场记录</td></tr>';
        return;
    }
    var pageRows = pagerSlice('checkins', records);
    var html = '';
    pageRows.forEach(function (r) {
        var isWalkin = r.entryType === '散客门票';
        var typeTag = isWalkin
            ? '<span class="tag tag-gray">散客门票</span>'
            : '<span class="tag tag-on">会员核销</span>';
        var cardDetail = remainingText(r.cardType, r.remainingTimes, r.entryType);
        var amount = Number(r.amount) > 0 ? money(r.amount) : '-';
        var statusCell = r.checkOutTime
            ? '<span class="tag tag-gray">已退场</span><div style="font-size:11px;color:#6b7280;margin-top:2px;">' + esc(formatCheckinTime(r.checkOutTime)) + '</div>'
            : '<span class="tag tag-warn">在场</span> <button class="btn btn-sm btn-warning" style="padding:2px 6px;font-size:10px;" onclick="doCheckout(' + r.id + ')">退场</button>';
        html += '<tr>'
            + '<td>' + esc(formatCheckinTime(r.checkInTime)) + '</td>'
            + '<td>' + esc(r.memberName || '-') + '</td>'
            + '<td>' + esc(r.memberNo || '-') + '</td>'
            + '<td>' + esc(r.phone || '-') + '</td>'
            + '<td>' + typeTag + '</td>'
            + '<td>' + esc(cardDetail) + '</td>'
            + '<td class="text-red text-bold">' + amount + '</td>'
            + '<td>' + esc(r.payMethod || '-') + '</td>'
            + '<td>' + esc(r.operator || '-') + '</td>'
            + '<td>' + statusCell + '</td>'
            + '<td>' + esc(r.remark || '-') + '</td>'
            + '</tr>';
    });
    tbody.innerHTML = html;
}

function formatCheckinTime(value) {
    if (!value) return '-';
    var s = String(value);
    if (s.length > 19) s = s.substring(0, 19);
    return s;
}

function resetCheckinFilters() {
    var today = todayStr();
    var start = document.getElementById('checkinStartDate');
    var end = document.getElementById('checkinEndDate');
    var keyword = document.getElementById('checkinKeyword');
    var type = document.getElementById('checkinTypeFilter');
    if (start) start.value = today;
    if (end) end.value = today;
    if (keyword) keyword.value = '';
    if (type) type.value = '';
    loadCheckinRecords();
}

function exportCheckinRecords() {
    if (!checkinRecords.length) {
        toast('当前没有可导出的入场记录', 'info');
        return;
    }
    var rows = [['入场时间', '姓名', '会员编号', '手机号', '类型', '卡类型', '剩余次数',
        '金额', '支付方式', '操作员', '退场时间', '备注']];
    checkinRecords.forEach(function (r) {
        rows.push([
            formatCheckinTime(r.checkInTime),
            r.memberName || '',
            r.memberNo || '',
            r.phone || '',
            r.entryType || '',
            r.cardType || '',
            r.entryType === '散客门票' ? '-'
                : ((r.cardType === '次卡' || r.cardType === '私教课包')
                    ? (Number(r.remainingTimes) || 0) : '不限'),
            Number(r.amount) || 0,
            r.payMethod || '',
            r.operator || '',
            r.checkOutTime ? formatCheckinTime(r.checkOutTime) : '在场',
            r.remark || ''
        ]);
    });
    var csv = '\uFEFF' + rows.map(function (row) {
        return row.map(csvCell).join(',');
    }).join('\r\n');
    var start = document.getElementById('checkinStartDate');
    var end = document.getElementById('checkinEndDate');
    var name = '入场核销记录_' + (start ? start.value : todayStr()) + '_' + (end ? end.value : todayStr()) + '.csv';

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

function csvCell(value) {
    var s = value === null || value === undefined ? '' : String(value);
    // 避免 Excel 将 = + - @ 开头的内容当作公式执行
    if (/^[=+\-@]/.test(s)) s = "'" + s;
    return '"' + s.replace(/"/g, '""') + '"';
}

function refreshCheckinRecordsIfVisible() {
    if (typeof currentPage !== 'undefined' && currentPage === 'checkins') {
        loadCheckinRecords(true);
    }
}
