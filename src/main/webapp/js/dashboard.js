// ==================== 今日课程 / 场地折叠 ====================
var SCHEDULE_COLLAPSE_KEY = 'gym_schedule_collapsed';
// 今日课程独立存放（不与课程排期页共用的 currentBookings 混用）
var todayScheduleList = [];
var timelineLastPage = 0;

// 折叠时按钮上显示今日课程数量，展开时恢复「收起 ▾」
function refreshScheduleToggleBtn() {
    var panel = document.querySelector('.side-schedule');
    var btn = document.getElementById('scheduleToggleBtn');
    if (!panel || !btn) return;
    var collapsed = panel.classList.contains('collapsed');
    var count = todayScheduleList.length;
    btn.textContent = collapsed ? ('展开 ▸' + (count ? ' ' + count + ' 场' : '')) : '收起 ▾';
    btn.setAttribute('aria-expanded', collapsed ? 'false' : 'true');
    btn.title = collapsed
        ? ('展开今日课程 / 场地' + (count ? '（今日 ' + count + ' 场）' : ''))
        : '收起今日课程 / 场地';
}

function setScheduleCollapsed(collapsed, save) {
    var panel = document.querySelector('.side-schedule');
    if (!panel) return;
    if (collapsed) panel.classList.add('collapsed');
    else panel.classList.remove('collapsed');
    refreshScheduleToggleBtn();
    if (save) {
        try { localStorage.setItem(SCHEDULE_COLLAPSE_KEY, collapsed ? '1' : '0'); } catch (e) { }
    }
}

function toggleSchedulePanel() {
    var panel = document.querySelector('.side-schedule');
    if (!panel) return;
    setScheduleCollapsed(!panel.classList.contains('collapsed'), true);
}

function restoreSchedulePanel() {
    var saved = '0';
    try { saved = localStorage.getItem(SCHEDULE_COLLAPSE_KEY) || '0'; } catch (e) { }
    setScheduleCollapsed(saved === '1', false);
}

// ==================== 顶部指标（实时刷新） ====================
var DASHBOARD_POLL_MS = 5000;
var metricsRefreshing = false;

// 更新顶部指标卡，数值变化时闪一下提示
function applyMetrics(data) {
    setMetricText('metricInGym', data.inGym || 0);
    setMetricText('metricRevenue', money(data.todayRevenue));
    setMetricText('metricCheckIns', data.todayCheckIns || 0);
    setMetricText('metricNewMembers', data.todayNewMembers || 0);
    setMetricText('metricDueLeads', data.overdueLeads || 0);
}

// 同时拉取工作台数据与经营看板指标并合并（在场人数 / 待跟进线索 / 今日营收以 api2/overview 为准）
function fetchDashWithMetrics() {
    return Promise.all([
        apiGet('api/dashboard'),
        apiGet('api2/overview').catch(function () { return null; })
    ]).then(function (results) {
        var data = results[0] || {};
        var ov = results[1];
        if (ov) {
            data.inGym = ov.inGym;
            data.overdueLeads = ov.overdueLeads;
            data.todayCheckIns = ov.todayCheckIns;
            data.todayRevenue = ov.todayRevenue;
            data.todayWalkIns = ov.todayWalkIns;
            data.todayNewMembers = ov.todayNewMembers;
            data.pendingCourses = ov.pendingCourses;
            data.totalMembers = ov.totalMembers;
        }
        return data;
    });
}

// 今日散客人数：优先用后端统计的今日全部散客门票入场数，后端未返回该字段时按今日入场记录兜底
function walkInCountOf(data) {
    if (data.todayWalkIns !== undefined && data.todayWalkIns !== null) return data.todayWalkIns;
    var list = data.checkIns || [];
    var count = 0;
    for (var i = 0; i < list.length; i++) {
        if (list[i].entryType === '散客门票') count++;
    }
    return count;
}

function setMetricText(id, value) {
    var el = document.getElementById(id);
    if (!el) return;
    var text = String(value);
    if (el.textContent === text) return;
    el.textContent = text;
    el.classList.remove('metric-flash');
    void el.offsetWidth; // 重启动画
    el.classList.add('metric-flash');
}

