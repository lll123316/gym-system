// ==================== 交班日结 ====================
var handoverData = null;

function loadHandoverPreview() {
    var kpi = document.getElementById('hoKpis');
    if (kpi) kpi.innerHTML = '<div class="empty-tip" style="grid-column:1/-1;">加载中...</div>';
    return apiGet('api2/handover/preview').then(function (data) {
        handoverData = data || {};
        renderHandover(data);
    }).catch(function (err) {
        showError(err);
        if (kpi) kpi.innerHTML = '<div class="empty-tip" style="grid-column:1/-1;">交班数据加载失败</div>';
    }).then(function () { loadHandoverHistory(); });
}

function renderHandover(d) {
    var kpi = document.getElementById('hoKpis');
    var period = document.getElementById('hoPeriod');
    if (period) period.textContent = '统计区间 ' + (d.startTime || '') + ' ~ ' + (d.endTime || '');
    if (kpi) {
        kpi.innerHTML =
            '<div class="stat-card green"><div class="label">本班收款</div><div class="num">' + money(d.totalAmount) + '</div><div class="stat-sub">' + (d.orderCount || 0) + ' 笔已支付</div></div>'
            + '<div class="stat-card red"><div class="label">本班退款</div><div class="num">' + money(d.refundAmount) + '</div><div class="stat-sub">' + (d.refundCount || 0) + ' 笔</div></div>'
            + '<div class="stat-card blue"><div class="label">实收净额</div><div class="num">' + money(d.netAmount) + '</div><div class="stat-sub">收款 − 退款</div></div>'
            + '<div class="stat-card orange"><div class="label">现金</div><div class="num">' + money(d.cashAmount) + '</div><div class="stat-sub">微信 ' + money(d.wechatAmount) + ' · 支付宝 ' + money(d.alipayAmount) + '</div></div>';
    }
    var box = document.getElementById('hoBreakdown');
    if (!box) return;
    var byPay = d.byPay || [], byType = d.byType || [];
    var html = '<div class="ho-cols"><div><h4>按支付方式</h4>';
    if (!byPay.length) html += '<div class="empty-tip">暂无收款</div>';
    byPay.forEach(function (r) {
        html += '<div class="ho-row"><span>' + esc(r.name) + '</span><span>' + (r.count || 0) + ' 笔</span><b>' + money(r.amount) + '</b></div>';
    });
    html += '</div><div><h4>按业务类型</h4>';
    if (!byType.length) html += '<div class="empty-tip">暂无收款</div>';
    byType.forEach(function (r) {
        html += '<div class="ho-row"><span>' + esc(r.name) + '</span><span>' + (r.count || 0) + ' 笔</span><b>' + money(r.amount) + '</b></div>';
    });
    html += '</div></div>';
    html += '<div class="ho-payline"><span>现金 <b>' + money(d.cashAmount) + '</b></span><span>微信 <b>' + money(d.wechatAmount) + '</b></span>'
        + '<span>支付宝 <b>' + money(d.alipayAmount) + '</b></span><span>银行卡 <b>' + money(d.bankAmount) + '</b></span>'
        + '<span>储值余额 <b>' + money(d.balanceAmount) + '</b></span></div>';
    box.innerHTML = html;
}

function saveHandover() {
    var remark = (document.getElementById('handoverRemark') || {}).value || '';
    if (!confirm('确认交班并生成日结记录？交班后本班次统计将从当前时间重新开始。')) return;
    apiPost('api2/handover/save', { remark: remark }).then(function (res) {
        toast('交班成功，实收 ' + money(res.netAmount), 'success');
        var input = document.getElementById('handoverRemark');
        if (input) input.value = '';
        loadHandoverPreview();
    }).catch(showError);
}

function loadHandoverHistory() {
    return apiGet('api2/handover/list?limit=30').then(function (list) {
        var tbody = document.getElementById('hoHistoryBody');
        if (!tbody) return;
        list = list || [];
        if (!list.length) { tbody.innerHTML = '<tr><td colspan="8" class="empty-tip">暂无交班记录</td></tr>'; return; }
        var html = '';
        list.forEach(function (h) {
            html += '<tr><td>' + esc(h.endTime || h.createTime || '-') + '</td><td>' + esc(h.operator || '-') + '</td>'
                + '<td class="text-right">' + (Number(h.orderCount) || 0) + '</td>'
                + '<td class="text-right">' + money(h.totalAmount) + '</td>'
                + '<td class="text-right">' + money(h.refundAmount) + '</td>'
                + '<td class="text-right text-red text-bold">' + money(h.netAmount) + '</td>'
                + '<td class="text-right">' + money(h.cashAmount) + '</td>'
                + '<td>' + esc(h.remark || '-') + '</td></tr>';
        });
        tbody.innerHTML = html;
    }).catch(function () {
        var tbody = document.getElementById('hoHistoryBody');
        if (tbody) tbody.innerHTML = '<tr><td colspan="8" class="empty-tip">交班记录加载失败</td></tr>';
    });
}
