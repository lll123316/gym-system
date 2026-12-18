// ==================== 课程 / 场地排期 ====================
var courseGroupList = [];      // 课程学员查询：按课程场次分组的课程
var memberCourseList = [];     // 会员课程查询：会员 + 所报课程
var currentCourseGroupId = 0;  // 同课学员弹窗当前对应的排课记录ID
var batchAddBookingId = 0;     // 批量添加学员：当前目标排课记录ID
var batchAddMembers = [];      // 批量添加学员：全部会员（用于勾选）
var batchAddPicked = {};       // 批量添加学员：勾选的会员（key=会员ID）
var courseGroupPages = {};     // 课程卡片学员分页：key=课程场次，value=当前页码
var COURSE_STUDENT_PAGE_SIZE = 6; // 课程卡片每页展示的学员数，人数多时自动分页
var bookingBatchMembers = [];  // 排课弹窗批量学员：全部会员
var bookingBatchPicked = {};   // 排课弹窗批量学员：勾选的会员（key=会员ID，value=姓名）
var coursePriceBookingId = 0;  // 自定义课程价格：当前修改的排课记录ID
var courseAddStudentBookingId = 0; // 添加学员弹窗：目标排课记录ID（用于定位课程场次）
var courseAddStudentMembers = [];  // 添加学员弹窗：全部会员
var courseAddStudentPickedId = 0;  // 添加学员弹窗：选中的会员ID（0 表示未选择，按输入姓名添加）
if (typeof PAGER_SIZE_OPTIONS !== 'undefined') {
    PAGER_SIZE_OPTIONS.memberCourses = [3]; // 会员所报课程弹窗：固定 3 条/页
}

function loadRooms() {
    return apiGet('api/rooms').then(function (list) {
        roomList = list || [];
        renderRoomStrip();
        var select = document.getElementById('bookingRoom');
        if (select) {
            var options = '<option value="">请选择场地</option>';
            roomList.forEach(function (r) {
                if (r.status === 1) {
                    options += '<option value="' + r.id + '">' + esc(r.name) + '（' + esc(r.type) + '）</option>';
                }
            });
            select.innerHTML = options;
        }
    }).catch(function (err) {
        console.error(err);
        var strip = document.getElementById('roomStrip');
        if (strip) strip.innerHTML = '<div class="empty-tip">场地加载失败</div>';
    });
}

function renderRoomStrip() {
    var strip = document.getElementById('roomStrip');
    if (!strip) return;
    if (!roomList.length) {
        strip.innerHTML = '<div class="empty-tip">暂无场地信息</div>';
        return;
    }
    var html = '';
    roomList.forEach(function (r) {
        var active = r.status === 1;
        html += '<div class="room-card" style="cursor:pointer;" onclick="openBookingModal(' + (active ? r.id : 0) + ')">'
            + '<div class="rn">' + esc(r.name) + (active ? '' : ' <span class="tag tag-off">停用</span>') + '</div>'
            + '<div class="rt">' + esc(r.type) + '</div>'
            + '<div class="rc">' + esc(r.remark || '可用于课程排期') + '</div>'
            + '</div>';
    });
    strip.innerHTML = html;
}

function loadSchedule(keepPage) {
    var input = document.getElementById('scheduleDate');
    if (input && !input.value) input.value = todayStr();
    if (!keepPage) pagerReset('bookings');
    clearPager('bookingPager');
    loadRooms();
    // 课程学员查询保留自己的日期条件，仅首次进入时默认当天
    var queryDate = document.getElementById('courseQueryDate');
    if (queryDate && !queryDate.value) queryDate.value = input && input.value ? input.value : todayStr();
    loadCourseGroups(keepPage);
    // 会员课程查询同步刷新
    loadMemberCourse(true);
    return loadBookingDetail(keepPage);
}

// 当日预约明细：仅由“当日预约明细”的日期选择控制
function loadBookingDetail(keepPage) {
    var input = document.getElementById('scheduleDate');
    if (input && !input.value) input.value = todayStr();
    var date = input && input.value ? input.value : todayStr();
    if (!keepPage) pagerReset('bookings');
    clearPager('bookingPager');
    return apiGet('api/bookings?date=' + encodeURIComponent(date)).then(function (list) {
        currentBookings = list || [];
        renderBookingTable();
    }).catch(function (err) {
        showError(err);
        var tbody = document.getElementById('bookingTableBody');
        if (tbody) tbody.innerHTML = '<tr><td colspan="9" class="empty-tip">排期加载失败</td></tr>';
        clearPager('bookingPager');
    });
}

// 当日预约明细：按关键字模糊筛选当前日期的排课记录（课程/教练/场地/学员/状态/备注/时间/金额）
function bookingDetailKeywordValue() {
    var input = document.getElementById('bookingDetailKeyword');
    return input ? input.value.trim() : '';
}

function bookingMatchesKeyword(b, kw) {
    if (!kw) return true;
    var hay = [
        b.courseName || '', b.coachName || '', b.roomName || '', b.memberName || '',
        b.status || '', b.remark || '', timeOnly(b.startTime || ''), timeOnly(b.endTime || ''),
        money(b.amount)
    ].join(' ').toLowerCase();
    return hay.indexOf(kw.toLowerCase()) >= 0;
}

// 当前日期下符合关键字的排课记录（currentBookings 仍保留整日全量，供弹窗/同课学员使用）
function filteredBookings() {
    var kw = bookingDetailKeywordValue();
    if (!kw) return currentBookings;
    return currentBookings.filter(function (b) { return bookingMatchesKeyword(b, kw); });
}

function filterBookingDetail() {
    pagerReset('bookings');
    renderBookingTable();
}

function clearBookingDetailKeyword() {
    var input = document.getElementById('bookingDetailKeyword');
    if (input) input.value = '';
    filterBookingDetail();
}

function renderBookingTable() {
    var tbody = document.getElementById('bookingTableBody');
    if (!tbody) return;
    var kw = bookingDetailKeywordValue();
    var list = filteredBookings();
    renderPager('bookingPager', 'bookings', list.length, renderBookingTable);
    if (!list.length) {
        tbody.innerHTML = '<tr><td colspan="9" class="empty-tip">'
            + (kw ? '当日没有匹配“' + esc(kw) + '”的预约记录' : '当日暂无课程安排') + '</td></tr>';
        return;
    }
    var pageRows = pagerSlice('bookings', list);
    var html = '';
    pageRows.forEach(function (b) {
        var tagClass = b.status === '已核销' ? 'tag-on' : (b.status === '已取消' ? 'tag-gray' : '');
        var actions = '<button class="btn btn-sm btn-default" onclick="openCourseStudents(' + b.id + ')">同课学员</button> ';
        if (b.status === '已预约') {
            actions += '<button class="btn btn-sm btn-success" onclick="updateBookingStatus(' + b.id + ',\'已核销\')">核销</button> '
                + '<button class="btn btn-sm btn-default" onclick="updateBookingStatus(' + b.id + ',\'已取消\')">取消</button>';
        } else {
            actions += '<button class="btn btn-sm btn-default" onclick="deleteBooking(' + b.id + ')">删除</button>';
        }
        html += '<tr><td>' + esc(timeOnly(b.startTime)) + ' - ' + esc(timeOnly(b.endTime)) + '</td>'
            + '<td>' + esc(b.roomName) + '</td>'
            + '<td>' + esc(b.courseName) + '</td>'
            + '<td>' + esc(b.coachName) + '</td>'
            + '<td>' + esc(b.memberName || '-') + '</td>'
            + '<td>' + money(b.amount) + '</td>'
            + '<td><span class="tag ' + tagClass + '">' + esc(b.status) + '</span></td>'
            + '<td>' + esc(b.remark || '-') + '</td>'
            + '<td>' + actions + '</td></tr>';
    });
    tbody.innerHTML = html;
}

function deleteBooking(id) {
    if (!confirm('确认删除该排课记录？')) return;
    apiPost('api/bookings/delete', { id: id }).then(function (res) {
        if (res.success) {
            toast('排课记录已删除', 'success');
            loadSchedule(true);
            loadDashboard(true);
            refreshMemberRecordsIfOpen();
        } else {
            toast('删除失败', 'error');
        }
    }).catch(showError);
}

// 排课弹窗的会员联想缓存（独立于会员页搜索结果，始终为全量会员）
var bookingMemberList = [];

// 拉取全量会员用于排课弹窗联想、批量学员勾选与 memberId 关联
function ensureBookingMemberList() {
    return apiGet('api/members').then(function (list) {
        bookingMemberList = list || [];
        bookingBatchMembers = bookingMemberList;
        renderBookingMemberDatalist();
        renderBookingBatchMembers();
    }).catch(function (err) {
        console.error(err);
        var box = document.getElementById('bookingBatchMemberList');
        if (box) box.innerHTML = '<div class="empty-tip">会员加载失败</div>';
    });
}

