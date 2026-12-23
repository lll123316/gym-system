// ==================== 营收 / 订单 ====================
function loadRevenuePage(keepPage) {
    var input = document.getElementById('orderSearchInput');
    var keyword = input ? input.value.trim() : '';
    var url = 'api/orders?limit=100' + (keyword ? '&keyword=' + encodeURIComponent(keyword) : '');
    var tbody = document.getElementById('orderTableBody');
    if (!keepPage) pagerReset('orders');
    if (tbody) tbody.innerHTML = '<tr><td colspan="11" class="empty-tip">加载中...</td></tr>';
    clearPager('orderPager');
    loadRevenueStats();
    loadItemSales();
    return Promise.all([apiGet(url), fetchDashWithMetrics()]).then(function (results) {
        var orders = results[0] || [];
        var dash = results[1] || {};
        renderRevenueMetrics(orders, dash);
        renderOrderTable(orders);
    }).catch(function (err) {
        showError(err);
        if (tbody) tbody.innerHTML = '<tr><td colspan="11" class="empty-tip">订单加载失败</td></tr>';
        clearPager('orderPager');
    });
}

function renderRevenueMetrics(orders, dash) {
    var box = document.getElementById('revenueMetrics');
    if (!box) return;
    var total = 0;
    orders.forEach(function (o) { total += Number(o.totalAmount); });
    var avg = orders.length ? total / orders.length : 0;
    box.innerHTML =
        '<div class="stat-card green"><div class="label">今日营收</div><div class="num">' + money(dash.todayRevenue) + '</div></div>'
        + '<div class="stat-card blue"><div class="label">今日入场</div><div class="num">' + (dash.todayCheckIns || 0) + '</div></div>'
        + '<div class="stat-card orange"><div class="label">查询订单数</div><div class="num">' + orders.length + '</div></div>'
        + '<div class="stat-card red"><div class="label">平均客单价</div><div class="num">' + money(avg) + '</div></div>';
}

var lastOrderList = []; // 订单流水最近一次加载结果（添加教练/会籍弹窗使用）

function orderItemCount(summary) {
    var m = String(summary || '').match(/×/g);
    return m ? m.length : 0;
}

// 商品明细折叠 / 展开
function toggleOrderItems(btn) {
    var cell = btn.parentNode;
    var text = cell ? cell.querySelector('.order-items-text') : null;
    if (!text) return;
    var collapsed = text.classList.toggle('collapsed');
    btn.textContent = collapsed ? '展开' : '收起';
}

