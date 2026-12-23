// ==================== 经营报表 ====================
var reportData = null;

function pad2(n) { return ('0' + n).slice(-2); }
function ymd(d) { return d.getFullYear() + '-' + pad2(d.getMonth() + 1) + '-' + pad2(d.getDate()); }

function setReportRange(kind) {
    var s = document.getElementById('reportStart');
    var e = document.getElementById('reportEnd');
    if (!s || !e) return;
    var now = new Date();
    var start = new Date(now.getFullYear(), now.getMonth(), now.getDate());
    if (kind === 'month') start = new Date(now.getFullYear(), now.getMonth(), 1);
    else if (kind === 'last30') start = new Date(now.getTime() - 29 * 86400000);
    s.value = ymd(start);
    e.value = ymd(now);
    loadReport();
}

function loadReport() {
    var s = (document.getElementById('reportStart') || {}).value || '';
    var e = (document.getElementById('reportEnd') || {}).value || '';
    var url = 'api2/report' + (s || e ? '?start=' + encodeURIComponent(s) + '&end=' + encodeURIComponent(e) : '');
    var sumBox = document.getElementById('reportSummary');
    if (sumBox) sumBox.innerHTML = '<div class="empty-tip" style="grid-column:1/-1;">加载中...</div>';
    return apiGet(url).then(function (data) {
        reportData = data || {};
        if (document.getElementById('reportStart') && !document.getElementById('reportStart').value) document.getElementById('reportStart').value = data.start || '';
        if (document.getElementById('reportEnd') && !document.getElementById('reportEnd').value) document.getElementById('reportEnd').value = data.end || '';
        renderReportSummary(reportData.summary || {}, reportData.start, reportData.end);
        renderReportGroup('reportByTypeBody', reportData.byType || [], '暂无订单');
        renderReportGroup('reportByPayBody', reportData.byPay || [], '暂无支付数据');
        renderReportProfit(reportData.profit || {});
        renderReportRank(reportData.productRank || []);
        renderReportStaff(reportData.staffPerf || []);
        renderReportRefunds(reportData.refunds || []);
    }).catch(function (err) {
        showError(err);
        if (sumBox) sumBox.innerHTML = '<div class="empty-tip" style="grid-column:1/-1;">报表加载失败</div>';
    });
}

function renderReportSummary(s, start, end) {
    var box = document.getElementById('reportSummary');
    if (!box) return;
    var cards = [
        { label: '实收金额', value: money(s.revenue), cls: 'green', sub: (start || '') + ' ~ ' + (end || '') },
        { label: '退款金额', value: money(s.refund), cls: 'red', sub: '净收入 ' + money(s.net) },
        { label: '订单数', value: s.orderCount || 0, cls: 'blue', sub: '客单价 ' + money(s.avgOrder) },
        { label: '新增会员', value: s.newMembers || 0, cls: 'blue', sub: '入场 ' + (s.checkIns || 0) + ' 人次' },
        { label: '办卡 / 续费', value: money(s.cardRevenue), cls: 'orange', sub: '含办卡、续费、买课' },
        { label: '购课收入', value: money(s.courseRevenue), cls: 'orange', sub: '私教课 / 课程包' },
        { label: '储值充值', value: money(s.rechargeRevenue), cls: 'purple', sub: '储值卡充值到账' },
        { label: '商品零售', value: money(s.goodsRevenue), cls: 'green', sub: '商品销售' }
    ];
    var html = '';
    cards.forEach(function (c) {
        html += '<div class="stat-card ' + c.cls + '"><div class="label">' + esc(c.label) + '</div>'
            + '<div class="num">' + c.value + '</div><div class="stat-sub">' + esc(c.sub) + '</div></div>';
    });
    box.innerHTML = html;
}