// 排课弹窗：批量学员勾选列表
function renderBookingBatchMembers() {
    var box = document.getElementById('bookingBatchMemberList');
    if (!box) return;
    if (!bookingBatchMembers.length) {
        box.innerHTML = '<div class="empty-tip">暂无可选会员，可在下方直接填写姓名</div>';
        return;
    }
    var kwInput = document.getElementById('bookingBatchSearch');
    var kw = kwInput ? kwInput.value.trim().toLowerCase() : '';
    var html = '';
    bookingBatchMembers.forEach(function (m) {
        var name = (m.name || '').trim();
        if (!name) return;
        var hay = [name, m.memberNo || '', m.phone || '', m.cardType || ''].join(' ').toLowerCase();
        if (kw && hay.indexOf(kw) < 0) return;
        var checked = (bookingBatchPicked[m.id] !== undefined && bookingBatchPicked[m.id] !== null) ? ' checked' : '';
        var cardType = m.cardType || '';
        var cardTag = '';
        if (cardType === '私教课包') cardTag = ' <span class="tag tag-warn">私教课包</span>';
        else if (cardType === '次卡') cardTag = ' <span class="tag tag-on">次卡</span>';
        var times = Number(m.remainingTimes) || 0;
        var timesText = cardType === '私教课包'
            ? '<span class="' + (times > 0 ? 'remain-ok' : 'remain-zero') + '">剩余 ' + times + ' 次</span>'
            : '<span class="remain-na">' + esc(cardType || '未办卡') + '</span>';
        html += '<label class="pick-item">'
            + '<input type="checkbox"' + checked + ' onchange="toggleBookingBatchPick(' + m.id + ', this.checked)">'
            + '<span class="pick-name">' + esc(name) + cardTag + '</span>'
            + '<span class="pick-sub">' + esc(m.memberNo || '') + ' · ' + esc(m.phone || '未留电话') + '</span>'
            + '<span class="pick-times">' + timesText + '</span>'
            + '</label>';
    });
    box.innerHTML = html || '<div class="empty-tip">没有匹配的会员，可在下方直接填写姓名</div>';
}

function toggleBookingBatchPick(memberId, checked) {
    if (checked) {
        var name = '';
        bookingBatchMembers.forEach(function (m) { if (m.id === memberId) name = (m.name || '').trim(); });
        bookingBatchPicked[memberId] = name;
    } else {
        delete bookingBatchPicked[memberId];
    }
    updateBookingBatchCount();
}

function toggleBookingBatchAll(on) {
    bookingBatchPicked = {};
    if (on) {
        var kwInput = document.getElementById('bookingBatchSearch');
        var kw = kwInput ? kwInput.value.trim().toLowerCase() : '';
        bookingBatchMembers.forEach(function (m) {
            var name = (m.name || '').trim();
            if (!name) return;
            var hay = [name, m.memberNo || '', m.phone || '', m.cardType || ''].join(' ').toLowerCase();
            if (kw && hay.indexOf(kw) < 0) return;
            bookingBatchPicked[m.id] = name;
        });
    }
    renderBookingBatchMembers();
    updateBookingBatchCount();
}

function updateBookingBatchCount() {
    var el = document.getElementById('bookingBatchCount');
    if (el) el.textContent = '已选 ' + Object.keys(bookingBatchPicked).length + ' 人';
}

function resetBookingBatch() {
    bookingBatchPicked = {};
    var search = document.getElementById('bookingBatchSearch');
    if (search) search.value = '';
    var extra = document.getElementById('bookingBatchExtraNames');
    if (extra) extra.value = '';
    updateBookingBatchCount();
}

function renderBookingMemberDatalist() {
    var dl = document.getElementById('bookingMemberDatalist');
    if (!dl) return;
    var html = '';
    (bookingMemberList || []).forEach(function (m) {
        if (!m.name) return;
        var sub = [m.memberNo || '', m.phone || '', m.cardType || ''].filter(Boolean).join(' · ');
        html += '<option value="' + esc(m.name) + '">' + esc(sub) + '</option>';
    });
    dl.innerHTML = html;
}

// 输入会员姓名后同步 memberId：姓名在会员表中唯一匹配才关联；同名多位或未建档不关联
function syncBookingMemberId() {
    var input = document.getElementById('bookingMemberName');
    var hidden = document.getElementById('bookingMemberId');
    if (!input || !hidden) return;
    hidden.value = '0';
    var name = input.value.trim();
    if (!name) return;
    var matches = (bookingMemberList || []).filter(function (m) { return (m.name || '').trim() === name; });
    if (matches.length === 1) hidden.value = String(matches[0].id);
}

function openBookingModal(roomId) {
    document.getElementById('bookingCourse').value = '';
    document.getElementById('bookingCoach').value = '';
    document.getElementById('bookingMemberName').value = '';
    document.getElementById('bookingMemberId').value = '0';
    resetBookingBatch();
    ensureBookingMemberList();
    document.getElementById('bookingAmount').value = '0';
    document.getElementById('bookingStart').value = '09:00';
    document.getElementById('bookingEnd').value = '10:00';
    document.getElementById('bookingRemark').value = '';
    var dateInput = document.getElementById('bookingDate');
    var scheduleDate = document.getElementById('scheduleDate');
    dateInput.value = (scheduleDate && scheduleDate.value) ? scheduleDate.value : todayStr();
    loadRooms().then(function () {
        if (roomId) document.getElementById('bookingRoom').value = String(roomId);
    });
    openModal('bookingModal');
}

function saveBooking() {
    var batchKeys = Object.keys(bookingBatchPicked);
    var restIds = batchKeys.slice();
    var memberId = parseInt(document.getElementById('bookingMemberId').value || '0', 10) || 0;
    var memberName = document.getElementById('bookingMemberName').value.trim();
    var extraRaw = (document.getElementById('bookingBatchExtraNames').value || '').trim();
    var extraNames = [];
    if (extraRaw) {
        extraRaw.split(/[\n\r,，、;；]+/).forEach(function (n) {
            var t = n.trim();
            if (t) extraNames.push(t);
        });
    }
    // 未填单个会员时，取第一位批量学员作为本场次的主会员，其余批量加入
    if (!memberId && !memberName) {
        if (restIds.length) {
            var firstKey = restIds.shift();
            memberId = parseInt(firstKey, 10) || 0;
            memberName = bookingBatchPicked[firstKey] || '';
        } else if (extraNames.length) {
            memberName = extraNames.shift();
        }
    } else if (memberId > 0) {
        restIds = restIds.filter(function (k) { return String(k) !== String(memberId); });
    }
    var amountRaw = document.getElementById('bookingAmount').value;
    var amount = amountRaw === '' ? 0 : Number(amountRaw);
    if (isNaN(amount) || amount < 0) { toast('课程金额不能为负数', 'error'); return; }
    var params = {
        roomId: document.getElementById('bookingRoom').value,
        courseName: document.getElementById('bookingCourse').value.trim(),
        coachName: document.getElementById('bookingCoach').value.trim(),
        memberName: memberName,
        memberId: memberId,
        bookingDate: document.getElementById('bookingDate').value,
        startTime: document.getElementById('bookingStart').value,
        endTime: document.getElementById('bookingEnd').value,
        amount: amount,
        remark: document.getElementById('bookingRemark').value.trim()
    };
    if (!params.roomId) { toast('请选择教室 / 场地', 'error'); return; }
    if (!params.courseName || !params.coachName) { toast('请填写课程名称与教练', 'error'); return; }
    if (!params.bookingDate) params.bookingDate = todayStr();
    if (!params.startTime || !params.endTime || params.startTime >= params.endTime) {
        toast('请填写正确的开始 / 结束时间', 'error');
        return;
    }
    var finish = function (added, skipped, skippedNames, note) {
        var msg = '排课成功';
        if (added > 0) msg += '，已添加 ' + added + ' 名学员';
        if (skipped > 0) msg += '，跳过 ' + skipped + ' 人' + (skippedNames ? '（' + skippedNames + '）' : '');
        if (note) msg += note;
        toast(msg, 'success');
        closeModal('bookingModal');
        var scheduleDate = document.getElementById('scheduleDate');
        if (scheduleDate) scheduleDate.value = params.bookingDate;
        var queryDate = document.getElementById('courseQueryDate');
        if (queryDate) queryDate.value = params.bookingDate;
        if (currentPage !== 'schedule') switchPage('schedule');
        else loadSchedule(true);
        loadDashboard(true);
        refreshMemberRecordsIfOpen();
    };
    apiPost('api/bookings/add', params).then(function (res) {
        if (!res.success) {
            toast(res.error || '排课失败，请重试', 'error');
            return;
        }
        var newId = res.id || 0;
        var addNote = res.deducted ? '；' + (res.deductedMemberName || '会员') + ' 私教课包扣减 1 次，剩余 ' + res.remainingTimes + ' 次' : '';
        var restExtra = extraNames.join('\n');
        if (newId > 0 && (restIds.length > 0 || restExtra)) {
            return apiPost('api/bookings/batch-add', {
                bookingId: newId,
                memberIds: restIds.join(','),
                memberNames: restExtra
            }).then(function (br) {
                if (br && br.success) finish(br.added || 0, br.skipped || 0, br.skippedNames || '', addNote);
                else {
                    toast('课程已保存，但批量添加学员失败：' + ((br && br.error) || '请稍后重试'), 'error');
                    finish(0, 0, '', addNote);
                }
            });
        }
        finish(0, 0, '', addNote);
    }).catch(showError);
}

// ==================== 课程 / 教练 / 学员查询 ====================
// 同一门课（日期 + 课程 + 教练 + 场地 + 时间段）可有多名学员，按该组合把排课记录归为一个课程场次
function courseGroupKey(b) {
    return [b.bookingDate, b.courseName, b.coachName, b.roomName, b.startTime, b.endTime].join('|');
}

function groupBookingsByCourse(list) {
    var groups = [];
    var map = {};
    (list || []).forEach(function (b) {
        var key = courseGroupKey(b);
        var g = map[key];
        if (!g) {
            g = {
                key: key,
                firstId: b.id,
                courseName: b.courseName,
                coachName: b.coachName,
                roomName: b.roomName,
                bookingDate: b.bookingDate,
                startTime: b.startTime,
                endTime: b.endTime,
                members: []
            };
            map[key] = g;
            groups.push(g);
        }
        g.members.push(b);
    });
    return groups;
}