// 定时刷新顶部指标：列表数据有变化时才重绘（保持当前分页页码），标签页隐藏时不请求
function refreshMetrics() {
    if (metricsRefreshing || document.hidden) return Promise.resolve();
    metricsRefreshing = true;
    return fetchDashWithMetrics().then(function (data) {
        metricsRefreshing = false;
        applyMetrics(data);
        var checkIns = data.checkIns || [];
        if (JSON.stringify(checkIns) !== JSON.stringify(todayCheckIns)) renderCheckIns(checkIns);
        var bookings = data.bookings || [];
        if (JSON.stringify(bookings) !== JSON.stringify(todayScheduleList)) renderTimeline(bookings);
    }).catch(function () {
        // 轮询失败静默处理，不打断当前操作
        metricsRefreshing = false;
    });
}

function startMetricsPolling() {
    setInterval(function () {
        if (!document.hidden) refreshMetrics();
    }, DASHBOARD_POLL_MS);
    // 从后台标签页切回时立刻刷新一次
    document.addEventListener('visibilitychange', function () {
        if (!document.hidden) refreshMetrics();
    });
}

// ==================== 主工作台 ====================
function loadDashboard(keepPage) {
    if (!keepPage) {
        pagerReset('todayCheckIns');
        pagerReset('todayBookings');
    }
    clearPager('todayCheckInPager');
    clearPager('todayBookingPager');
    return fetchDashWithMetrics().then(function (data) {
        applyMetrics(data);
        renderCheckIns(data.checkIns || []);
        renderTimeline(data.bookings || []);
    }).catch(function (err) {
        console.error(err);
        var tbody = document.getElementById('todayCheckInsBody');
        if (tbody) tbody.innerHTML = '<tr><td colspan="6" class="empty-tip">数据加载失败，请检查数据库连接</td></tr>';
        clearPager('todayCheckInPager');
        clearPager('todayBookingPager');
        var tl = document.getElementById('todayBookings');
        if (tl) tl.innerHTML = '<div class="empty-tip">排期加载失败</div>';
    });
}

function renderCheckIns(records) {
    todayCheckIns = records || [];
    var tbody = document.getElementById('todayCheckInsBody');
    if (!tbody) return;
    renderPager('todayCheckInPager', 'todayCheckIns', todayCheckIns.length, function () {
        renderCheckIns(todayCheckIns);
    });
    if (!todayCheckIns.length) {
        tbody.innerHTML = '<tr><td colspan="6" class="empty-tip">今日暂无入场记录</td></tr>';
        return;
    }
    var pageRows = pagerSlice('todayCheckIns', todayCheckIns);
    var html = '';
    pageRows.forEach(function (r) {
        var detail = r.entryType === '散客门票'
            ? money(r.amount) + ' · ' + (r.payMethod || '-')
            : remainingText(r.cardType, r.remainingTimes, r.entryType);
        var act = r.checkOutTime
            ? '<span class="tag tag-gray">已退场</span> <span style="font-size:10px;color:#6b7280;">' + esc(timeOnly(r.checkOutTime)) + '</span>'
            : '<span class="tag tag-warn">在场</span> <button class="btn btn-sm btn-warning" style="padding:2px 6px;font-size:10px;" onclick="doCheckout(' + r.id + ')">退场</button>';
        html += '<tr><td>' + esc(timeOnly(r.checkInTime)) + '</td>'
            + '<td>' + esc(r.memberName) + (r.memberNo ? ' <span class="tag tag-gray">' + esc(r.memberNo) + '</span>' : '') + '</td>'
            + '<td>' + esc(r.entryType) + '</td>'
            + '<td>' + esc(detail) + '</td>'
            + '<td>' + esc(r.operator || '-') + '</td>'
            + '<td>' + act + '</td></tr>';
    });
    tbody.innerHTML = html;
}