function renderOrderTable(orders) {
    var tbody = document.getElementById('orderTableBody');
    if (!tbody) return;
    orders = orders || [];
    lastOrderList = orders;
    renderPager('orderPager', 'orders', orders.length, function () {
        renderOrderTable(orders);
    });
    if (!orders.length) {
        tbody.innerHTML = '<tr><td colspan="11" class="empty-tip">暂无订单记录</td></tr>';
        return;
    }
    var pageRows = pagerSlice('orders', orders);
    var html = '';
    pageRows.forEach(function (o) {
        var summary = o.itemSummary || '';
        // 商品明细较多 / 较长时折叠为一行，可点击「展开 / 收起」切换
        var foldable = summary.length > 24 || orderItemCount(summary) >= 4;
        var itemsHtml = '<div class="order-items-text' + (foldable ? ' collapsed' : '') + '">' + esc(summary || '-') + '</div>';
        if (foldable) {
            itemsHtml += '<button type="button" class="order-items-toggle" onclick="event.stopPropagation();toggleOrderItems(this)">展开</button>';
        }
        var staffHtml = o.staffName
            ? '<span class="tag ' + (o.staffPosition === '教练' ? 'tag-warn' : 'tag-on') + '">'
                + esc(o.staffPosition) + ' ' + esc(o.staffName) + '</span>'
            : '<span class="text-gray">-</span>';
        var detailBtn = '<button class="btn btn-sm btn-default" onclick="event.stopPropagation();showOrderDetail(' + o.id + ',\''
            + esc(o.orderNo).replace(/'/g, "\\'") + '\',\'' + esc(o.status).replace(/'/g, "\\'") + '\')">明细</button>';
        var actions = detailBtn;
        if (o.orderType === '办卡') {
            actions += ' <button class="btn btn-sm btn-default" onclick="event.stopPropagation();openOrderStaffModal(' + o.id + ')">教练/会籍</button>';
        }
        html += '<tr style="cursor:pointer;" onclick="showOrderDetail(' + o.id + ',\'' + esc(o.orderNo).replace(/'/g, "\\'") + '\',\'' + esc(o.status).replace(/'/g, "\\'") + '\')">'
            + '<td>' + esc(o.orderNo) + '</td>'
            + '<td>' + esc(o.orderType) + '</td>'
            + '<td>' + esc(o.memberName || '-') + '</td>'
            + '<td class="order-items-cell">' + itemsHtml + '</td>'
            + '<td class="text-red text-bold">' + money(o.totalAmount) + '</td>'
            + '<td>' + esc(o.payMethod) + '</td>'
            + '<td>' + (o.status === '已退款' ? '<span class="tag tag-off">已退款</span>' : esc(o.status)) + '</td>'
            + '<td>' + esc(o.operator || '-') + '</td>'
            + '<td>' + staffHtml + '</td>'
            + '<td>' + esc(o.createTime || '-') + '</td>'
            + '<td>' + actions + '</td></tr>';
    });
    tbody.innerHTML = html;
}

// ==================== 办卡订单：添加教练 / 会籍 ====================
var orderStaffOrderId = 0;
var orderStaffAll = [];       // 员工排班中岗位为 教练 / 会籍 的员工（去重）
var orderStaffFiltered = [];  // 当前关键字筛选后的候选
var orderStaffPicked = null;  // 当前选中：{ name, position }

// 模糊匹配：仅按姓名、岗位过滤，候选数据本身已由服务端限定为教练 / 会籍
function orderStaffMatches(s, kw) {
    if (!kw) return true;
    var hay = ((s.name || '') + ' ' + (s.position || '')).toLowerCase();
    return hay.indexOf(kw) >= 0;
}

function openOrderStaffModal(orderId) {
    var order = null;
    lastOrderList.forEach(function (o) { if (o.id === orderId) order = o; });
    if (!order) { toast('未找到该订单，请刷新后重试', 'error'); return; }
    if (order.orderType !== '办卡') { toast('仅办卡订单可以添加教练或会籍', 'error'); return; }
    orderStaffOrderId = orderId;
    orderStaffPicked = order.staffName ? { name: order.staffName, position: order.staffPosition } : null;
    var meta = document.getElementById('orderStaffMeta');
    if (meta) {
        meta.innerHTML = '<div>🧾 订单号：<b>' + esc(order.orderNo) + '</b>'
            + '　💳 类型：<b>' + esc(order.orderType) + '</b>'
            + '　👤 会员：' + esc(order.memberName || '散客') + '</div>'
            + '<div>💰 金额：' + money(order.totalAmount) + '　📌 当前教练/会籍：'
            + (order.staffName ? '<b>' + esc(order.staffPosition + ' ' + order.staffName) + '</b>' : '未添加') + '</div>';
    }
    var search = document.getElementById('orderStaffSearch');
    if (search) search.value = '';
    var box = document.getElementById('orderStaffList');
    if (box) box.innerHTML = '<div class="empty-tip">员工加载中...</div>';
    openModal('orderStaffModal');
    apiGet('api/orders/staffs').then(function (list) {
        orderStaffAll = list || [];
        renderOrderStaffCandidates();
    }).catch(function (err) {
        showError(err);
        if (box) box.innerHTML = '<div class="empty-tip">员工列表加载失败</div>';
    });
}

function renderOrderStaffCandidates() {
    var box = document.getElementById('orderStaffList');
    if (!box) return;
    var search = document.getElementById('orderStaffSearch');
    var kw = search ? search.value.trim().toLowerCase() : '';
    orderStaffFiltered = orderStaffAll.filter(function (s) { return (s.name || '').trim() && orderStaffMatches(s, kw); });
    // 输入内容变化后不再匹配已选员工时，取消选中
    if (orderStaffPicked) {
        var still = false;
        orderStaffFiltered.forEach(function (s) {
            if (s.name === orderStaffPicked.name && s.position === orderStaffPicked.position) still = true;
        });
        if (!still) orderStaffPicked = null;
    }
    var html = '';
    orderStaffFiltered.forEach(function (s, i) {
        var picked = orderStaffPicked && orderStaffPicked.name === s.name && orderStaffPicked.position === s.position;
        var tagClass = s.position === '教练' ? 'tag-warn' : 'tag-on';
        html += '<div class="pick-item' + (picked ? ' selected' : '') + '" onclick="pickOrderStaff(' + i + ')">'
            + '<span class="tag ' + tagClass + '">' + esc(s.position) + '</span>'
            + '<span class="pick-name">' + esc(s.name) + '</span>'
            + '<span class="pick-sub">员工排班 · ' + esc(s.position) + '</span>'
            + (picked ? '<span class="tag tag-on">已选</span>' : '')
            + '</div>';
    });
    if (!html) {
        html = '<div class="empty-tip">' + (kw ? '没有匹配的教练或会籍' : '员工排班中暂无教练或会籍') + '</div>';
    }
    box.innerHTML = html;
    updateOrderStaffHint();
}

function pickOrderStaff(index) {
    var s = orderStaffFiltered[index];
    if (!s) return;
    orderStaffPicked = { name: s.name, position: s.position };
    renderOrderStaffCandidates();
}

function updateOrderStaffHint() {
    var hint = document.getElementById('orderStaffHint');
    if (!hint) return;
    if (orderStaffPicked) {
        hint.innerHTML = '已选择：<b>' + esc(orderStaffPicked.position) + ' ' + esc(orderStaffPicked.name) + '</b>';
    } else {
        hint.textContent = '';
    }
}

function saveOrderStaff() {
    if (!orderStaffOrderId) { toast('未找到目标订单，请刷新后重试', 'error'); return; }
    if (!orderStaffPicked) { toast('请选择教练或会籍', 'error'); return; }
    var picked = orderStaffPicked;
    apiPost('api/orders/staff', {
        orderId: orderStaffOrderId,
        staffName: picked.name,
        staffPosition: picked.position
    }).then(function (res) {
        if (!res.success) { toast(res.error || '保存失败', 'error'); return; }
        toast('已添加' + picked.position + '：' + picked.name, 'success');
        closeModal('orderStaffModal');
        loadRevenuePage(true);
    }).catch(showError);
}

// ==================== 营收统计（日统计 / 月统计） ====================
var revenueStatPeriod = 'day';
var revenueStatDays = [];
var revenueStatsSeq = 0;

function ensureRevenueStatDefaults() {
    var dateInput = document.getElementById('revenueStatDate');
    if (dateInput && !dateInput.value) dateInput.value = todayStr();
    var monthInput = document.getElementById('revenueStatMonth');
    if (monthInput && !monthInput.value) monthInput.value = todayStr().substring(0, 7);
}

function switchRevenueStatPeriod(period) {
    revenueStatPeriod = period === 'month' ? 'month' : 'day';
    var dayTab = document.getElementById('statTabDay');
    var monthTab = document.getElementById('statTabMonth');
    if (dayTab) {
        if (revenueStatPeriod === 'day') dayTab.classList.add('active');
        else dayTab.classList.remove('active');
    }
    if (monthTab) {
        if (revenueStatPeriod === 'month') monthTab.classList.add('active');
        else monthTab.classList.remove('active');
    }
    var dateInput = document.getElementById('revenueStatDate');
    var monthInput = document.getElementById('revenueStatMonth');
    if (dateInput) dateInput.style.display = revenueStatPeriod === 'day' ? '' : 'none';
    if (monthInput) monthInput.style.display = revenueStatPeriod === 'month' ? '' : 'none';
    loadRevenueStats();
}

function loadRevenueStats() {
    ensureRevenueStatDefaults();
    var body = document.getElementById('revenueStatsBody');
    if (!body) return Promise.resolve();
    var period = revenueStatPeriod;
    var url = 'api/orders/stats?period=' + period;
    if (period === 'month') {
        var monthInput = document.getElementById('revenueStatMonth');
        if (monthInput && monthInput.value) url += '&month=' + encodeURIComponent(monthInput.value);
    } else {
        var dateInput = document.getElementById('revenueStatDate');
        if (dateInput && dateInput.value) url += '&date=' + encodeURIComponent(dateInput.value);
    }
    var seq = ++revenueStatsSeq;
    body.innerHTML = '<div class="empty-tip">统计加载中...</div>';
    return apiGet(url).then(function (stats) {
        if (seq !== revenueStatsSeq) return;
        renderRevenueStats(stats || {});
    }).catch(function (err) {
        if (seq !== revenueStatsSeq) return;
        showError(err);
        body.innerHTML = '<div class="empty-tip">统计加载失败</div>';
    });
}

function renderRevenueStats(stats) {
    var body = document.getElementById('revenueStatsBody');
    if (!body) return;
    var isMonth = stats.period === 'month';
    var total = Number(stats.totalRevenue) || 0;
    var orderCount = Number(stats.orderCount) || 0;
    revenueStatDays = stats.days || [];
    var html = '<div class="stat-cards revenue-summary">'
        + '<div class="stat-card green"><div class="label">' + (isMonth ? '本月营收' : '当日营收')
        + '（' + esc(stats.label) + '）</div><div class="num">' + money(total) + '</div></div>'
        + '<div class="stat-card blue"><div class="label">' + (isMonth ? '本月订单数' : '当日订单数')
        + '</div><div class="num">' + orderCount + '</div></div>'
        + '<div class="stat-card orange"><div class="label">平均客单价</div><div class="num">'
        + money(stats.avgAmount) + '</div></div>'
        + '</div>';
    if (!orderCount) {
        html += '<div class="empty-tip">' + (isMonth ? '该月份' : '该日期') + '暂无已支付订单</div>';
        body.innerHTML = html;
        return;
    }
    if (isMonth) {
        html += '<div class="stat-block"><div class="stat-sub-title">每日明细<span class="sub">点击行查看当日统计</span></div>'
            + renderRevenueStatTable(revenueStatDays, '日期', total, true) + '</div>';
    }
    html += '<div class="revenue-breakdown">'
        + '<div class="stat-block"><div class="stat-sub-title">按订单类型</div>'
        + renderRevenueStatTable(stats.byType || [], '订单类型', total, false) + '</div>'
        + '<div class="stat-block"><div class="stat-sub-title">按支付方式</div>'
        + renderRevenueStatTable(stats.byPayMethod || [], '支付方式', total, false) + '</div>'
        + '</div>';
    body.innerHTML = html;
}

function renderRevenueStatTable(list, colTitle, total, dayRows) {
    if (!list || !list.length) return '<div class="empty-tip">暂无数据</div>';
    var html = '<div class="table-wrap"><table class="data-table"><thead><tr>'
        + '<th>' + colTitle + '</th><th class="text-right">订单数</th><th class="text-right">营收金额</th><th class="text-right">占比</th>'
        + (dayRows ? '<th class="text-right">操作</th>' : '')
        + '</tr></thead><tbody>';
    list.forEach(function (item, idx) {
        var amount = Number(item.totalAmount) || 0;
        var pct = total > 0 ? (amount / total * 100).toFixed(1) + '%' : '0%';
        html += '<tr' + (dayRows ? ' style="cursor:pointer;" onclick="showRevenueDayStat(' + idx + ')"' : '') + '>'
            + '<td>' + esc(item.label) + '</td>'
            + '<td class="text-right">' + (Number(item.orderCount) || 0) + '</td>'
            + '<td class="text-right text-red text-bold">' + money(amount) + '</td>'
            + '<td class="text-right">' + pct + '</td>'
            + (dayRows ? '<td class="text-right"><button type="button" class="btn btn-sm btn-default" onclick="event.stopPropagation();showRevenueDayStat(' + idx + ')">查看</button></td>' : '')
            + '</tr>';
    });
    html += '</tbody></table></div>';
    return html;
}

function showRevenueDayStat(index) {
    var day = revenueStatDays[index];
    if (!day || !day.label) return;
    var dateInput = document.getElementById('revenueStatDate');
    if (dateInput) dateInput.value = day.label;
    switchRevenueStatPeriod('day');
}

var currentOrderId = 0;
var currentOrderStatus = '';

function showOrderDetail(orderId, orderNo, status) {
    currentOrderId = orderId;
    currentOrderStatus = status || '';
    document.getElementById('orderDetailTitle').textContent = '订单明细 · ' + (orderNo || orderId);
    document.getElementById('orderDetailContent').innerHTML = '<div class="empty-tip">加载中...</div>';
    // 仅已支付订单且店长可显示退款按钮
    var refundBtn = document.getElementById('orderRefundBtn');
    if (refundBtn) refundBtn.style.display = (currentOrderStatus === '已支付' && window.CURRENT_ROLE === 'admin') ? '' : 'none';
    openModal('orderDetailModal');
    apiGet('api/orders/items?orderId=' + orderId).then(function (items) {
        var box = document.getElementById('orderDetailContent');
        if (!items.length) {
            box.innerHTML = '<div class="empty-tip">该订单暂无明细</div>';
            return;
        }
        var html = '<table class="data-table"><thead><tr><th>项目</th><th>类型</th><th>单价</th><th>数量</th><th>小计</th></tr></thead><tbody>';
        var total = 0;
        items.forEach(function (item) {
            total += Number(item.subtotal);
            html += '<tr><td>' + esc(item.itemName) + '</td><td>' + esc(item.itemType) + '</td>'
                + '<td>' + money(item.price) + '</td><td>' + item.qty + '</td>'
                + '<td>' + money(item.subtotal) + '</td></tr>';
        });
        html += '</tbody></table><div style="text-align:right;margin-top:10px;font-size:15px;">合计：'
            + '<span class="text-red text-bold">' + money(total) + '</span></div>';
        box.innerHTML = html;
    }).catch(function (err) {
        showError(err);
        document.getElementById('orderDetailContent').innerHTML = '<div class="empty-tip">明细加载失败</div>';
    });
}

function refundOrder() {
    if (!currentOrderId) return;
    var reason = prompt('请填写退款原因（必填）：', '');
    if (reason === null) return;
    reason = reason.trim();
    if (!reason) { toast('请填写退款原因', 'error'); return; }
    if (!confirm('确认对该订单退款？退款后订单状态将变为「已退款」，且不可恢复。')) return;
    apiPost('api2/orders/refund', { orderId: currentOrderId, reason: reason }).then(function (res) {
        if (res.success) {
            toast('退款成功' + (res.refundAmount !== undefined ? '，退款 ' + money(res.refundAmount) : ''), 'success');
            closeModal('orderDetailModal');
            loadRevenuePage(true);
            if (currentPage === 'overview' && typeof loadOverview === 'function') loadOverview();
            if (typeof loadDashboard === 'function') loadDashboard(true);
        }
    }).catch(showError);
}

// ==================== 商品 / 套餐（单品）销售统计 ====================
var itemSalesOptions = [];
var itemSalesSeq = 0;
var lastItemSalesData = null;

function ensureItemSalesDefaults() {
    var dateInput = document.getElementById('itemSalesDate');
    if (dateInput && !dateInput.value) dateInput.value = todayStr();
    var monthInput = document.getElementById('itemSalesMonth');
    if (monthInput && !monthInput.value) monthInput.value = todayStr().substring(0, 7);
}

function itemSalesGroupName(itemType) {
    if (itemType === '商品') return '商品';
    if (itemType === '门票') return '门票';
    return '套餐'; // 会员卡 / 课程 明细均来自卡套餐
}

function itemSalesSelection() {
    var select = document.getElementById('itemSalesSelect');
    if (!select || !select.value) return null;
    return itemSalesOptions[Number(select.value)] || null;
}

function itemSalesOptionIndex(itemType, itemName) {
    for (var i = 0; i < itemSalesOptions.length; i++) {
        if (itemSalesOptions[i].itemType === itemType && itemSalesOptions[i].itemName === itemName) return i;
    }
    return -1;
}

function renderItemSalesOptions(options, selected) {
    var select = document.getElementById('itemSalesSelect');
    if (!select) return;
    itemSalesOptions = options || [];
    var groupOrder = ['商品', '套餐', '门票'];
    var buckets = {};
    itemSalesOptions.forEach(function (item, idx) {
        var group = itemSalesGroupName(item.itemType);
        if (groupOrder.indexOf(group) < 0) groupOrder.push(group);
        if (!buckets[group]) buckets[group] = [];
        buckets[group].push({ idx: idx, item: item });
    });
    var html = '<option value="">全部商品与套餐</option>';
    var selectedIdx = '';
    groupOrder.forEach(function (group) {
        var rows = buckets[group];
        if (!rows || !rows.length) return;
        html += '<optgroup label="' + esc(group) + '">';
        rows.forEach(function (entry) {
            if (selected && entry.item.itemType === selected.itemType
                && entry.item.itemName === selected.itemName) {
                selectedIdx = String(entry.idx);
            }
            html += '<option value="' + entry.idx + '">' + esc(entry.item.itemName) + '</option>';
        });
        html += '</optgroup>';
    });
    select.innerHTML = html;
    select.value = selectedIdx;
    if (select.value !== selectedIdx) select.value = '';
}

function loadItemSales() {
    ensureItemSalesDefaults();
    var body = document.getElementById('itemSalesBody');
    if (!body) return Promise.resolve();
    pagerReset('itemSales');
    var selected = itemSalesSelection();
    var dateInput = document.getElementById('itemSalesDate');
    var monthInput = document.getElementById('itemSalesMonth');
    var url = 'api/orders/item-sales?date=' + encodeURIComponent(dateInput ? dateInput.value : '')
        + '&month=' + encodeURIComponent(monthInput ? monthInput.value : '');
    if (selected) {
        url += '&itemType=' + encodeURIComponent(selected.itemType)
            + '&itemName=' + encodeURIComponent(selected.itemName);
    }
    var seq = ++itemSalesSeq;
    body.innerHTML = '<div class="empty-tip">统计加载中...</div>';
    return apiGet(url).then(function (data) {
        if (seq !== itemSalesSeq) return;
        data = data || {};
        renderItemSalesOptions(data.options || [], selected);
        renderItemSales(data);
    }).catch(function (err) {
        if (seq !== itemSalesSeq) return;
        showError(err);
        body.innerHTML = '<div class="empty-tip">单品销售统计加载失败</div>';
    });
}


function renderItemSales(data) {
    var body = document.getElementById('itemSalesBody');
    if (!body) return;
    lastItemSalesData = data;
    var items = data.items || [];
    var days = data.days || [];
    var itemType = data.itemType || '';
    var itemName = data.itemName || '';
    var single = !!itemName;
    var dayQty = 0, dayAmount = 0, monthQty = 0, monthAmount = 0;
    items.forEach(function (it) {
        dayQty += Number(it.dayQty) || 0;
        dayAmount += Number(it.dayAmount) || 0;
        monthQty += Number(it.monthQty) || 0;
        monthAmount += Number(it.monthAmount) || 0;
    });
    var html = '<div class="stat-cards revenue-summary">'
        + '<div class="stat-card green"><div class="label">当日销量（' + esc(data.date) + '）</div><div class="num">'
        + dayQty + '</div></div>'
        + '<div class="stat-card orange"><div class="label">当日销售额</div><div class="num">'
        + money(dayAmount) + '</div></div>'
        + '<div class="stat-card blue"><div class="label">当月销量（' + esc(data.month) + '）</div><div class="num">'
        + monthQty + '</div></div>'
        + '<div class="stat-card red"><div class="label">当月销售额</div><div class="num">'
        + money(monthAmount) + '</div></div>'
        + '</div>';
    html += '<div class="stat-block"><div class="stat-sub-title">'
        + (single ? esc(itemName) + ' <span class="sub">已单独筛选（' + esc(itemType) + '），可在上方下拉切回全部</span>'
                  : '全部商品与套餐 <span class="sub">点击行可单独查看该单品的销售情况</span>')
        + '</div>';
    if (!items.length) {
        html += '<div class="empty-tip">' + esc(data.date) + ' 与 ' + esc(data.month) + ' 内'
            + (single ? '「' + esc(itemName) + '」' : '') + '暂无销售记录</div>';
    } else {
        html += renderItemSalesTable(items, single, dayQty, dayAmount, monthQty, monthAmount);
        if (!single) html += '<div class="pager" id="itemSalesPager"></div>';
    }
    html += '</div>';
    if (single) {
        html += '<div class="stat-block" style="margin-top:12px;"><div class="stat-sub-title">每日销售明细（'
            + esc(data.month) + '）<span class="sub">点击行查看该日销量与销售额</span></div>';
        html += days.length ? renderItemSalesDayTable(days) : '<div class="empty-tip">该月份暂无销售记录</div>';
        html += '</div>';
    }
    body.innerHTML = html;
    if (!single && items.length) {
        renderPager('itemSalesPager', 'itemSales', items.length, function () {
            renderItemSales(lastItemSalesData);
        });
    }
}

function renderItemSalesTable(items, single, dayQty, dayAmount, monthQty, monthAmount) {
    var pageRows = single ? items : pagerSlice('itemSales', items);
    var html = '<div class="table-wrap"><table class="data-table"><thead><tr>'
        + '<th>单品</th><th>类型</th><th class="text-right">当日销量</th><th class="text-right">当日销售额</th>'
        + '<th class="text-right">当月销量</th><th class="text-right">当月销售额</th></tr></thead><tbody>';
    pageRows.forEach(function (it) {
        var optIdx = itemSalesOptionIndex(it.itemType, it.itemName);
        var clickable = !single && optIdx >= 0;
        html += '<tr' + (clickable ? ' style="cursor:pointer;" onclick="selectItemSales(' + optIdx + ')"' : '') + '>'
            + '<td>' + esc(it.itemName) + '</td>'
            + '<td>' + esc(it.itemType) + '</td>'
            + '<td class="text-right">' + (Number(it.dayQty) || 0) + '</td>'
            + '<td class="text-right">' + money(it.dayAmount) + '</td>'
            + '<td class="text-right text-bold">' + (Number(it.monthQty) || 0) + '</td>'
            + '<td class="text-right text-red text-bold">' + money(it.monthAmount) + '</td></tr>';
    });
    html += '</tbody>';
    if (!single) {
        html += '<tfoot><tr><td class="text-bold">合计（全部 ' + items.length + ' 项）</td><td>-</td>'
            + '<td class="text-right text-bold">' + dayQty + '</td>'
            + '<td class="text-right text-bold">' + money(dayAmount) + '</td>'
            + '<td class="text-right text-bold">' + monthQty + '</td>'
            + '<td class="text-right text-red text-bold">' + money(monthAmount) + '</td></tr></tfoot>';
    }
    html += '</table></div>';
    return html;
}


function renderItemSalesDayTable(days) {
    var html = '<div class="table-wrap"><table class="data-table"><thead><tr>'
        + '<th>日期</th><th class="text-right">销量</th><th class="text-right">销售额</th><th class="text-right">操作</th>'
        + '</tr></thead><tbody>';
    days.forEach(function (day) {
        html += '<tr style="cursor:pointer;" onclick="selectItemSalesDay(\'' + esc(day.label) + '\')">'
            + '<td>' + esc(day.label) + '</td>'
            + '<td class="text-right">' + (Number(day.qty) || 0) + '</td>'
            + '<td class="text-right text-red text-bold">' + money(day.totalAmount) + '</td>'
            + '<td class="text-right"><button type="button" class="btn btn-sm btn-default" onclick="event.stopPropagation();selectItemSalesDay(\''
            + esc(day.label) + '\')">查看当日</button></td></tr>';
    });
    html += '</tbody></table></div>';
    return html;
}

function selectItemSales(optionIndex) {
    var select = document.getElementById('itemSalesSelect');
    if (!select || optionIndex < 0) return;
    select.value = String(optionIndex);
    loadItemSales();
}

function selectItemSalesDay(dateStr) {
    var dateInput = document.getElementById('itemSalesDate');
    if (dateInput) dateInput.value = dateStr;
    loadItemSales();
}