function studentStatusClass(status) {
    if (status === '已核销') return 's-ok';
    if (status === '已取消') return 's-cancel';
    return 's-wait';
}

// 课程学员查询：日期可留空（查全部日期），关键字模糊匹配课程/教练/场地/学员
function loadCourseGroups(keepPage) {
    var input = document.getElementById('courseQueryDate');
    var date = input && input.value ? input.value : '';
    var kwInput = document.getElementById('courseQueryKeyword');
    var keyword = kwInput ? kwInput.value.trim() : '';
    if (!keepPage) pagerReset('courseGroups');
    clearPager('courseGroupPager');
    var box = document.getElementById('courseGroups');
    if (box) box.innerHTML = '<div class="empty-tip">加载中...</div>';
    return apiGet('api/bookings/search?date=' + encodeURIComponent(date) + '&keyword=' + encodeURIComponent(keyword))
        .then(function (list) {
            courseGroupList = groupBookingsByCourse(list || []);
            renderCourseGroups();
        }).catch(function (err) {
            showError(err);
            if (box) box.innerHTML = '<div class="empty-tip">课程学员加载失败</div>';
            clearPager('courseGroupPager');
        });
}

// 清空课程查询日期（改为查询全部日期）
function clearCourseQueryDate() {
    var input = document.getElementById('courseQueryDate');
    if (input) input.value = '';
    loadCourseGroups();
}

function renderCourseGroups() {
    var box = document.getElementById('courseGroups');
    if (!box) return;
    if (!courseGroupList.length) {
        box.innerHTML = '<div class="empty-tip">没有符合条件的课程安排</div>';
        clearPager('courseGroupPager');
        return;
    }
    renderPager('courseGroupPager', 'courseGroups', courseGroupList.length, renderCourseGroups);
    var rows = pagerSlice('courseGroups', courseGroupList);
    var html = '';
    rows.forEach(function (g) {
        var gi = courseGroupList.indexOf(g);
        var total = g.members.length;
        var pageSize = COURSE_STUDENT_PAGE_SIZE;
        var totalPages = Math.max(1, Math.ceil(total / pageSize));
        var page = Number(courseGroupPages[g.key] || 1);
        if (isNaN(page) || page < 1) page = 1;
        if (page > totalPages) page = totalPages;
        courseGroupPages[g.key] = page;
        var shown = g.members.slice((page - 1) * pageSize, page * pageSize);
        var amount = total ? (Number(g.members[0].amount) || 0) : 0;
        html += '<div class="course-group-card" style="cursor:pointer;" title="点击查看该课程全部学员" onclick="openCourseStudents(' + g.firstId + ')">'
            + '<div class="cg-head"><span class="cg-title">' + esc(g.courseName) + '</span>'
            + '<button class="btn btn-sm btn-default" onclick="event.stopPropagation();openBatchAddModal(' + g.firstId + ')">＋ 批量添加学员</button></div>'
            + '<div class="cg-meta">📅 ' + esc(g.bookingDate)
            + ' · 🕒 ' + esc(timeOnly(g.startTime)) + ' - ' + esc(timeOnly(g.endTime))
            + ' · 📍 ' + esc(g.roomName) + '</div>'
            + '<div class="cg-meta">🏋️ 教练：<b>' + esc(g.coachName) + '</b> · 👥 学员：<b>' + total + '</b> 人'
            + ' · 💰 课程金额：<b>' + money(amount) + '</b>'
            + ' <button class="btn btn-sm btn-default cg-price-btn" onclick="event.stopPropagation();openCoursePriceModal(' + g.firstId + ')">改价</button></div>'
            + '<div class="cg-members">';
        shown.forEach(function (b) {
            var chipTip = '点击查看该课全部学员' + (b.remark ? ' · 备注：' + b.remark : '');
            var cashierBtn = canUseCashierShortcut()
                ? '<button type="button" class="chip-cashier-btn" title="将该会员加入收银台" onclick="event.stopPropagation();sendBookingToCashier(' + b.id + ')">收银</button>'
                : '';
            html += '<span class="student-chip" style="cursor:pointer;" title="' + esc(chipTip) + '" onclick="event.stopPropagation();openCourseStudents(' + b.id + ')">'
                + esc(b.memberName || '未登记会员')
                + '<em class="' + studentStatusClass(b.status) + ' chip-status-edit" title="点击修改预约状态"'
                + ' onclick="event.stopPropagation();openBookingStatusModal(' + b.id + ')">'
                + esc(b.status) + '<i class="chip-edit-ico">✎</i></em>'
                + cashierBtn + '</span>';
        });
        html += '</div>';
        if (totalPages > 1) {
            html += '<div class="cg-pager" onclick="event.stopPropagation()">'
                + '<button type="button" class="btn btn-sm btn-default cg-page-btn" onclick="gotoCourseGroupPage(' + gi + ', -1)"'
                + (page <= 1 ? ' disabled' : '') + '>上一页</button>'
                + '<span class="cg-page-info">第 <b>' + page + '</b> / ' + totalPages + ' 页 · 共 ' + total + ' 人</span>'
                + '<button type="button" class="btn btn-sm btn-default cg-page-btn" onclick="gotoCourseGroupPage(' + gi + ', 1)"'
                + (page >= totalPages ? ' disabled' : '') + '>下一页</button>'
                + '</div>';
        }
        html += '</div>';
    });
    box.innerHTML = html;
}

// 课程卡片学员翻页：delta 为 +1 / -1
function gotoCourseGroupPage(groupIndex, delta) {
    var g = courseGroupList[groupIndex];
    if (!g) return;
    var total = g.members.length;
    var totalPages = Math.max(1, Math.ceil(total / COURSE_STUDENT_PAGE_SIZE));
    var page = Number(courseGroupPages[g.key] || 1) + delta;
    if (page < 1) page = 1;
    if (page > totalPages) page = totalPages;
    courseGroupPages[g.key] = page;
    renderCourseGroups();
}

// 自定义课程价格：修改同一场次全部学员的课程金额
function openCoursePriceModal(bookingId) {
    var target = findBookingById(bookingId);
    if (!target) { toast('未找到该课程记录', 'error'); return; }
    coursePriceBookingId = bookingId;
    var meta = document.getElementById('coursePriceMeta');
    if (meta) {
        meta.innerHTML = '<div>📚 课程：<b>' + esc(target.courseName) + '</b>'
            + '　🏋️ 教练：<b>' + esc(target.coachName) + '</b>'
            + '　📍 场地：' + esc(target.roomName) + '</div>'
            + '<div>📅 日期：' + esc(target.bookingDate)
            + '　🕒 时间：' + esc(timeOnly(target.startTime)) + ' - ' + esc(timeOnly(target.endTime)) + '</div>';
    }
    var amountInput = document.getElementById('coursePriceAmount');
    if (amountInput) amountInput.value = Number(target.amount) || 0;
    openModal('coursePriceModal');
    if (amountInput) { amountInput.focus(); amountInput.select(); }
}

function saveCoursePrice() {
    var amountInput = document.getElementById('coursePriceAmount');
    var raw = amountInput ? amountInput.value : '';
    var amount = raw === '' ? NaN : Number(raw);
    if (isNaN(amount) || amount < 0) { toast('请输入正确的课程金额', 'error'); return; }
    apiPost('api/bookings/price', { bookingId: coursePriceBookingId, amount: amount }).then(function (res) {
        if (!res.success) {
            toast(res.error || '改价失败', 'error');
            return;
        }
        toast('课程价格已更新，共 ' + (res.updated || 0) + ' 名学员', 'success');
        closeModal('coursePriceModal');
        loadSchedule(true);
        refreshMemberRecordsIfOpen();
    }).catch(showError);
}

// 在排期明细与课程学员查询结果中按ID查找排课记录
function findBookingById(bookingId) {
    var found = null;
    currentBookings.forEach(function (b) {
        if (b.id === bookingId) found = b;
    });
    if (!found) {
        courseGroupList.forEach(function (g) {
            g.members.forEach(function (b) {
                if (b.id === bookingId) found = b;
            });
        });
    }
    return found;
}

// 查找排课记录所在的课程场次分组（课程 + 教练 + 场地 + 时间段相同视为同一场次）
function findCourseGroupForBooking(bookingId) {
    for (var i = 0; i < courseGroupList.length; i++) {
        var members = courseGroupList[i].members;
        for (var j = 0; j < members.length; j++) {
            if (members[j].id === bookingId) return courseGroupList[i];
        }
    }
    return null;
}

// 同课学员弹窗：查看某一课程场次的教练与全部学员
function openCourseStudents(bookingId) {
    var group = findCourseGroupForBooking(bookingId);
    var target = findBookingById(bookingId);
    if (!target) { toast('未找到该课程记录', 'error'); return; }
    currentCourseGroupId = bookingId;
    var key = courseGroupKey(target);
    // 优先用当日明细（随刷新更新）；当日明细不含该场次（例如从其他日期的课程查询打开）时回退到课程分组结果
    var same = currentBookings.filter(function (b) { return courseGroupKey(b) === key; });
    if (!same.length && group) same = group.members;
    var title = document.getElementById('courseStudentsTitle');
    if (title) title.textContent = target.courseName + ' · 学员名单';
    var meta = document.getElementById('courseStudentsMeta');
    if (meta) {
        meta.innerHTML = '<div>📅 日期：' + esc(target.bookingDate)
            + '　🕒 时间：' + esc(timeOnly(target.startTime)) + ' - ' + esc(timeOnly(target.endTime)) + '</div>'
            + '<div>📍 场地：' + esc(target.roomName)
            + '　🏋️ 教练：<b>' + esc(target.coachName) + '</b>'
            + '　👥 学员：<b>' + same.length + '</b> 人</div>';
    }
    var tbody = document.getElementById('courseStudentsBody');
    if (tbody) {
        var html = '';
        var cashierOk = canUseCashierShortcut();
        same.forEach(function (b, i) {
            var tagClass = b.status === '已核销' ? 'tag-on' : (b.status === '已取消' ? 'tag-gray' : '');
            html += '<tr><td>' + (i + 1) + '</td><td>' + esc(b.memberName || '未登记会员') + '</td>'
                + '<td>' + money(b.amount) + '</td>'
                + '<td><span class="tag ' + tagClass + '">' + esc(b.status) + '</span></td>'
                + '<td>' + esc(b.remark || '-') + '</td>'
                + '<td>' + (cashierOk ? '<button type="button" class="btn btn-sm btn-default" onclick="sendBookingToCashier(' + b.id + ')">收银</button>' : '-') + '</td></tr>';
        });
        tbody.innerHTML = html || '<tr><td colspan="6" class="empty-tip">暂无学员</td></tr>';
    }
    openModal('courseStudentsModal');
}