function renderTimeline(bookings) {
    todayScheduleList = bookings || [];
    var box = document.getElementById('todayBookings');
    if (!box) return;
    if (!todayScheduleList.length) {
        clearPager('todayBookingPager');
        box.innerHTML = '<div class="empty-tip">今日暂无课程安排</div>';
        refreshScheduleToggleBtn();
        return;
    }
    // 今日课程 / 场地：默认每页 3 条，超过 3 条才显示分页条
    var pageRows = pagerSlice('todayBookings', todayScheduleList);
    if (pagerNeedPager('todayBookings', todayScheduleList.length)) {
        renderPager('todayBookingPager', 'todayBookings', todayScheduleList.length, function () {
            renderTimeline(todayScheduleList);
        });
    } else {
        clearPager('todayBookingPager');
    }
    // 仅翻页时滚回顶部，自动刷新数据时保留滚动位置
    var curPage = pagerGet('todayBookings').page;
    if (timelineLastPage !== curPage) {
        box.scrollTop = 0;
        timelineLastPage = curPage;
    }
    var html = '';
    pageRows.forEach(function (b) {
        var cls = b.status === '已核销' ? 'st-done' : (b.status === '已取消' ? 'st-cancel' : 'st-booked');
        var act = '';
        if (b.status === '已预约') {
            act = '<div class="tl-act">'
                + '<button class="btn btn-sm btn-success" style="padding:2px 6px;font-size:10px;" onclick="updateBookingStatus(' + b.id + ',\'已核销\')">核销</button>'
                + '<button class="btn btn-sm btn-default" style="padding:2px 6px;font-size:10px;" onclick="updateBookingStatus(' + b.id + ',\'已取消\')">取消</button>'
                + '</div>';
        }
        html += '<div class="tl-item">'
            + '<div class="tl-time"><b>' + esc(timeOnly(b.startTime)) + '</b>' + esc(timeOnly(b.endTime)) + '</div>'
            + '<div class="tl-line"></div>'
            + '<div class="tl-body"><div class="c"><span class="status-dot ' + cls + '"></span>' + esc(b.courseName) + '</div>'
            + '<div class="r">' + esc(b.roomName) + ' · ' + esc(b.coachName) + '</div>'
            + '<div class="r">' + esc(b.memberName || '散客/团课') + ' · ' + esc(b.status) + '</div></div>'
            + act + '</div>';
    });
    box.innerHTML = html;
    refreshScheduleToggleBtn();
}

function updateBookingStatus(id, status, pickedMemberId, opts) {
    opts = opts || {};
    if (!opts.skipConfirm) {
        if (status === '已取消' && !confirm('确认取消该课程预约？\n私教课包会员取消后将返还 1 次剩余次数，其他情况不返还。')) return;
        if (status === '已核销' && !pickedMemberId) {
            var target = (typeof findBookingById === 'function') ? findBookingById(id) : null;
            var tip = '确认核销该课程？';
            if (target) {
                tip = '确认核销「' + target.courseName + '」· ' + (target.memberName || '未登记会员') + ' 的课程？\n'
                    + '私教课包次数已在预约时扣减，核销不再重复扣减、也不返还（次卡不扣课程次数）。';
            }
            if (!confirm(tip)) return;
        }
    }
    var params = { id: id, status: status };
    if (pickedMemberId) params.memberId = pickedMemberId;
    if (opts.manual) params.manual = 1;
    if (opts.remark !== undefined && opts.remark !== null) params.remark = opts.remark;
    apiPost('api/bookings/status', params).then(function (res) {
        if (res.success) {
            var msg = '课程状态已更新为「' + status + '」';
            if (res.deducted) {
                msg += '，' + (res.memberName || '会员') + ' 私教课包扣减 1 次，剩余 ' + res.remainingTimes + ' 次';
            }
            if (res.refunded) {
                msg += '，' + (res.memberName || '会员') + ' 私教课包返还 1 次，剩余 ' + res.remainingTimes + ' 次';
            }
            toast(msg, 'success');
            if (opts.manual && typeof closeModal === 'function') closeModal('courseStatusModal');
            loadDashboard(true);
            if (currentPage === 'schedule') {
                loadSchedule(true);
                loadMemberCourse(true);
            }
            if (currentPage === 'member' && typeof loadMemberPage === 'function') loadMemberPage(true);
            if (typeof refreshMemberRecordsIfOpen === 'function') refreshMemberRecordsIfOpen();
        } else if (res.candidates && res.candidates.length) {
            // 存在多位同名会员：弹出选择框，选定后带会员ID重新核销
            if (typeof courseStatusPendingOpts !== 'undefined') courseStatusPendingOpts = opts.manual ? opts : null;
            showCourseMemberPick(id, res.error, res.candidates);
        } else {
            toast(res.error || '状态更新失败', 'error');
        }
    }).catch(showError);
}

var courseMemberPickBookingId = 0;

