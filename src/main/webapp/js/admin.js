// ==================== 后台运营管理：库存 / 优惠券 / 账号 / 员工 / 操作日志 ====================
var adminStockList = [];
var adminUsersCache = [];
var adminStaffCache = [];
var adminCouponsCache = [];
var adminCurrentTab = 'stock';

function switchAdminTab(key) {
    adminCurrentTab = key;
    var btns = document.querySelectorAll('#adminTabs .chip-btn');
    for (var i = 0; i < btns.length; i++) {
        btns[i].classList.toggle('active', btns[i].getAttribute('data-admin-tab') === key);
    }
    var panels = document.querySelectorAll('.admin-tab-panel');
    for (var j = 0; j < panels.length; j++) panels[j].style.display = 'none';
    var box = document.getElementById('adminTab-' + key);
    if (box) box.style.display = 'block';
    if (key === 'stock') loadAdminStock();
    else if (key === 'coupon') loadAdminCoupons();
    else if (key === 'user') loadAdminUsers();
    else if (key === 'log') loadAdminLogs();
}

function loadAdminOps() {
    switchAdminTab(adminCurrentTab || 'stock');
}

// ==================== 库存 ====================
function loadAdminStock() {
    var tbody = document.getElementById('adminStockBody');
    if (tbody) tbody.innerHTML = '<tr><td colspan="8" class="empty-tip">加载中...</td></tr>';
    return apiGet('api2/products?all=1').then(function (list) {
        adminStockList = list || [];
        renderAdminStock();
    }).catch(function (err) {
        showError(err);
        if (tbody) tbody.innerHTML = '<tr><td colspan="8" class="empty-tip">库存加载失败</td></tr>';
    });
}