// ==================== 课程页跳转收银 ====================
function canUseCashierShortcut() {
    if (typeof memberRoleCanOperate === 'function') return memberRoleCanOperate();
    var r = window.CURRENT_ROLE || 'staff';
    return r === 'admin' || r === 'staff';
}

// 将会员加入收银台并跳转到前台收银页；courseItem 存在时把课程名称与金额一并加入购物车
function openCashierForMember(m, courseItem) {
    if (!m) return;
    selectedMember = m;
    var added = null;
    if (courseItem) added = addCourseToCart(courseItem);
    renderCart();
    if (typeof closeModal === 'function') {
        closeModal('courseStudentsModal');
        closeModal('courseStatusModal');
    }
    switchPage('main');
    if (added) {
        toast('已将课程「' + added.name + '」' + money(added.price) + ' 和会员「' + m.name + '」加入收银台', 'success');
    } else {
        toast('已将会员「' + m.name + '」加入收银台，可直接收款', 'success');
    }
}

// 把课程（名称 + 价格）加入收银台购物车；同一预约重复点击只更新名称与价格，不重复添加
function addCourseToCart(course) {
    if (!course || !(Number(course.bookingId) > 0)) return null;
    var bookingId = Number(course.bookingId);
    var name = course.name || ('课程#' + bookingId);
    var price = Number(course.price) || 0;
    var exist = null;
    for (var i = 0; i < cart.length; i++) {
        if (cart[i].type === '课程' && Number(cart[i].id) === bookingId) { exist = cart[i]; break; }
    }
    if (exist) {
        exist.name = name;
        exist.price = price;
        exist.qty = 1;
        exist.meta = course.meta || '';
        return exist;
    }
    var item = {
        type: '课程',
        id: bookingId,
        name: name,
        price: price,
        qty: 1,
        unit: '人',
        meta: course.meta || ''
    };
    cart.push(item);
    return item;
}

// 按会员ID（或姓名兜底）把会员添加到收银台
function sendMemberToCashier(memberId, memberName, courseItem) {
    if (memberId > 0) {
        var m = (typeof findMember === 'function') ? findMember(memberId) : null;
        if (m) { openCashierForMember(m, courseItem); return; }
        apiGet('api2/members?keyword=' + encodeURIComponent(memberName || '')).then(function (list) {
            var found = null;
            (list || []).forEach(function (x) {
                if (Number(x.id) === Number(memberId)) found = x;
            });
            if (found) openCashierForMember(found, courseItem);
            else toast('未找到该会员档案，无法加入收银台', 'error');
        }).catch(showError);
        return;
    }
    var name = (memberName || '').trim();
    if (!name) { toast('该学员未关联会员档案，无法加入收银台', 'info'); return; }
    apiGet('api2/members?keyword=' + encodeURIComponent(name)).then(function (list) {
        var exact = (list || []).filter(function (x) { return (x.name || '').trim() === name; });
        if (exact.length === 1) openCashierForMember(exact[0], courseItem);
        else if (exact.length > 1) toast('存在多位同名会员「' + name + '」，请到会员档案中选择后再收银', 'info');
        else toast('该学员未关联会员档案，无法加入收银台', 'info');
    }).catch(showError);
}

// 课程卡片/学员名单中的“收银”按钮入口：会员 + 课程名称 + 课程金额一起带入收银台
function sendBookingToCashier(bookingId) {
    var b = findBookingById(bookingId);
    if (!b) { toast('未找到该学员的预约记录，请刷新后重试', 'error'); return; }
    if (b.status === '已取消') { toast('该课程预约已取消，无法加入收银台收款', 'error'); return; }
    var dateShort = (b.bookingDate || '').length >= 10 ? (b.bookingDate || '').slice(5) : (b.bookingDate || '');
    var meta = (dateShort ? dateShort + ' ' : '') + timeOnly(b.startTime);
    sendMemberToCashier(b.memberId || 0, (b.memberName || '').trim(), {
        bookingId: b.id,
        name: b.courseName || '课程',
        price: Number(b.amount) || 0,
        meta: meta
    });
}

// ==================== 手动修改预约状态 ====================
var courseStatusBookingId = 0;
var courseStatusPendingOpts = null; // 同名会员二次选择时保留手动改状态参数

function openBookingStatusModal(bookingId) {
    var b = findBookingById(bookingId);
    if (!b) { toast('未找到该预约记录，请刷新后重试', 'error'); return; }
    courseStatusBookingId = bookingId;
    var meta = document.getElementById('courseStatusMeta');
    if (meta) {
        var curTag = b.status === '已核销' ? 'tag-on' : (b.status === '已取消' ? 'tag-gray' : '');
        meta.innerHTML = '<div>👤 会员：<b>' + esc(b.memberName || '未登记会员') + '</b>'
            + '　📚 课程：<b>' + esc(b.courseName) + '</b></div>'
            + '<div>📅 日期：' + esc(b.bookingDate)
            + '　🕒 时间：' + esc(timeOnly(b.startTime)) + ' - ' + esc(timeOnly(b.endTime))
            + '　🏋️ 教练：' + esc(b.coachName) + '</div>'
            + '<div>📍 场地：' + esc(b.roomName)
            + '　💰 金额：' + money(b.amount)
            + '　当前状态：<span class="tag ' + curTag + '">' + esc(b.status) + '</span></div>';
    }
    var radios = document.querySelectorAll('input[name="courseStatusPick"]');
    for (var i = 0; i < radios.length; i++) {
        radios[i].checked = (radios[i].value === b.status);
    }
    var remarkInput = document.getElementById('courseStatusRemark');
    if (remarkInput) remarkInput.value = b.remark || '';
    onBookingStatusPickChange();
    openModal('courseStatusModal');
}

// 切换状态选项时刷新说明与高亮
function onBookingStatusPickChange() {
    var labels = document.querySelectorAll('#courseStatusOptions .course-status-option');
    for (var i = 0; i < labels.length; i++) {
        var input = labels[i].querySelector('input');
        labels[i].className = 'course-status-option' + (input && input.checked ? ' active' : '');
    }
    var selected = document.querySelector('input[name="courseStatusPick"]:checked');
    var b = findBookingById(courseStatusBookingId);
    var tip = document.getElementById('courseStatusTip');
    if (!tip) return;
    var status = selected ? selected.value : '';
    var current = b ? b.status : '';
    var lines = [];
    if (!status) {
        lines.push('<div class="cs-line">请选择要修改的预约状态</div>');
    } else if (status === current) {
        lines.push('<div class="cs-line">当前已是「' + esc(status) + '」，可修改下方备注后保存；如需变更状态请选择其他状态</div>');
    } else if (status === '已核销') {
        lines.push('<div class="cs-line">核销后该课程记为已完成；私教课包次数已在预约时扣减，核销不再重复扣减，也不返还。</div>');
        if (current === '已取消') {
            lines.push('<div class="cs-line warn">⚠️ 该预约当前已取消（已返还次数），改为已核销将重新扣减 1 次私教课包次数，次数不足会失败。</div>');
        }
    } else if (status === '已取消') {
        lines.push('<div class="cs-line">改为已取消后，该会员本场预约记为取消，可再改回已预约。</div>');
        lines.push('<div class="cs-line">私教课包会员将自动返还 1 次剩余次数' + (current === '已核销' ? '（已核销改为已取消同样返还）' : '') + '。</div>');
    } else if (status === '已预约') {
        lines.push('<div class="cs-line">改为已预约后，该会员本场预约恢复为待上课。</div>');
        if (current === '已取消') {
            lines.push('<div class="cs-line warn">⚠️ 该预约已取消（已返还次数），改为已预约将重新扣减 1 次私教课包次数，次数不足会失败。</div>');
        } else if (current === '已核销') {
            lines.push('<div class="cs-line">从已核销改为已预约不扣不返私教课包次数。</div>');
        }
    }
    tip.innerHTML = lines.join('');
}