function showCourseMemberPick(bookingId, message, candidates) {
    courseMemberPickBookingId = bookingId;
    var meta = document.getElementById('courseMemberPickMeta');
    if (meta) meta.innerHTML = '<div>' + esc(message || '存在多位同名会员，请选择本次核销的会员') + '</div>';
    var box = document.getElementById('courseMemberPickList');
    if (box) {
        var html = '';
        candidates.forEach(function (m) {
            var limited = m.cardType === '私教课包';
            var timesText = limited
                ? '剩余 ' + (Number(m.remainingTimes) || 0) + ' 次'
                : (m.cardType || '未办卡');
            html += '<div class="pick-item" onclick="pickCourseMember(' + m.id + ')">'
                + '<span class="pick-name">' + esc(m.name) + '</span>'
                + '<span class="pick-sub">' + esc(m.memberNo || '-') + ' · ' + esc(m.phone || '未留电话') + '</span>'
                + '<span class="pick-times">' + esc(m.cardType || '未办卡') + (limited ? ' · ' + esc(timesText) : '') + '</span>'
                + '</div>';
        });
        box.innerHTML = html || '<div class="empty-tip">无候选会员</div>';
    }
    openModal('courseMemberPickModal');
}

function pickCourseMember(memberId) {
    var id = courseMemberPickBookingId;
    var opts = (typeof courseStatusPendingOpts !== 'undefined' && courseStatusPendingOpts) ? courseStatusPendingOpts : null;
    if (typeof courseStatusPendingOpts !== 'undefined') courseStatusPendingOpts = null;
    closeModal('courseMemberPickModal');
    if (id) updateBookingStatus(id, '已核销', memberId, opts || {});
}

// ==================== 热销商品 ====================
function loadHotProducts() {
    return apiGet('api/products').then(function (list) {
        var all = list || [];
        var hot = all.filter(function (p) { return p.hot === 1; });
        if (hot.length) {
            // 热销商品直接展示，非热销商品收进右上角折叠区
            hotProducts = hot;
            otherProducts = all.filter(function (p) { return p.hot !== 1; });
        } else {
            // 后台未标记热销商品时，全部商品直接展示，保证收银台可选
            hotProducts = all;
            otherProducts = [];
        }
        renderHotProducts();
    }).catch(function (err) {
        console.error(err);
        var box = document.getElementById('hotProducts');
        if (box) box.innerHTML = '<div class="empty-tip" style="grid-column:1/-1;">商品加载失败</div>';
    });
}

function hotProductHtml(p) {
    return '<div class="hot-item" onclick="addToCart(' + p.id + ')">'
        + (p.hot === 1 ? '<span class="fire">🔥</span>' : '')
        + '<div class="hn">' + esc(p.name) + '</div>'
        + '<div class="hp">' + money(p.price) + '<span class="hu">/' + esc(p.unit || '件') + '</span></div>'
        + '</div>';
}

function renderHotProducts() {
    var box = document.getElementById('hotProducts');
    if (!box) return;
    if (!hotProducts.length) {
        box.innerHTML = '<div class="empty-tip" style="grid-column:1/-1;">暂无可售商品，请到后台添加</div>';
    } else {
        var html = '';
        hotProducts.forEach(function (p) { html += hotProductHtml(p); });
        box.innerHTML = html;
    }
    renderOtherProducts();
}

function renderOtherProducts() {
    var wrap = document.getElementById('otherProductsWrap');
    var box = document.getElementById('otherProducts');
    var btn = document.getElementById('hotProductsToggleBtn');
    if (!wrap || !box) return;
    if (!otherProducts.length) {
        wrap.classList.add('collapsed');
        box.innerHTML = '';
        if (btn) btn.style.display = 'none';
        return;
    }
    var html = '';
    otherProducts.forEach(function (p) { html += hotProductHtml(p); });
    box.innerHTML = html;
    if (btn) btn.style.display = '';
    setOtherProductsCollapsed(!otherProductsExpanded);
}

function setOtherProductsCollapsed(collapsed) {
    otherProductsExpanded = !collapsed;
    var wrap = document.getElementById('otherProductsWrap');
    if (wrap) {
        if (collapsed) wrap.classList.add('collapsed');
        else wrap.classList.remove('collapsed');
    }
    var btn = document.getElementById('hotProductsToggleBtn');
    if (btn) {
        btn.textContent = collapsed ? '非热销商品 (' + otherProducts.length + ') ▸' : '收起非热销商品 ▾';
        btn.setAttribute('aria-expanded', collapsed ? 'false' : 'true');
        btn.title = collapsed ? '展开非热销商品' : '收起非热销商品';
    }
}

function toggleOtherProducts() {
    var wrap = document.getElementById('otherProductsWrap');
    if (!wrap) return;
    setOtherProductsCollapsed(!wrap.classList.contains('collapsed'));
}