function renderAdminStock() {
    var tbody = document.getElementById('adminStockBody');
    if (!tbody) return;
    if (!adminStockList.length) { tbody.innerHTML = '<tr><td colspan="8" class="empty-tip">暂无商品</td></tr>'; return; }
    var html = '';
    adminStockList.forEach(function (p) {
        var stock = Number(p.stock) || 0, warn = Number(p.stockWarn) || 0;
        var low = stock <= warn;
        var active = Number(p.status) === 1;
        html += '<tr>'
            + '<td><b>' + esc(p.name) + '</b></td>'
            + '<td>' + esc(p.category || '-') + '</td>'
            + '<td class="text-right">' + money(p.price) + '</td>'
            + '<td class="text-right">' + money(p.costPrice) + '</td>'
            + '<td class="text-right ' + (low ? 'text-red text-bold' : '') + '">' + stock + ' ' + esc(p.unit || '') + (low ? ' ⚠' : '') + '</td>'
            + '<td class="text-right">' + warn + '</td>'
            + '<td>' + (active ? '<span class="tag tag-on">在售</span>' : '<span class="tag tag-gray">已下架</span>') + '</td>'
            + '<td><div class="row-actions">'
            + '<button class="btn btn-sm btn-success" onclick="openStockAdjust(' + p.id + ')">调整</button>'
            + '<button class="btn btn-sm btn-default" onclick="openStockRecords(' + p.id + ',\'' + esc(p.name).replace(/'/g, '') + '\')">流水</button>'
            + '</div></td></tr>';
    });
    tbody.innerHTML = html;
}

function openStockAdjust(productId) {
    var prod = null;
    adminStockList.forEach(function (p) { if (Number(p.id) === Number(productId)) prod = p; });
    if (!prod) { toast('商品不存在', 'error'); return; }
    document.getElementById('stockProductId').value = productId;
    document.getElementById('stockAdjustTitle').textContent = '库存调整 · ' + prod.name;
    document.getElementById('stockAdjustInfo').innerHTML = '当前库存：<b>' + (Number(prod.stock) || 0) + ' ' + esc(prod.unit || '') + '</b>'
        + ' · 预警值 ' + (Number(prod.stockWarn) || 0);
    document.getElementById('stockAdjustType').value = '入库';
    document.getElementById('stockAdjustQty').value = '';
    document.getElementById('stockAdjustRemark').value = '';
    onStockAdjustTypeChange();
    openModal('stockAdjustModal');
    setTimeout(function () { document.getElementById('stockAdjustQty').focus(); }, 30);
}

function onStockAdjustTypeChange() {
    var type = document.getElementById('stockAdjustType').value;
    var label = document.getElementById('stockAdjustQtyLabel');
    if (label) label.innerHTML = (type === '盘点' ? '盘点后库存' : '数量') + ' <em>*</em>';
}

function submitStockAdjust() {
    var productId = Number(document.getElementById('stockProductId').value) || 0;
    var qty = Number(document.getElementById('stockAdjustQty').value);
    if (!(qty >= 0) || document.getElementById('stockAdjustQty').value === '') { toast('请填写正确的数量', 'error'); return; }
    apiPost('api2/stock/adjust', {
        productId: productId,
        type: document.getElementById('stockAdjustType').value,
        qty: Math.floor(qty),
        remark: document.getElementById('stockAdjustRemark').value.trim()
    }).then(function (res) {
        toast('库存已更新为 ' + res.stock, 'success');
        closeModal('stockAdjustModal');
        loadAdminStock();
    }).catch(showError);
}

function openStockRecords(productId, name) {
    var title = document.getElementById('stockRecordsTitle');
    var tbody = document.getElementById('stockRecordsBody');
    if (title) title.textContent = '库存流水 · ' + (name || '');
    if (tbody) tbody.innerHTML = '<tr><td colspan="7" class="empty-tip">加载中...</td></tr>';
    openModal('stockRecordsModal');
    apiGet('api2/stock/records?productId=' + (productId || 0) + '&limit=100').then(function (list) {
        list = list || [];
        if (!tbody) return;
        if (!list.length) { tbody.innerHTML = '<tr><td colspan="7" class="empty-tip">暂无库存流水</td></tr>'; return; }
        var html = '';
        list.forEach(function (r) {
            var ch = Number(r.changeQty) || 0;
            html += '<tr><td>' + esc(r.createTime || '-') + '</td><td>' + esc(r.productName || '-') + '</td>'
                + '<td>' + esc(r.type || '-') + '</td>'
                + '<td class="' + (ch > 0 ? 'text-green' : (ch < 0 ? 'text-red' : '')) + '">' + (ch > 0 ? '+' : '') + ch + '</td>'
                + '<td>' + esc(r.stockAfter) + '</td><td>' + esc(r.operator || '-') + '</td><td>' + esc(r.remark || '-') + '</td></tr>';
        });
        tbody.innerHTML = html;
    }).catch(function (err) {
        showError(err);
        if (tbody) tbody.innerHTML = '<tr><td colspan="7" class="empty-tip">流水加载失败</td></tr>';
    });
}

// ==================== 优惠券 ====================
function loadAdminCoupons() {
    var tbody = document.getElementById('adminCouponBody');
    if (tbody) tbody.innerHTML = '<tr><td colspan="8" class="empty-tip">加载中...</td></tr>';
    return apiGet('api2/coupons').then(function (list) {
        adminCouponsCache = list || [];
        renderAdminCoupons();
    }).catch(function (err) {
        showError(err);
        if (tbody) tbody.innerHTML = '<tr><td colspan="8" class="empty-tip">优惠券加载失败</td></tr>';
    });
}

function renderAdminCoupons() {
    var tbody = document.getElementById('adminCouponBody');
    if (!tbody) return;
    if (!adminCouponsCache.length) { tbody.innerHTML = '<tr><td colspan="8" class="empty-tip">暂无优惠券</td></tr>'; return; }
    var html = '';
    adminCouponsCache.forEach(function (c) {
        var active = Number(c.status) === 1;
        var stateCls = c.state === '启用中' ? 'tag-on' : (c.state === '已停用' ? 'tag-gray' : 'tag-off');
        html += '<tr>'
            + '<td><b>' + esc(c.code) + '</b></td>'
            + '<td>' + esc(c.name || '-') + '</td>'
            + '<td>' + esc(c.typeLabel || '-') + '</td>'
            + '<td class="text-right">' + money(c.minAmount) + '</td>'
            + '<td class="text-right">' + (Number(c.usedQty) || 0) + ' / ' + (Number(c.totalQty) || 0) + '</td>'
            + '<td>' + esc(c.validFrom || '不限') + ' ~ ' + esc(c.validTo || '不限') + '</td>'
            + '<td><span class="tag ' + stateCls + '">' + esc(c.state || '-') + '</span></td>'
            + '<td><div class="row-actions">'
            + '<button class="btn btn-sm btn-default" onclick="openCouponForm(' + c.id + ')">编辑</button>'
            + '<button class="btn btn-sm ' + (active ? 'btn-danger' : 'btn-success') + '" onclick="toggleCoupon(' + c.id + ',' + (active ? 0 : 1) + ')">' + (active ? '停用' : '启用') + '</button>'
            + '</div></td></tr>';
    });
    tbody.innerHTML = html;
}

function openCouponForm(id) {
    var c = null;
    if (id) {
        adminCouponsCache.forEach(function (x) { if (Number(x.id) === Number(id)) c = x; });
        if (!c) { toast('优惠券不存在', 'error'); return; }
    }
    document.getElementById('couponModalTitle').textContent = c ? '编辑优惠券' : '新增优惠券';
    document.getElementById('couponId').value = c ? c.id : '0';
    document.getElementById('couponCode').value = c ? (c.code || '') : '';
    document.getElementById('couponName').value = c ? (c.name || '') : '';
    document.getElementById('couponType').value = c ? (c.type || '满减') : '满减';
    document.getElementById('couponValue').value = c ? c.value : '';
    document.getElementById('couponMin').value = c ? c.minAmount : 0;
    document.getElementById('couponQty').value = c ? c.totalQty : 100;
    document.getElementById('couponValidFrom').value = c ? (c.validFrom || '') : '';
    document.getElementById('couponValidTo').value = c ? (c.validTo || '') : '';
    onCouponTypeChange();
    openModal('couponModal');
}

function onCouponTypeChange() {
    var type = document.getElementById('couponType').value;
    var label = document.getElementById('couponValueLabel');
    var input = document.getElementById('couponValue');
    if (label) label.innerHTML = (type === '折扣' ? '折扣（如 8.8 表示 8.8 折）' : '减免金额（元）') + ' <em>*</em>';
    if (input) input.placeholder = type === '折扣' ? '8.8' : '5.00';
}

function saveCoupon() {
    var id = Number(document.getElementById('couponId').value) || 0;
    var code = document.getElementById('couponCode').value.trim();
    if (!code) { toast('请填写券码', 'error'); return; }
    var params = {
        id: id,
        code: code,
        name: document.getElementById('couponName').value.trim(),
        type: document.getElementById('couponType').value,
        value: document.getElementById('couponValue').value,
        minAmount: document.getElementById('couponMin').value || 0,
        totalQty: document.getElementById('couponQty').value || 100,
        validFrom: document.getElementById('couponValidFrom').value,
        validTo: document.getElementById('couponValidTo').value,
        status: 1
    };
    apiPost('api2/coupon/save', params).then(function () {
        toast(id > 0 ? '优惠券已更新' : '优惠券已创建', 'success');
        closeModal('couponModal');
        loadAdminCoupons();
    }).catch(showError);
}

function toggleCoupon(id, status) {
    apiPost('api2/coupon/status', { id: id, status: status }).then(function () {
        toast(status === 1 ? '已启用' : '已停用', 'success');
        loadAdminCoupons();
    }).catch(showError);
}

// ==================== 员工账号 ====================
function loadAdminUsers() {
    var tbody = document.getElementById('adminUserBody');
    if (tbody) tbody.innerHTML = '<tr><td colspan="7" class="empty-tip">加载中...</td></tr>';
    return apiGet('api2/users').then(function (list) {
        adminUsersCache = list || [];
        renderAdminUsers();
    }).catch(function (err) {
        showError(err);
        if (tbody) tbody.innerHTML = '<tr><td colspan="7" class="empty-tip">账号加载失败</td></tr>';
    });
}

function roleTag(role) {
    if (role === 'admin') return '<span class="tag tag-off">店长</span>';
    if (role === 'coach') return '<span class="tag tag-warn">教练</span>';
    if (role === 'consultant') return '<span class="tag tag-on">会籍</span>';
    return '<span class="tag tag-gray">前台</span>';
}

function renderAdminUsers() {
    var tbody = document.getElementById('adminUserBody');
    if (!tbody) return;
    if (!adminUsersCache.length) { tbody.innerHTML = '<tr><td colspan="7" class="empty-tip">暂无账号</td></tr>'; return; }
    var html = '';
    adminUsersCache.forEach(function (u) {
        var active = Number(u.status) === 1;
        var staff = u.staffName ? (esc(u.staffName) + ' <span class="sub-text">' + esc(u.staffPosition || '') + '</span>') : '<span class="text-gray">-</span>';
        html += '<tr>'
            + '<td><b>' + esc(u.username) + '</b></td>'
            + '<td>' + esc(u.realName || '-') + '</td>'
            + '<td>' + roleTag(u.role) + '</td>'
            + '<td>' + staff + '</td>'
            + '<td>' + (active ? '<span class="tag tag-on">启用</span>' : '<span class="tag tag-off">停用</span>') + '</td>'
            + '<td>' + esc(u.createTime || '-') + '</td>'
            + '<td><div class="row-actions">'
            + '<button class="btn btn-sm btn-default" onclick="openUserForm(' + u.id + ')">编辑</button>'
            + '<button class="btn btn-sm btn-default" onclick="resetUserPassword(' + u.id + ',\'' + esc(u.username) + '\')">重置密码</button>'
            + '<button class="btn btn-sm ' + (active ? 'btn-danger' : 'btn-success') + '" onclick="toggleUser(' + u.id + ',' + (active ? 0 : 1) + ')">' + (active ? '停用' : '启用') + '</button>'
            + '</div></td></tr>';
    });
    tbody.innerHTML = html;
}

function openUserForm(id) {
    var u = null;
    if (id) {
        adminUsersCache.forEach(function (x) { if (Number(x.id) === Number(id)) u = x; });
        if (!u) { toast('账号不存在', 'error'); return; }
    }
    document.getElementById('userModalTitle').textContent = u ? '编辑账号 · ' + u.username : '新增账号';
    document.getElementById('userId').value = u ? u.id : '0';
    document.getElementById('userUsername').value = u ? (u.username || '') : '';
    document.getElementById('userRealName').value = u ? (u.realName || '') : '';
    document.getElementById('userRole').value = u ? (u.role || 'staff') : 'staff';
    document.getElementById('userPassword').value = '';
    document.getElementById('userPasswordLabel').innerHTML = u ? '重置密码（留空不改）' : '初始密码';
    document.getElementById('userPassword').placeholder = u ? '留空不修改' : '留空默认 123456';
    document.getElementById('userStatus').value = u ? String(Number(u.status) || 0) : '1';
    var staffSel = document.getElementById('userStaffId');
    staffSel.innerHTML = '<option value="0">不关联</option>';
    openModal('userModal');
    apiGet('api2/staffs').then(function (list) {
        adminStaffCache = list || [];
        var html = '<option value="0">不关联</option>';
        adminStaffCache.forEach(function (s) {
            var active = Number(s.status) !== 0;
            if (!active) return;
            html += '<option value="' + s.id + '">' + esc(s.name) + '（' + esc(s.position) + '）</option>';
        });
        staffSel.innerHTML = html;
        staffSel.value = u && u.staffId ? String(u.staffId) : '0';
    }).catch(function () { });
    setTimeout(function () { document.getElementById('userUsername').focus(); }, 30);
}

function saveUser() {
    var id = Number(document.getElementById('userId').value) || 0;
    var username = document.getElementById('userUsername').value.trim();
    if (!username) { toast('请填写登录账号', 'error'); return; }
    var pwd = document.getElementById('userPassword').value;
    if (pwd && pwd.length < 6) { toast('密码至少 6 位', 'error'); return; }
    if (!id && pwd && pwd.length < 6) return;
    apiPost('api2/user/save', {
        id: id,
        username: username,
        realName: document.getElementById('userRealName').value.trim(),
        role: document.getElementById('userRole').value,
        staffId: document.getElementById('userStaffId').value,
        password: pwd,
        status: document.getElementById('userStatus').value
    }).then(function () {
        toast(id > 0 ? '账号已更新' : '账号已创建', 'success');
        closeModal('userModal');
        loadAdminUsers();
    }).catch(showError);
}

function toggleUser(id, status) {
    apiPost('api2/user/status', { id: id, status: status }).then(function () {
        toast(status === 1 ? '账号已启用' : '账号已停用', 'success');
        loadAdminUsers();
    }).catch(showError);
}

function resetUserPassword(id, username) {
    var pwd = prompt('为账号「' + username + '」设置新密码（至少 6 位，留空则重置为 123456）', '');
    if (pwd === null) return;
    if (pwd && pwd.length < 6) { toast('密码至少 6 位', 'error'); return; }
    apiPost('api2/user/reset', { id: id, password: pwd }).then(function () {
        toast('密码已重置', 'success');
    }).catch(showError);
}

// ==================== 员工管理 ====================
var staffSelected = {};

function staffSelectedIds() {
    var ids = [];
    for (var k in staffSelected) {
        if (staffSelected[k]) ids.push(Number(k));
    }
    return ids;
}

function clearStaffSelection() {
    staffSelected = {};
}

function toggleStaffSelect(id, checked) {
    if (checked) staffSelected[id] = true; else delete staffSelected[id];
    syncStaffSelectUI();
}

function toggleStaffPageAll(checked) {
    var rows = pagerSlice('staff', adminStaffCache || []);
    rows.forEach(function (s) {
        if (checked) staffSelected[s.id] = true; else delete staffSelected[s.id];
    });
    renderAdminStaff();
}

function syncStaffSelectUI() {
    var rows = pagerSlice('staff', adminStaffCache || []);
    var sel = 0;
    rows.forEach(function (s) { if (staffSelected[s.id]) sel++; });
    var all = document.getElementById('staffCheckAll');
    if (all) {
        all.checked = rows.length > 0 && sel === rows.length;
        all.indeterminate = sel > 0 && sel < rows.length;
    }
    var hint = document.getElementById('staffSelectHint');
    if (hint) {
        var n = staffSelectedIds().length;
        hint.textContent = n ? ('已选 ' + n + ' 人') : '';
    }
}

function loadAdminStaff(keepPage) {
    if (!keepPage) { pagerReset('staff'); clearStaffSelection(); }
    var tbody = document.getElementById('adminStaffBody');
    var pager = document.getElementById('staffPager');
    if (tbody) tbody.innerHTML = '<tr><td colspan="7" class="empty-tip">加载中...</td></tr>';
    if (pager) pager.innerHTML = '';
    syncStaffSelectUI();
    var input = document.getElementById('staffSearchInput');
    var keyword = input ? input.value.trim() : '';
    var url = 'api2/staffs' + (keyword ? '?keyword=' + encodeURIComponent(keyword) : '');
    return apiGet(url).then(function (list) {
        adminStaffCache = list || [];
        renderAdminStaff();
    }).catch(function (err) {
        showError(err);
        if (tbody) tbody.innerHTML = '<tr><td colspan="7" class="empty-tip">员工加载失败</td></tr>';
        if (pager) pager.innerHTML = '';
    });
}

function resetStaffSearch() {
    var input = document.getElementById('staffSearchInput');
    if (input) input.value = '';
    loadAdminStaff();
}

function staffByNameId(id) {
    var found = null;
    (adminStaffCache || []).forEach(function (x) { if (Number(x.id) === Number(id)) found = x; });
    return found;
}

function staffWorkStatusStyle(st) {
    if (st === '下班') return 'background:#f3f4f6;color:#6b7280;';
    if (st === '休息') return 'background:#ffedd5;color:#c2410c;';
    return 'background:#dcfce7;color:#15803d;';
}

function renderAdminStaff() {
    var tbody = document.getElementById('adminStaffBody');
    if (!tbody) return;
    var list = adminStaffCache || [];
    // 清理已不在当前结果中的勾选项，避免误操作到看不见的员工
    var visible = {};
    list.forEach(function (s) { visible[Number(s.id)] = true; });
    for (var k in staffSelected) {
        if (!visible[Number(k)]) delete staffSelected[k];
    }
    renderPager('staffPager', 'staff', list.length, function () { renderAdminStaff(); });
    if (!list.length) {
        var input = document.getElementById('staffSearchInput');
        var keyword = input ? input.value.trim() : '';
        tbody.innerHTML = '<tr><td colspan="7" class="empty-tip">'
            + (keyword ? '未找到与「' + esc(keyword) + '」匹配的员工' : '暂无员工')
            + '</td></tr>';
        syncStaffSelectUI();
        return;
    }
    var rows = pagerSlice('staff', list);
    var html = '';
    rows.forEach(function (s) {
        var active = Number(s.status) !== 0;
        var st = s.todayStatus || '在岗';
        var shiftText = (s.todayStart && s.todayEnd)
            ? esc(s.todayStart) + ' - ' + esc(s.todayEnd)
            : '<span class="text-gray">-</span>';
        var statusSel = '<select class="inline-select" style="' + staffWorkStatusStyle(st) + '" title="修改今日状态" onchange="setStaffStatus(' + s.id + ', this.value)">';
        ['在岗', '下班', '休息'].forEach(function (opt) {
            statusSel += '<option value="' + opt + '"' + (opt === st ? ' selected' : '') + '>' + opt + '</option>';
        });
        statusSel += '</select>';
        html += '<tr>'
            + '<td><input type="checkbox" class="staff-chk" value="' + s.id + '"' + (staffSelected[s.id] ? ' checked' : '')
            + ' onchange="toggleStaffSelect(' + s.id + ', this.checked)"></td>'
            + '<td><b>' + esc(s.name) + '</b>'
            + (active ? '' : ' <span class="tag tag-gray">离职</span>') + '</td>'
            + '<td>' + esc(s.position) + '</td>'
            + '<td>' + esc(s.phone || '-') + '</td>'
            + '<td>' + shiftText + '</td>'
            + '<td>' + statusSel + '</td>'
            + '<td><button class="btn btn-sm btn-primary" onclick="openStaffShift(' + s.id + ')">排班</button> '
            + '<button class="btn btn-sm btn-default" onclick="openStaffForm(' + s.id + ')">编辑</button> '
            + '<button class="btn btn-sm btn-danger" onclick="deleteStaff(' + s.id + ')">删除</button></td></tr>';
    });
    tbody.innerHTML = html;
    syncStaffSelectUI();
}

function setStaffStatus(id, status) {
    apiPost('api2/staff/status', { staffId: id, status: status }).then(function () {
        toast('今日状态已改为「' + status + '」', 'success');
        loadAdminStaff(true);
    }).catch(function (err) {
        showError(err);
        loadAdminStaff(true);
    });
}

// -------- 排班弹窗 --------
var staffShiftCache = [];

function openStaffShift(id) {
    var s = staffByNameId(id);
    if (!s) { toast('员工不存在', 'error'); return; }
    document.getElementById('staffShiftTitle').textContent = '排班 · ' + s.name;
    document.getElementById('staffShiftStaffId').value = s.id;
    var today = todayStr();
    document.getElementById('staffShiftDate').value = today;
    document.getElementById('staffShiftStatus').value = s.todayStatus || '在岗';
    document.getElementById('staffShiftStart').value = s.todayStart || '09:00';
    document.getElementById('staffShiftEnd').value = s.todayEnd || '18:00';
    document.getElementById('staffShiftRemark').value = '';
    document.getElementById('staffShiftList').innerHTML = '<div class="empty-tip">加载中...</div>';
    staffShiftCache = [];
    openModal('staffShiftModal');
    loadStaffSchedules(s.id);
}

function loadStaffSchedules(staffId) {
    return apiGet('api2/staff/schedules?staffId=' + staffId).then(function (list) {
        staffShiftCache = list || [];
        renderStaffShiftList();
        onStaffShiftDateChange();
    }).catch(function (err) {
        showError(err);
        document.getElementById('staffShiftList').innerHTML = '<div class="empty-tip">排班记录加载失败</div>';
    });
}

function staffShiftForDate(date) {
    for (var i = 0; i < staffShiftCache.length; i++) {
        if (staffShiftCache[i].shiftDate === date) return staffShiftCache[i];
    }
    return null;
}

function onStaffShiftDateChange() {
    var date = (document.getElementById('staffShiftDate') || {}).value || '';
    var rec = staffShiftForDate(date);
    if (rec) {
        document.getElementById('staffShiftStatus').value = rec.status || '在岗';
        document.getElementById('staffShiftStart').value = rec.startTime || '09:00';
        document.getElementById('staffShiftEnd').value = rec.endTime || '18:00';
        document.getElementById('staffShiftRemark').value = rec.remark || '';
    } else {
        document.getElementById('staffShiftRemark').value = '';
    }
}

function renderStaffShiftList() {
    var box = document.getElementById('staffShiftList');
    if (!box) return;
    if (!staffShiftCache.length) {
        box.innerHTML = '<div class="empty-tip">暂无排班记录</div>';
        return;
    }
    var today = todayStr();
    var html = '<div class="table-wrap" style="max-height:180px;overflow:auto;"><table class="data-table" style="font-size:12px;">'
        + '<thead><tr><th>日期</th><th>班次</th><th>状态</th><th>操作</th></tr></thead><tbody>';
    staffShiftCache.forEach(function (r) {
        var tagClass = r.status === '在岗' ? 'tag-on' : (r.status === '休息' ? 'tag-warn' : 'tag-gray');
        var dateHtml = esc(r.shiftDate) + (r.shiftDate === today ? ' <span class="tag tag-on">今天</span>'
            : (r.shiftDate > today ? ' <span class="tag tag-warn">待生效</span>' : ''));
        html += '<tr><td>' + dateHtml + '</td>'
            + '<td>' + esc(r.startTime || '--:--') + ' - ' + esc(r.endTime || '--:--') + '</td>'
            + '<td><span class="tag ' + tagClass + '">' + esc(r.status) + '</span></td>'
            + '<td><button class="btn btn-sm btn-danger" onclick="deleteStaffSchedule(' + r.id + ')">删除</button></td></tr>';
    });
    html += '</tbody></table></div>';
    box.innerHTML = html;
}

function saveStaffShift() {
    var staffId = Number(document.getElementById('staffShiftStaffId').value) || 0;
    var date = document.getElementById('staffShiftDate').value;
    var status = document.getElementById('staffShiftStatus').value;
    var start = document.getElementById('staffShiftStart').value;
    var end = document.getElementById('staffShiftEnd').value;
    if (!date) { toast('请选择排班日期', 'error'); return; }
    if (!start || !end || start >= end) { toast('结束时间需晚于开始时间', 'error'); return; }
    apiPost('api2/staff/schedule', {
        staffId: staffId,
        shiftDate: date,
        status: status,
        startTime: start,
        endTime: end,
        remark: document.getElementById('staffShiftRemark').value.trim()
    }).then(function () {
        toast(date > todayStr() ? '排班已保存，当天生效' : '排班已保存', 'success');
        closeModal('staffShiftModal');
        loadAdminStaff(true);
    }).catch(showError);
}

function deleteStaffSchedule(id) {
    if (!confirm('确认删除该排班记录？')) return;
    var staffId = Number(document.getElementById('staffShiftStaffId').value) || 0;
    apiPost('api2/staff/schedule/delete', { id: id }).then(function () {
        toast('排班记录已删除', 'success');
        if (staffId > 0) loadStaffSchedules(staffId);
        loadAdminStaff(true);
    }).catch(showError);
}

// -------- 批量管理 --------
var STAFF_BATCH_CFG = {
    schedule: { label: '执行批量排班', cls: 'btn-success' },
    status: { label: '执行批量改状态', cls: 'btn-success' },
    enable: { label: '批量设为在职', cls: 'btn-primary' },
    disable: { label: '批量设为离职', cls: 'btn-primary' },
    'delete': { label: '批量删除', cls: 'btn-danger' }
};

function openStaffBatch() {
    var ids = staffSelectedIds();
    if (!ids.length) { toast('请先在列表中勾选需要批量操作的员工', 'error'); return; }
    var names = ids.map(function (id) {
        var s = staffByNameId(id);
        return s ? s.name : ('#' + id);
    });
    document.getElementById('staffBatchSelected').innerHTML =
        '<b style="color:#111827;">共 ' + ids.length + ' 人：</b>' + names.map(esc).join('、');
    var today = todayStr();
    var dt = document.getElementById('staffBatchDate');
    dt.value = today;
    dt.min = today;
    document.getElementById('staffBatchShiftStatus').value = '在岗';
    document.getElementById('staffBatchStart').value = '09:00';
    document.getElementById('staffBatchEnd').value = '18:00';
    document.getElementById('staffBatchRemark').value = '';
    document.getElementById('staffBatchTodayStatus').value = '在岗';
    document.getElementById('staffBatchAction').value = 'schedule';
    onStaffBatchActionChange();
    openModal('staffBatchModal');
}

function onStaffBatchActionChange() {
    var a = (document.getElementById('staffBatchAction') || {}).value || 'schedule';
    document.getElementById('staffBatchScheduleFields').style.display = a === 'schedule' ? '' : 'none';
    document.getElementById('staffBatchStatusFields').style.display = a === 'status' ? '' : 'none';
    document.getElementById('staffBatchDeleteTip').style.display = a === 'delete' ? '' : 'none';
    var cfg = STAFF_BATCH_CFG[a] || { label: '执行', cls: 'btn-success' };
    var btn = document.getElementById('staffBatchSubmitBtn');
    btn.textContent = cfg.label;
    btn.className = 'btn ' + cfg.cls;
}

function submitStaffBatch() {
    var ids = staffSelectedIds();
    if (!ids.length) { toast('请先在列表中勾选需要批量操作的员工', 'error'); return; }
    var action = document.getElementById('staffBatchAction').value;
    var payload = { action: action, staffIds: ids.join(',') };
    if (action === 'schedule') {
        var date = document.getElementById('staffBatchDate').value;
        var start = document.getElementById('staffBatchStart').value;
        var end = document.getElementById('staffBatchEnd').value;
        if (!date) { toast('请选择排班日期', 'error'); return; }
        if (!start || !end || start >= end) { toast('结束时间需晚于开始时间', 'error'); return; }
        payload.shiftDate = date;
        payload.status = document.getElementById('staffBatchShiftStatus').value;
        payload.startTime = start;
        payload.endTime = end;
        payload.remark = document.getElementById('staffBatchRemark').value.trim();
    } else if (action === 'status') {
        payload.status = document.getElementById('staffBatchTodayStatus').value;
    } else if (action === 'disable') {
        if (!confirm('确认将所选 ' + ids.length + ' 名员工设为离职？')) return;
    } else if (action === 'delete') {
        if (!confirm('确认批量删除所选 ' + ids.length + ' 名员工？\n删除后员工档案不可恢复。')) return;
    }
    apiPost('api2/staff/batch', payload).then(function (res) {
        var n = (res && res.count) || ids.length;
        var msg = '批量操作完成（' + n + ' 人）';
        if (action === 'schedule') msg = '已为 ' + n + ' 人排班' + (res && res.future ? '，当天生效' : '');
        else if (action === 'status') msg = '已修改 ' + n + ' 人的今日状态';
        else if (action === 'enable') msg = '已将 ' + n + ' 人设为在职';
        else if (action === 'disable') msg = '已将 ' + n + ' 人设为离职';
        else if (action === 'delete') msg = '已删除 ' + n + ' 名员工';
        toast(msg, 'success');
        closeModal('staffBatchModal');
        clearStaffSelection();
        loadAdminStaff(true);
        if (action === 'delete' && typeof leadStaffNames !== 'undefined') leadStaffNames = null;
    }).catch(showError);
}

// -------- 每日排班汇总 --------
var staffDailyData = null;
var staffDailyFilter = '全部';

function openStaffDaily() {
    var input = document.getElementById('staffDailyDate');
    if (input) input.value = todayStr();
    staffDailyFilter = '全部';
    staffDailyData = null;
    document.getElementById('staffDailyChips').innerHTML = '';
    document.getElementById('staffDailySummary').textContent = '';
    document.getElementById('staffDailyBox').innerHTML = '<div class="empty-tip">加载中...</div>';
    openModal('staffDailyModal');
    loadStaffDaily();
}

function fmtDailyDate(d) {
    var m = ('0' + (d.getMonth() + 1)).slice(-2);
    var day = ('0' + d.getDate()).slice(-2);
    return d.getFullYear() + '-' + m + '-' + day;
}

function shiftStaffDailyDate(delta) {
    var input = document.getElementById('staffDailyDate');
    var cur = (input && input.value) || todayStr();
    var parts = cur.split('-');
    var dt = new Date(Number(parts[0]), Number(parts[1]) - 1, Number(parts[2]));
    dt.setDate(dt.getDate() + delta);
    if (input) input.value = fmtDailyDate(dt);
    loadStaffDaily();
}

function staffDailyGoToday() {
    var input = document.getElementById('staffDailyDate');
    if (input) input.value = todayStr();
    loadStaffDaily();
}

function loadStaffDaily() {
    var input = document.getElementById('staffDailyDate');
    var date = (input && input.value) || todayStr();
    var box = document.getElementById('staffDailyBox');
    if (box) box.innerHTML = '<div class="empty-tip">加载中...</div>';
    if (input && input.value !== date) input.value = date;
    // 切换日期时重置状态筛选，避免新日期下筛选结果为空造成误解
    if (!staffDailyData || staffDailyData.date !== date) staffDailyFilter = '全部';
    return apiGet('api2/staff/schedule/summary?date=' + encodeURIComponent(date)).then(function (data) {
        staffDailyData = data || null;
        renderStaffDaily();
    }).catch(function (err) {
        showError(err);
        if (box) box.innerHTML = '<div class="empty-tip">排班汇总加载失败</div>';
    });
}

function setStaffDailyFilter(f) {
    staffDailyFilter = f;
    renderStaffDaily();
}

function renderStaffDaily() {
    var data = staffDailyData;
    var box = document.getElementById('staffDailyBox');
    if (!box || !data) return;
    var counts = data.counts || {};
    var cntMap = { '在岗': counts.on || 0, '下班': counts.off || 0, '休息': counts.rest || 0, '未排班': counts.none || 0 };
    document.getElementById('staffDailySummary').innerHTML = '共 <b>' + (data.total || 0) + '</b> 人'
        + (data.isToday
            ? '<span class="sub-text">（未单独排班的员工按「在岗」统计）</span>'
            : '<span class="sub-text">（按所选日期已排班次统计，不影响今天状态）</span>');
    var chips = '<button class="chip-btn' + (staffDailyFilter === '全部' ? ' active' : '') + '" onclick="setStaffDailyFilter(\'全部\')">全部 <b>' + (data.total || 0) + '</b></button>';
    ['在岗', '下班', '休息', '未排班'].forEach(function (k) {
        if (k === '未排班' && data.isToday) return;
        chips += '<button class="chip-btn' + (staffDailyFilter === k ? ' active' : '') + '" onclick="setStaffDailyFilter(\'' + k + '\')">' + k + ' <b>' + cntMap[k] + '</b></button>';
    });
    document.getElementById('staffDailyChips').innerHTML = chips;

    var all = data.rows || [];
    var rows = all.filter(function (r) {
        return staffDailyFilter === '全部' || r.status === staffDailyFilter;
    });
    if (!rows.length) {
        box.innerHTML = '<div class="empty-tip">' + (all.length ? '该状态下暂无员工' : '该日期暂无员工排班记录') + '</div>';
        return;
    }
    var html = '<div class="table-wrap" style="max-height:52vh;overflow:auto;"><table class="data-table" style="font-size:12px;">'
        + '<thead><tr><th>员工</th><th>岗位</th><th>班次时间</th><th>状态</th><th>备注</th></tr></thead><tbody>';
    rows.forEach(function (r) {
        var tagCls = r.status === '在岗' ? 'tag-on' : (r.status === '休息' ? 'tag-warn' : 'tag-gray');
        var stTag = '<span class="tag ' + tagCls + '">' + esc(r.status) + '</span>';
        if (r.status === '在岗' && !r.scheduled) stTag += ' <span class="tag tag-gray">未排班·默认</span>';
        if (r.unmatched) stTag += ' <span class="tag tag-gray">未关联档案</span>';
        var timeTxt = r.scheduled
            ? (esc(r.startTime || '--:--') + ' - ' + esc(r.endTime || '--:--'))
            : '<span class="text-gray">-</span>';
        html += '<tr>'
            + '<td><b>' + esc(r.name) + '</b>' + (r.active === false ? ' <span class="tag tag-gray">离职</span>' : '') + '</td>'
            + '<td>' + esc(r.position || '-') + '</td>'
            + '<td>' + timeTxt + '</td>'
            + '<td>' + stTag + '</td>'
            + '<td>' + esc(r.remark || '-') + '</td></tr>';
    });
    html += '</tbody></table></div>';
    box.innerHTML = html;
}

function deleteStaff(id) {
    var s = null;
    (adminStaffCache || []).forEach(function (x) { if (Number(x.id) === Number(id)) s = x; });
    var name = s ? s.name : '';
    if (!confirm('确认删除员工「' + name + '」？')) return;
    apiPost('api2/staff/delete', { id: id }).then(function () {
        toast('员工已删除', 'success');
        loadAdminStaff(true);
        if (typeof leadStaffNames !== 'undefined') leadStaffNames = null;
    }).catch(showError);
}

function openStaffForm(id) {
    var s = null;
    if (id) {
        adminStaffCache.forEach(function (x) { if (Number(x.id) === Number(id)) s = x; });
        if (!s) { toast('员工不存在', 'error'); return; }
    }
    document.getElementById('staffModalTitle').textContent = s ? '编辑员工 · ' + s.name : '新增员工';
    document.getElementById('staffId').value = s ? s.id : '0';
    document.getElementById('staffName').value = s ? (s.name || '') : '';
    document.getElementById('staffPosition').value = s ? (s.position || '教练') : '教练';
    document.getElementById('staffPhone').value = s ? (s.phone || '') : '';
    document.getElementById('staffStatus').value = s ? String(Number(s.status) === 0 ? 0 : 1) : '1';
    openModal('staffModal');
    setTimeout(function () { document.getElementById('staffName').focus(); }, 30);
}

function saveStaff() {
    var id = Number(document.getElementById('staffId').value) || 0;
    var name = document.getElementById('staffName').value.trim();
    if (!name) { toast('请填写员工姓名', 'error'); return; }
    apiPost('api2/staff/save', {
        id: id,
        name: name,
        position: document.getElementById('staffPosition').value,
        phone: document.getElementById('staffPhone').value.trim(),
        status: document.getElementById('staffStatus').value
    }).then(function () {
        toast(id > 0 ? '员工已更新' : '员工已添加', 'success');
        closeModal('staffModal');
        loadAdminStaff(true);
        if (typeof leadStaffNames !== 'undefined') leadStaffNames = null;
    }).catch(showError);
}

// ==================== 操作日志 ====================
function loadAdminLogs() {
    var tbody = document.getElementById('adminLogBody');
    if (tbody) tbody.innerHTML = '<tr><td colspan="6" class="empty-tip">加载中...</td></tr>';
    var module = (document.getElementById('adminLogModule') || {}).value || '';
    var keyword = ((document.getElementById('adminLogKeyword') || {}).value || '').trim();
    var url = 'api2/logs?limit=150' + (module ? '&module=' + encodeURIComponent(module) : '')
        + (keyword ? '&keyword=' + encodeURIComponent(keyword) : '');
    return apiGet(url).then(function (list) {
        list = list || [];
        if (!tbody) return;
        if (!list.length) { tbody.innerHTML = '<tr><td colspan="6" class="empty-tip">暂无操作日志</td></tr>'; return; }
        var html = '';
        list.forEach(function (r) {
            html += '<tr><td>' + esc(r.createTime || '-') + '</td><td>' + esc(r.operator || '-') + '</td>'
                + '<td>' + esc(r.module || '-') + '</td><td>' + esc(r.action || '-') + '</td>'
                + '<td>' + esc(r.target || '-') + '</td><td>' + esc(r.detail || '-') + '</td></tr>';
        });
        tbody.innerHTML = html;
    }).catch(function (err) {
        showError(err);
        if (tbody) tbody.innerHTML = '<tr><td colspan="6" class="empty-tip">日志加载失败</td></tr>';
    });
}