function saveBookingStatusManual() {
    var b = findBookingById(courseStatusBookingId);
    if (!b) { toast('未找到该预约记录，请刷新后重试', 'error'); closeModal('courseStatusModal'); return; }
    var selected = document.querySelector('input[name="courseStatusPick"]:checked');
    if (!selected) { toast('请选择要修改的预约状态', 'error'); return; }
    var status = selected.value;
    var remarkInput = document.getElementById('courseStatusRemark');
    var remark = remarkInput ? remarkInput.value.trim() : '';
    if (remark.length > 255) { toast('备注最多 255 个字符', 'error'); return; }
    var oldRemark = (b.remark || '').trim();
    var statusChanged = status !== b.status;
    var remarkChanged = remark !== oldRemark;
    if (!statusChanged && !remarkChanged) { toast('预约状态与备注均未变化', 'info'); return; }
    var tip = '';
    if (statusChanged) {
        tip = '确认将「' + b.courseName + '」· ' + (b.memberName || '未登记会员')
            + ' 的预约状态从「' + b.status + '」改为「' + status + '」？';
        if (status === '已核销') {
            if (b.status === '已取消') tip += '\n该预约已取消（已返还次数），恢复核销将重新扣减 1 次私教课包次数。';
            else tip += '\n私教课包次数已在预约时扣减，核销不再重复扣减、也不返还。';
        }
        if (status === '已取消') tip += '\n私教课包会员将返还 1 次剩余次数。';
        if (status === '已预约' && b.status === '已取消') tip += '\n私教课包会员将重新扣减 1 次剩余次数，次数不足会失败。';
    }
    if (remarkChanged) {
        tip += (tip ? '\n' : '') + '备注：' + (remark ? '「' + remark + '」' : '清空');
    }
    if (!confirm(tip)) return;
    updateBookingStatus(b.id, status, 0, { manual: true, skipConfirm: true, remark: remark });
}

// ==================== 添加一名学员（独立弹窗） ====================
// 从同课学员弹窗进入：不关闭学员名单，新弹窗叠加在上层，添加成功后名单原地刷新
function addStudentFromCourseModal() {
    openCourseAddStudentModal(currentCourseGroupId);
}

function openCourseAddStudentModal(bookingId) {
    var target = findBookingById(bookingId);
    if (!target) { toast('未找到该课程记录', 'error'); return; }
    courseAddStudentBookingId = bookingId;
    courseAddStudentPickedId = 0;
    var meta = document.getElementById('courseAddStudentMeta');
    if (meta) {
        meta.innerHTML = '<div>📚 课程：<b>' + esc(target.courseName) + '</b>'
            + '　🏋️ 教练：<b>' + esc(target.coachName) + '</b>'
            + '　📍 场地：' + esc(target.roomName) + '</div>'
            + '<div>📅 日期：' + esc(target.bookingDate)
            + '　🕒 时间：' + esc(timeOnly(target.startTime)) + ' - ' + esc(timeOnly(target.endTime))
            + '　💰 金额：' + money(target.amount) + '</div>';
    }
    var search = document.getElementById('courseAddStudentSearch');
    if (search) search.value = '';
    var box = document.getElementById('courseAddStudentList');
    if (box) box.innerHTML = '<div class="empty-tip">会员加载中...</div>';
    updateCourseAddStudentHint();
    openModal('courseAddStudentModal');
    apiGet('api/members').then(function (list) {
        courseAddStudentMembers = list || [];
        renderCourseAddStudentCandidates();
    }).catch(function (err) {
        showError(err);
        var box2 = document.getElementById('courseAddStudentList');
        if (box2) box2.innerHTML = '<div class="empty-tip">会员列表加载失败，可直接输入姓名添加</div>';
    });
}

// 当前场次已有学员：已关联会员ID的按ID判断，未关联的历史记录按姓名判断
function courseAddStudentExisting() {
    var ids = {};
    var names = {};
    var target = findBookingById(courseAddStudentBookingId);
    if (!target) return { ids: ids, names: names };
    var key = courseGroupKey(target);
    var same = currentBookings.filter(function (b) { return courseGroupKey(b) === key; });
    if (!same.length) {
        var group = findCourseGroupForBooking(courseAddStudentBookingId);
        same = group ? group.members : same;
    }
    same.forEach(function (b) {
        if (b.memberId && b.memberId > 0) ids[b.memberId] = true;
        else {
            var n = (b.memberName || '').trim();
            if (n) names[n] = true;
        }
    });
    return { ids: ids, names: names };
}

function findCourseAddMember(memberId) {
    var found = null;
    courseAddStudentMembers.forEach(function (m) { if (m.id === memberId) found = m; });
    return found;
}

// 渲染候选会员：已在本课的置灰不可选，其余点击选中；关键字无匹配时可直接按姓名添加未建档学员
function renderCourseAddStudentCandidates() {
    var box = document.getElementById('courseAddStudentList');
    if (!box) return;
    var search = document.getElementById('courseAddStudentSearch');
    var kw = search ? search.value.trim() : '';
    var low = kw.toLowerCase();
    var ex = courseAddStudentExisting();
    var matched = [];
    courseAddStudentMembers.forEach(function (m) {
        var name = (m.name || '').trim();
        if (!name) return;
        var hay = [name, m.memberNo || '', m.phone || '', m.cardType || ''].join(' ').toLowerCase();
        if (low && hay.indexOf(low) < 0) return;
        matched.push(m);
    });
    // 输入内容变化后不再匹配已选会员时，取消选中改按姓名添加
    if (courseAddStudentPickedId > 0) {
        var stillMatched = false;
        matched.forEach(function (m) { if (m.id === courseAddStudentPickedId) stillMatched = true; });
        if (!stillMatched) courseAddStudentPickedId = 0;
    }
    var html = '';
    matched.forEach(function (m) {
        var name = (m.name || '').trim();
        var existing = ex.ids[m.id] === true || ex.names[name] === true;
        var picked = courseAddStudentPickedId === m.id;
        var cardType = m.cardType || '';
        var cardTag = '';
        if (cardType === '私教课包') cardTag = ' <span class="tag tag-warn">私教课包</span>';
        else if (cardType === '次卡') cardTag = ' <span class="tag tag-on">次卡</span>';
        if (existing) {
            html += '<div class="pick-item pick-disabled">'
                + '<span class="pick-name">' + esc(name) + cardTag + '</span>'
                + '<span class="pick-sub">' + esc(m.memberNo || '') + ' · ' + esc(m.phone || '未留电话') + '</span>'
                + '<span class="tag tag-gray">已在本课</span>'
                + '</div>';
            return;
        }
        var times = Number(m.remainingTimes) || 0;
        var timesText = cardType === '私教课包'
            ? '<span class="' + (times > 0 ? 'remain-ok' : 'remain-zero') + '">剩余 ' + times + ' 次</span>'
            : '<span class="remain-na">' + esc(cardType || '未办卡') + '</span>';
        html += '<div class="pick-item' + (picked ? ' selected' : '') + '" onclick="pickCourseAddStudent(' + m.id + ')">'
            + '<span class="pick-name">' + esc(name) + cardTag + '</span>'
            + '<span class="pick-sub">' + esc(m.memberNo || '') + ' · ' + esc(m.phone || '未留电话') + '</span>'
            + '<span class="pick-times">' + timesText + '</span>'
            + (picked ? '<span class="tag tag-on">已选</span>' : '')
            + '</div>';
    });
    if (!html) {
        html = '<div class="empty-tip">'
            + (kw ? '没有匹配的会员，可直接按姓名「' + esc(kw) + '」添加未建档学员'
                : '暂无可添加的会员，可直接在输入框输入姓名添加')
            + '</div>';
    }
    box.innerHTML = html;
    updateCourseAddStudentHint();
}

// 点击候选会员：选中并把姓名回填到输入框
function pickCourseAddStudent(memberId) {
    var m = findCourseAddMember(memberId);
    if (!m) return;
    var search = document.getElementById('courseAddStudentSearch');
    if (search) search.value = (m.name || '').trim();
    courseAddStudentPickedId = memberId;
    renderCourseAddStudentCandidates();
}

function updateCourseAddStudentHint() {
    var hint = document.getElementById('courseAddStudentHint');
    if (!hint) return;
    var sel = courseAddStudentPickedId > 0 ? findCourseAddMember(courseAddStudentPickedId) : null;
    if (sel) {
        var cardType = sel.cardType || '未办卡';
        var extra = '';
        if (cardType === '私教课包') extra = '，剩余 ' + (Number(sel.remainingTimes) || 0) + ' 次';
        else if (cardType === '次卡') extra = '';
        hint.innerHTML = '已选择：<b>' + esc((sel.name || '').trim()) + '</b>（'
            + esc(sel.memberNo || '') + (esc(cardType) ? '，' + esc(cardType) : '') + esc(extra) + '）';
        return;
    }
    var search = document.getElementById('courseAddStudentSearch');
    var kw = search ? search.value.trim() : '';
    hint.innerHTML = kw
        ? '将按姓名「<b>' + esc(kw) + '</b>」添加'
        : '';
}

// 提交添加一名学员：选中会员按会员ID提交，否则按输入姓名提交
function saveCourseAddStudent() {
    if (!courseAddStudentBookingId) { toast('未找到目标课程场次', 'error'); return; }
    var search = document.getElementById('courseAddStudentSearch');
    var name = search ? search.value.trim() : '';
    var picked = courseAddStudentPickedId > 0 ? findCourseAddMember(courseAddStudentPickedId) : null;
    var displayName = picked ? (picked.name || '').trim() : name;
    var params = { bookingId: courseAddStudentBookingId };
    if (picked) params.memberIds = String(picked.id);
    else if (name) params.memberNames = name;
    else { toast('请选择会员或输入学员姓名', 'error'); return; }
    apiPost('api/bookings/batch-add', params).then(function (res) {
        if (!res.success) { toast(res.error || '添加学员失败', 'error'); return; }
        var added = res.added || 0;
        closeModal('courseAddStudentModal');
        if (added > 0) {
            toast('已添加学员：' + displayName, 'success');
        } else {
            toast((res.skippedNames || displayName) + ' 已在本课中，未重复添加', 'error');
        }
        loadSchedule(true).then(function () {
            var studentsModal = document.getElementById('courseStudentsModal');
            if (studentsModal && studentsModal.classList.contains('show') && currentCourseGroupId) {
                openCourseStudents(currentCourseGroupId);
            }
        });
        loadDashboard(true);
        refreshMemberRecordsIfOpen();
    }).catch(showError);
}