function renderReportGroup(tbodyId, rows, emptyText) {
    var tbody = document.getElementById(tbodyId);
    if (!tbody) return;
    if (!rows.length) { tbody.innerHTML = '<tr><td colspan="4" class="empty-tip">' + emptyText + '</td></tr>'; return; }
    var total = 0;
    rows.forEach(function (r) { total += Number(r.amount) || 0; });
    var html = '';
    rows.forEach(function (r) {
        var amt = Number(r.amount) || 0;
        var pct = total > 0 ? (amt / total * 100).toFixed(1) + '%' : '0%';
        html += '<tr><td>' + esc(r.name || '-') + '</td>'
            + '<td class="text-right">' + (Number(r.count) || 0) + '</td>'
            + '<td class="text-right text-red text-bold">' + money(amt) + '</td>'
            + '<td class="text-right">' + pct + '</td></tr>';
    });
    tbody.innerHTML = html;
}

function renderReportProfit(p) {
    var box = document.getElementById('reportProfit');
    var sub = document.getElementById('reportProfitSub');
    if (sub) sub.textContent = '商品销售毛利';
    if (!box) return;
    var rev = Number(p.goodsRevenue) || 0, cost = Number(p.goodsCost) || 0, pf = Number(p.goodsProfit) || 0;
    var rate = rev > 0 ? (pf / rev * 100).toFixed(1) + '%' : '-';
    box.innerHTML = '<div class="profit-grid">'
        + '<div class="profit-item"><span>商品销售额</span><b>' + money(rev) + '</b></div>'
        + '<div class="profit-item"><span>商品成本</span><b>' + money(cost) + '</b></div>'
        + '<div class="profit-item"><span>商品毛利</span><b class="text-red">' + money(pf) + '</b></div>'
        + '<div class="profit-item"><span>毛利率</span><b>' + rate + '</b></div>'
        + '</div>';
}

function renderReportRank(rows) {
    var tbody = document.getElementById('reportProductRankBody');
    if (!tbody) return;
    if (!rows.length) { tbody.innerHTML = '<tr><td colspan="4" class="empty-tip">暂无商品销售</td></tr>'; return; }
    var html = '';
    rows.forEach(function (r) {
        html += '<tr><td>' + esc(r.name || '-') + '</td>'
            + '<td class="text-right">' + (Number(r.qty) || 0) + '</td>'
            + '<td class="text-right text-red">' + money(r.amount) + '</td>'
            + '<td class="text-right">' + money(r.cost) + '</td></tr>';
    });
    tbody.innerHTML = html;
}

function renderReportStaff(rows) {
    var tbody = document.getElementById('reportStaffBody');
    if (!tbody) return;
    if (!rows.length) { tbody.innerHTML = '<tr><td colspan="6" class="empty-tip">暂无员工业绩</td></tr>'; return; }
    var html = '';
    rows.forEach(function (r) {
        html += '<tr><td>' + esc(r.position || '-') + '</td><td><b>' + esc(r.name || '-') + '</b></td>'
            + '<td class="text-right">' + (Number(r.orderCount) || 0) + '</td>'
            + '<td class="text-right text-red">' + money(r.orderAmount) + '</td>'
            + '<td class="text-right">' + (Number(r.classCount) || 0) + '</td>'
            + '<td class="text-right text-red">' + money(r.classAmount) + '</td></tr>';
    });
    tbody.innerHTML = html;
}

function renderReportRefunds(rows) {
    var tbody = document.getElementById('reportRefundBody');
    if (!tbody) return;
    if (!rows.length) { tbody.innerHTML = '<tr><td colspan="8" class="empty-tip">本区间暂无退款</td></tr>'; return; }
    var html = '';
    rows.forEach(function (r) {
        html += '<tr><td>' + esc(r.orderNo || '-') + '</td><td>' + esc(r.orderType || '-') + '</td>'
            + '<td>' + esc(r.memberName || '-') + '</td>'
            + '<td class="text-right">' + money(r.totalAmount) + '</td>'
            + '<td class="text-right text-red text-bold">' + money(r.refundAmount) + '</td>'
            + '<td>' + esc(r.refundReason || '-') + '</td><td>' + esc(r.refundOperator || '-') + '</td>'
            + '<td>' + esc(r.refundTime || '-') + '</td></tr>';
    });
    tbody.innerHTML = html;
}