// 从同课学员弹窗进入批量添加
function batchAddFromCourseModal() {
    var id = currentCourseGroupId;
    closeModal('courseStudentsModal');
    openBatchAddModal(id);
}

// 预填排课弹窗：为已有课程场次添加一名学员（同课程同教练同场地同时间）
function openCourseStudentModal(bookingId) {
    var target = findBookingById(bookingId);
    if (!target) { toast('未找到该课程记录', 'error'); return; }
    openBookingModal(target.roomId);
    document.getElementById('bookingRoom').value = String(target.roomId);
    document.getElementById('bookingCourse').value = target.courseName;
    document.getElementById('bookingCoach').value = target.coachName;
    document.getElementById('bookingMemberName').value = '';
    document.getElementById('bookingMemberId').value = '0';
    document.getElementById('bookingAmount').value = target.amount;
    document.getElementById('bookingDate').value = target.bookingDate;
    document.getElementById('bookingStart').value = timeOnly(target.startTime);
    document.getElementById('bookingEnd').value = timeOnly(target.endTime);
    document.getElementById('bookingRemark').value = target.remark || '';
    document.getElementById('bookingMemberName').focus();
}

// ==================== 会员课程查询 ====================
var memberCourseSearchTimer = null; // 输入即查（防抖）
var memberCourseActiveTokens = [];  // 当前查询关键词拆分结果（用于高亮）

// 拆分模糊查询关键词：空格（含全角）、逗号、顿号、分号分隔，去重
function memberCourseTokens(kw) {
    var raw = String(kw == null ? '' : kw).toLowerCase();
    var seen = {};
    var out = [];
    raw.split(/[\s\u3000,，、;；]+/).forEach(function (t) {
        t = t.trim();
        if (t && !seen[t]) {
            seen[t] = true;
            out.push(t);
        }
    });
    return out;
}

// 模糊命中高亮：优先连续命中，未连续命中时按字符顺序高亮（与后端模糊规则一致）
function highlightMemberKw(text, tokens) {
    var raw = String(text == null ? '' : text);
    if (!tokens || !tokens.length) return esc(raw);
    var low = raw.toLowerCase();
    var marks = {};
    tokens.forEach(function (t) {
        if (!t) return;
        var from = 0, found = false, idx;
        while ((idx = low.indexOf(t, from)) >= 0) {
            for (var k = idx; k < idx + t.length; k++) marks[k] = true;
            from = idx + t.length;
            found = true;
        }
        if (!found && t.length >= 2) {
            var p = 0, positions = [];
            for (var i = 0; i < low.length && p < t.length; i++) {
                if (low.charAt(i) === t.charAt(p)) {
                    positions.push(i);
                    p++;
                }
            }
            if (p === t.length) {
                positions.forEach(function (pos) { marks[pos] = true; });
            }
        }
    });
    var out = '';
    var i = 0;
    while (i < raw.length) {
        if (marks[i]) {
            var j = i;
            while (j < raw.length && marks[j]) j++;
            out += '<mark class="kw-hit">' + esc(raw.slice(i, j)) + '</mark>';
            i = j;
        } else {
            out += esc(raw.charAt(i));
            i++;
        }
    }
    return out;
}

// 输入即查：停止输入约 300ms 后自动查询
function scheduleMemberCourseSearch() {
    if (memberCourseSearchTimer) clearTimeout(memberCourseSearchTimer);
    memberCourseSearchTimer = setTimeout(function () {
        memberCourseSearchTimer = null;
        loadMemberCourse();
    }, 300);
}

function clearMemberCourseKeyword() {
    var kwInput = document.getElementById('memberCourseKeyword');
    if (kwInput) kwInput.value = '';
    loadMemberCourse();
}

function resetMemberCourseQuery() {
    var kwInput = document.getElementById('memberCourseKeyword');
    if (kwInput) kwInput.value = '';
    var filterInput = document.getElementById('memberCourseCardFilter');
    if (filterInput) filterInput.value = '';
    var onlyInput = document.getElementById('memberCourseOnlyBooked');
    if (onlyInput) onlyInput.checked = false;
    loadMemberCourse();
}

function loadMemberCourse(keepPage) {
    if (memberCourseSearchTimer) {
        clearTimeout(memberCourseSearchTimer);
        memberCourseSearchTimer = null;
    }
    var kwInput = document.getElementById('memberCourseKeyword');
    var keyword = kwInput ? kwInput.value.trim() : '';
    var onlyInput = document.getElementById('memberCourseOnlyBooked');
    var onlyBooked = onlyInput && onlyInput.checked ? '1' : '0';
    var filterInput = document.getElementById('memberCourseCardFilter');
    var cardFilter = filterInput ? filterInput.value : '';
    if (!keepPage) pagerReset('memberCourse');
    clearPager('memberCoursePager');
    var tbody = document.getElementById('memberCourseBody');
    if (tbody) tbody.innerHTML = '<tr><td colspan="6" class="empty-tip">查询中...</td></tr>';
    return apiGet('api/bookings/members?keyword=' + encodeURIComponent(keyword)
        + '&onlyBooked=' + onlyBooked + '&cardFilter=' + encodeURIComponent(cardFilter))
        .then(function (list) {
            memberCourseList = list || [];
            renderMemberCourse();
        }).catch(function (err) {
            showError(err);
            memberCourseList = [];
            renderMemberCourseSummary();
            if (tbody) tbody.innerHTML = '<tr><td colspan="6" class="empty-tip">会员课程加载失败</td></tr>';
            clearPager('memberCoursePager');
        });
}

function renderMemberCourseSummary() {
    var box = document.getElementById('memberCourseSummary');
    if (!box) return;
    var kwInput = document.getElementById('memberCourseKeyword');
    var kw = kwInput ? kwInput.value.trim() : '';
    var tokens = memberCourseTokens(kw);
    var list = memberCourseList || [];
    if (!list.length) {
        box.innerHTML = kw
            ? '没有匹配「' + esc(kw) + '」的会员或课程，可尝试减少关键词、使用部分文字或切换筛选条件'
            : '暂无符合条件的会员';
        return;
    }
    var matchedBookings = 0;
    var totalBookings = 0;
    list.forEach(function (m) {
        // 列表不显示已核销课程，统计口径与列表保持一致
        var visible = (m.bookings || []).filter(function (b) { return b.status !== '已核销'; });
        matchedBookings += visible.length;
        totalBookings += kw && m.totalBookingCount != null ? Number(m.totalBookingCount) : visible.length;
    });
    var html = '共 <b>' + list.length + '</b> 位会员，'
        + (kw ? '匹配课程 <b>' + matchedBookings + '</b> 门' + (totalBookings > matchedBookings ? '（所选课程累计 ' + totalBookings + ' 门）' : '')
            : '合计所报课程 <b>' + totalBookings + '</b> 门');
    if (tokens.length) {
        html += '<span class="mc-kw-tip">关键词：' + highlightMemberKw(kw, tokens) + '（多个关键词需同时满足）</span>';
    }
    box.innerHTML = html;
}

function renderMemberCourse() {
    var tbody = document.getElementById('memberCourseBody');
    if (!tbody) return;
    var kwInput = document.getElementById('memberCourseKeyword');
    var kw = kwInput ? kwInput.value.trim() : '';
    var tokens = memberCourseTokens(kw);
    memberCourseActiveTokens = tokens;
    renderMemberCourseSummary();
    if (!memberCourseList.length) {
        tbody.innerHTML = '<tr><td colspan="6" class="empty-tip">'
            + (kw ? '没有匹配「' + esc(kw) + '」的会员或课程' : '没有符合条件的会员')
            + '</td></tr>';
        clearPager('memberCoursePager');
        return;
    }
    renderPager('memberCoursePager', 'memberCourse', memberCourseList.length, renderMemberCourse);
    var rows = pagerSlice('memberCourse', memberCourseList);
    var html = '';
    rows.forEach(function (m) {
        var isMember = m.isMember !== false;
        var idx = memberCourseList.indexOf(m);
        var cardType = m.cardType || '';
        var privateCard = m.privateCourse === true || cardType === '私教课包';
        var timesCard = m.timesCard === true || cardType === '次卡';
        // 仅私教课包计入课程次数；次卡仅用于入场，不显示课程剩余次数
        var remainHtml;
        if (privateCard) {
            var times = Number(m.remainingTimes) || 0;
            remainHtml = times > 0
                ? '<b class="remain-ok">' + times + ' 次</b>'
                : '<b class="remain-zero">0 次（已用完）</b>';
        } else if (timesCard) {
            remainHtml = '<span class="remain-na" title="次卡仅用于入场核销">—</span>';
        } else {
            remainHtml = '<span class="remain-na" title="非私教课包会员">—</span>';
        }
        var nameHtml = '<a class="member-link" href="javascript:void(0)" title="点击查看该会员所报课程"'
            + ' onclick="openMemberCourses(' + idx + ')"><b>' + highlightMemberKw(m.name, tokens) + '</b></a>';
        if (!isMember) nameHtml += ' <span class="tag tag-gray">未建档</span>';
        else if (privateCard) nameHtml += ' <span class="tag tag-warn">私教课包</span>';
        else if (timesCard) nameHtml += ' <span class="tag tag-on">次卡</span>';
        var sub = isMember
            ? highlightMemberKw(m.memberNo, tokens) + ' · ' + highlightMemberKw(m.phone || '未留电话', tokens)
            : '未在会员表登记（仅课程记录）';
        var allBookings = m.bookings || [];
        // 已核销的课程不在列表显示（弹窗中仍可查看全部课程）
        var bookings = allBookings.filter(function (b) { return b.status !== '已核销'; });
        var totalCount = m.totalBookingCount != null ? Number(m.totalBookingCount) : allBookings.length;
        var keywordFiltered = totalCount > allBookings.length;
        var courseHtml = '';
        if (!bookings.length) {
            if (allBookings.length) {
                courseHtml = '<span class="remain-na" title="已核销的课程不在列表中显示，点击会员姓名可查看全部课程">暂无待上课程</span>';
            } else {
                courseHtml = '<span class="remain-na">暂未选择课程</span>';
            }
        } else {
            // 多门课程只展示最近一门（已核销不显示），其余隐藏，点击查看全部时以弹窗展示
            var first = bookings[0];
            var tagClass = first.status === '已取消' ? 'tag-gray' : '';
            courseHtml += '<span class="ci">' + highlightMemberKw(first.bookingDate, tokens) + ' '
                + highlightMemberKw(timeOnly(first.startTime), tokens) + '-'
                + highlightMemberKw(timeOnly(first.endTime), tokens)
                + ' · <b>' + highlightMemberKw(first.courseName, tokens) + '</b>'
                + ' · 教练 ' + highlightMemberKw(first.coachName, tokens)
                + ' · ' + highlightMemberKw(first.roomName, tokens)
                + ' <span class="tag ' + tagClass + '">' + highlightMemberKw(first.status, tokens) + '</span></span>';
            if (keywordFiltered) {
                courseHtml += '<button type="button" class="btn btn-sm btn-default course-more-btn" onclick="openMemberCourses(' + idx + ')">'
                    + '查看匹配的 ' + bookings.length + ' 门（共 ' + totalCount + ' 门）</button>';
            } else if (bookings.length > 1) {
                courseHtml += '<button type="button" class="btn btn-sm btn-default course-more-btn" onclick="openMemberCourses(' + idx + ')">'
                    + '另有 ' + (bookings.length - 1) + ' 门课程 · 查看全部</button>';
            }
        }
        var countHtml = keywordFiltered
            ? '<b>' + bookings.length + '</b><div class="member-sub">共 ' + totalCount + ' 门</div>'
            : '<span title="不含已核销课程">' + bookings.length + '</span>';
        html += '<tr>'
            + '<td>' + nameHtml + '<div class="member-sub">' + sub + '</div></td>'
            + '<td>' + highlightMemberKw(isMember ? (m.cardType || '未办卡') : '—', tokens) + '</td>'
            + '<td>' + remainHtml + '</td>'
            + '<td>' + highlightMemberKw(isMember ? (m.expireDate || '-') : '—', tokens) + '</td>'
            + '<td><div class="course-list">' + courseHtml + '</div></td>'
            + '<td>' + countHtml + '</td>'
            + '</tr>';
    });
    tbody.innerHTML = html;
}

// 点击会员查看其所报的全部课程（弹窗内置 3 条/页分页与模糊搜索）
var memberCoursesCurrent = null;       // 当前查看的会员
var memberCoursesSearchTimer = null;   // 弹窗内输入即查（防抖）

function memberCoursesKeywordRaw() {
    var input = document.getElementById('memberCoursesKeyword');
    return input ? input.value.trim() : '';
}

function memberCoursesTokens() {
    return memberCourseTokens(memberCoursesKeywordRaw());
}

// 单个字段模糊匹配：包含匹配；文字字段还支持按字符顺序跳字（如 拳击→拳击基础、增私→增肌私教）
function fuzzyFieldMatch(text, token, allowSubseq) {
    if (text == null || token == null) return false;
    var raw = String(text).toLowerCase().trim();
    var tk = String(token).toLowerCase().trim();
    if (!tk) return false;
    if (raw === tk) return true;
    var norm = raw.replace(/[\s\u3000\-_/·.]+/g, '');
    var ntk = tk.replace(/[\s\u3000\-_/·.]+/g, '');
    if (!ntk) return false;
    if (norm.indexOf(ntk) >= 0) return true;
    if (allowSubseq && ntk.length >= 2) {
        var i = 0;
        for (var j = 0; j < norm.length && i < ntk.length; j++) {
            if (norm.charAt(j) === ntk.charAt(i)) i++;
        }
        return i === ntk.length;
    }
    return false;
}

// 一条课程记录是否命中所有关键词（日期/时间/课程/教练/场地/状态/备注）
function memberBookingMatchesTokens(b, tokens) {
    if (!tokens || !tokens.length) return true;
    var fields = [
        [b.bookingDate, false],
        [timeOnly(b.startTime), false],
        [timeOnly(b.endTime), false],
        [b.courseName, true],
        [b.coachName, true],
        [b.roomName, true],
        [b.status, false],
        [b.remark || '', true]
    ];
    for (var i = 0; i < tokens.length; i++) {
        var t = tokens[i];
        var hit = false;
        for (var j = 0; j < fields.length; j++) {
            if (fuzzyFieldMatch(fields[j][0], t, fields[j][1])) {
                hit = true;
                break;
            }
        }
        if (!hit) return false;
    }
    return true;
}

function filteredMemberCourses(m, tokens) {
    var bookings = (m && m.bookings) ? m.bookings : [];
    if (!tokens || !tokens.length) return bookings.slice();
    return bookings.filter(function (b) { return memberBookingMatchesTokens(b, tokens); });
}

// 输入即查：停止输入约 300ms 后自动筛选并回到第一页
function scheduleMemberCoursesSearch() {
    if (memberCoursesSearchTimer) clearTimeout(memberCoursesSearchTimer);
    memberCoursesSearchTimer = setTimeout(function () {
        memberCoursesSearchTimer = null;
        filterMemberCourses();
    }, 300);
}

function filterMemberCourses() {
    if (memberCoursesSearchTimer) {
        clearTimeout(memberCoursesSearchTimer);
        memberCoursesSearchTimer = null;
    }
    pagerReset('memberCourses');
    renderMemberCoursesModal();
}

function clearMemberCoursesKeyword() {
    var input = document.getElementById('memberCoursesKeyword');
    if (input) input.value = '';
    filterMemberCourses();
}

function resetMemberCoursesSearch() {
    var input = document.getElementById('memberCoursesKeyword');
    if (input) input.value = '';
    pagerReset('memberCourses');
    renderMemberCoursesModal();
}

function openMemberCourses(idx) {
    var m = memberCourseList[idx];
    if (!m) { toast('未找到该会员信息', 'error'); return; }
    memberCoursesCurrent = m;
    if (memberCoursesSearchTimer) {
        clearTimeout(memberCoursesSearchTimer);
        memberCoursesSearchTimer = null;
    }
    var kwInput = document.getElementById('memberCoursesKeyword');
    if (kwInput) kwInput.value = '';
    pagerReset('memberCourses');
    var title = document.getElementById('memberCoursesTitle');
    if (title) title.textContent = m.name + ' · 所报课程';
    renderMemberCoursesModal();
    openModal('memberCoursesModal');
}

function renderMemberCoursesModal() {
    var m = memberCoursesCurrent;
    if (!m) return;
    var tokens = memberCoursesTokens();
    var isMember = m.isMember !== false;
    var meta = document.getElementById('memberCoursesMeta');
    if (meta) {
        meta.innerHTML = '<div>👤 会员：<b>' + highlightMemberKw(m.name, tokens) + '</b>'
            + (isMember ? '　🆔 ' + highlightMemberKw(m.memberNo, tokens) : '　<span class="tag tag-gray">未建档</span>') + '</div>'
            + '<div>📱 电话：' + highlightMemberKw(isMember ? (m.phone || '未留电话') : '—', tokens)
            + '　💳 卡类型：' + highlightMemberKw(isMember ? (m.cardType || '未办卡') : '—', tokens)
            + '　⭐ 私教剩余次数：' + (m.privateCourse === true || (isMember && m.cardType === '私教课包')
                ? (Number(m.remainingTimes) || 0) + ' 次' : '—') + '</div>'
            + '<div>📅 卡到期日：' + highlightMemberKw(isMember ? (m.expireDate || '-') : '—', tokens) + '</div>';
    }
    var all = m.bookings || [];
    var totalCount = m.totalBookingCount != null ? Number(m.totalBookingCount) : all.length;
    var list = filteredMemberCourses(m, tokens);
    var summary = document.getElementById('memberCoursesSummary');
    if (summary) {
        var wait = 0, done = 0, cancel = 0;
        all.forEach(function (b) {
            if (b.status === '已核销') done++;
            else if (b.status === '已取消') cancel++;
            else wait++;
        });
        summary.innerHTML = '共 <b>' + all.length + '</b> 门课程：'
            + '<span class="tag">已预约 ' + wait + '</span> '
            + '<span class="tag tag-on">已核销 ' + done + '</span> '
            + '<span class="tag tag-gray">已取消 ' + cancel + '</span>'
            + (totalCount > all.length
                ? '<span class="mc-filter-tip">已按「' + esc(memberCourseKeywordText()) + '」筛选，该会员所选课程共 ' + totalCount + ' 门</span>'
                : '');
    }
    var tip = document.getElementById('memberCoursesFilterTip');
    if (tip) {
        if (tokens.length) {
            tip.innerHTML = '匹配 <b>' + list.length + '</b> / 共 ' + all.length + ' 门（每页 3 条）';
        } else if (all.length) {
            tip.textContent = '每页 3 条，共 ' + all.length + ' 门';
        } else {
            tip.textContent = '';
        }
    }
    var tbody = document.getElementById('memberCoursesBody');
    var pager = document.getElementById('memberCoursesPager');
    if (!tbody) return;
    if (!list.length) {
        tbody.innerHTML = '<tr><td colspan="8" class="empty-tip">'
            + (tokens.length ? '没有匹配「' + esc(memberCoursesKeywordRaw()) + '」的课程' : '该会员暂未选择课程')
            + '</td></tr>';
        if (pager) pager.innerHTML = '';
        return;
    }
    renderPager('memberCoursesPager', 'memberCourses', list.length, function () { renderMemberCoursesModal(); });
    var rows = pagerSlice('memberCourses', list);
    var st = pagerGet('memberCourses');
    var base = (st.page - 1) * st.size;
    var html = '';
    rows.forEach(function (b, i) {
        var tagClass = b.status === '已核销' ? 'tag-on' : (b.status === '已取消' ? 'tag-gray' : '');
        html += '<tr><td>' + (base + i + 1) + '</td>'
            + '<td>' + highlightMemberKw(b.bookingDate, tokens) + '</td>'
            + '<td>' + highlightMemberKw(timeOnly(b.startTime), tokens) + ' - ' + highlightMemberKw(timeOnly(b.endTime), tokens) + '</td>'
            + '<td>' + highlightMemberKw(b.courseName, tokens) + '</td>'
            + '<td>' + highlightMemberKw(b.coachName, tokens) + '</td>'
            + '<td>' + highlightMemberKw(b.roomName, tokens) + '</td>'
            + '<td><span class="tag ' + tagClass + '">' + highlightMemberKw(b.status, tokens) + '</span></td>'
            + '<td>' + highlightMemberKw(b.remark || '-', tokens) + '</td></tr>';
    });
    tbody.innerHTML = html;
}

function memberCourseKeywordText() {
    var input = document.getElementById('memberCourseKeyword');
    return input ? input.value.trim() : '';
}

// ==================== 按场次批量添加学员 ====================
// 打开批量添加弹窗：以某条排课记录所在场次为目标，勾选会员或填写姓名后一次性加入
function openBatchAddModal(bookingId) {
    var target = findBookingById(bookingId);
    if (!target) { toast('未找到该课程记录', 'error'); return; }
    batchAddBookingId = bookingId;
    batchAddPicked = {};
    var meta = document.getElementById('batchAddMeta');
    if (meta) {
        meta.innerHTML = '<div>📚 课程：<b>' + esc(target.courseName) + '</b>'
            + '　🏋️ 教练：<b>' + esc(target.coachName) + '</b>'
            + '　📍 场地：' + esc(target.roomName) + '</div>'
            + '<div>📅 日期：' + esc(target.bookingDate)
            + '　🕒 时间：' + esc(timeOnly(target.startTime)) + ' - ' + esc(timeOnly(target.endTime)) + '</div>';
    }
    var search = document.getElementById('batchAddSearch');
    if (search) search.value = '';
    var extra = document.getElementById('batchAddExtraNames');
    if (extra) extra.value = '';
    var listBox = document.getElementById('batchAddMemberList');
    if (listBox) listBox.innerHTML = '<div class="empty-tip">会员列表加载中...</div>';
    updateBatchAddCount();
    openModal('batchAddModal');
    apiGet('api/members').then(function (list) {
        batchAddMembers = list || [];
        renderBatchAddMembers();
    }).catch(function (err) {
        showError(err);
        if (listBox) listBox.innerHTML = '<div class="empty-tip">会员列表加载失败</div>';
    });
}

// 当前场次已加入的学员姓名（仅统计未关联会员ID的历史记录，已关联ID的按会员ID判断，避免同名会员被误判）
function batchAddExistingNames() {
    var names = {};
    var target = findBookingById(batchAddBookingId);
    if (!target) return names;
    var group = findCourseGroupForBooking(batchAddBookingId);
    var same = group ? group.members
        : currentBookings.filter(function (b) { return courseGroupKey(b) === courseGroupKey(target); });
    same.forEach(function (b) {
        if (b.memberId && b.memberId > 0) return;
        var n = (b.memberName || '').trim();
        if (n) names[n] = true;
    });
    return names;
}

// 当前场次已加入学员的会员ID（与姓名一起判断，避免同名会员被误判或漏判）
function batchAddExistingIds() {
    var ids = {};
    var target = findBookingById(batchAddBookingId);
    if (!target) return ids;
    var group = findCourseGroupForBooking(batchAddBookingId);
    var same = group ? group.members
        : currentBookings.filter(function (b) { return courseGroupKey(b) === courseGroupKey(target); });
    same.forEach(function (b) {
        if (b.memberId && b.memberId > 0) ids[b.memberId] = true;
    });
    return ids;
}

function batchAddMatch(m, kw) {
    if (!kw) return true;
    var hay = [(m.name || ''), (m.memberNo || ''), (m.phone || ''), (m.cardType || '')].join(' ').toLowerCase();
    return hay.indexOf(kw) >= 0;
}

function renderBatchAddMembers() {
    var box = document.getElementById('batchAddMemberList');
    if (!box) return;
    if (!batchAddMembers.length) {
        box.innerHTML = '<div class="empty-tip">暂无可选会员，可在下方直接填写学员姓名</div>';
        return;
    }
    var kwInput = document.getElementById('batchAddSearch');
    var kw = kwInput ? kwInput.value.trim().toLowerCase() : '';
    var existing = batchAddExistingNames();
    var existingIds = batchAddExistingIds();
    var html = '';
    batchAddMembers.forEach(function (m, mi) {
        var name = (m.name || '').trim();
        if (!name || !batchAddMatch(m, kw)) return;
        var isExisting = existing[name] === true || existingIds[m.id] === true;
        var checked = batchAddPicked[m.id] === true ? ' checked' : '';
        var cardType = m.cardType || '';
        var cardTag = '';
        if (cardType === '私教课包') cardTag = ' <span class="tag tag-warn">私教课包</span>';
        else if (cardType === '次卡') cardTag = ' <span class="tag tag-on">次卡</span>';
        var times = Number(m.remainingTimes) || 0;
        var timesText = cardType === '私教课包'
            ? '<span class="' + (times > 0 ? 'remain-ok' : 'remain-zero') + '">剩余 ' + times + ' 次</span>'
            : '<span class="remain-na">' + esc(cardType || '未办卡') + '</span>';
        html += '<label class="pick-item' + (isExisting ? ' pick-disabled' : '') + '">'
            + '<input type="checkbox"' + checked + (isExisting ? ' disabled' : '')
            + ' onchange="toggleBatchAddPick(' + mi + ', this.checked)">'
            + '<span class="pick-name">' + esc(name) + cardTag + '</span>'
            + '<span class="pick-sub">' + esc(m.memberNo || '') + ' · ' + esc(m.phone || '未留电话') + '</span>'
            + '<span class="pick-times">' + timesText + '</span>'
            + (isExisting ? '<span class="tag tag-gray">已在本课</span>' : '')
            + '</label>';
    });
    box.innerHTML = html || '<div class="empty-tip">没有匹配的会员，可在下方直接填写学员姓名</div>';
}

function toggleBatchAddPick(memberIdx, checked) {
    var m = batchAddMembers[memberIdx];
    if (!m) return;
    var name = (m.name || '').trim();
    if (!name) return;
    // 以会员ID为键，提交时不会因同名而混淆
    if (checked) batchAddPicked[m.id] = name;
    else delete batchAddPicked[m.id];
    updateBatchAddCount();
}

// 全选当前搜索结果 / 清空勾选（已在本课中的会员不参与全选）
function toggleBatchAddAll(on) {
    batchAddPicked = {};
    if (on) {
        var kwInput = document.getElementById('batchAddSearch');
        var kw = kwInput ? kwInput.value.trim().toLowerCase() : '';
        var existing = batchAddExistingNames();
        var existingIds = batchAddExistingIds();
        batchAddMembers.forEach(function (m) {
            var name = (m.name || '').trim();
            if (!name || existing[name] || existingIds[m.id] || !batchAddMatch(m, kw)) return;
            batchAddPicked[m.id] = name;
        });
    }
    renderBatchAddMembers();
    updateBatchAddCount();
}

function updateBatchAddCount() {
    var el = document.getElementById('batchAddCount');
    if (el) el.textContent = '已勾选 ' + Object.keys(batchAddPicked).length + ' 人';
}

// 提交批量添加：勾选的会员按ID提交，手工填写的姓名单独提交（姓名唯一匹配会员时服务端自动关联ID）
function saveBatchAdd() {
    if (!batchAddBookingId) { toast('未找到目标课程场次', 'error'); return; }
    var ids = Object.keys(batchAddPicked);
    var extra = document.getElementById('batchAddExtraNames');
    var names = [];
    if (extra && extra.value.trim()) names.push(extra.value.trim());
    if (!ids.length && !names.length) { toast('请勾选会员或填写要添加的学员姓名', 'error'); return; }
    apiPost('api/bookings/batch-add', {
        bookingId: batchAddBookingId,
        memberIds: ids.join(','),
        memberNames: names.join('\n')
    })
        .then(function (res) {
            if (!res.success) {
                toast(res.error || '批量添加失败', 'error');
                return;
            }
            var msg = '成功添加 ' + (res.added || 0) + ' 名学员';
            if (res.skipped) {
                msg += '，跳过 ' + res.skipped + ' 人' + (res.skippedNames ? '（' + res.skippedNames + '）' : '');
            }
            toast(msg, (res.added || 0) > 0 ? 'success' : 'error');
            closeModal('batchAddModal');
            loadSchedule(true);
            refreshMemberRecordsIfOpen();
        }).catch(showError);
}
