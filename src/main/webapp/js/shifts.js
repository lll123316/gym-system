// ==================== 员工排班 ====================
function loadShifts(keepPage) {
    var tbody = document.getElementById('shiftTableBody');
    if (!keepPage) pagerReset('shifts');
    if (tbody) tbody.innerHTML = '<tr><td colspan="6" class="empty-tip">加载中...</td></tr>';
    clearPager('shiftPager');
    var keywordInput = document.getElementById('shiftSearchInput');
    var keyword = keywordInput ? keywordInput.value.trim() : '';
    var url = 'api/workshifts' + (keyword ? '?keyword=' + encodeURIComponent(keyword) : '');
    return apiGet(url).then(function (list) {
        shiftList = list || [];
        renderShiftTable();
    }).catch(function (err) {
        showError(err);
        if (tbody) tbody.innerHTML = '<tr><td colspan="6" class="empty-tip">排班加载失败</td></tr>';
        clearPager('shiftPager');
    });
}

function resetShiftSearch() {
    var keywordInput = document.getElementById('shiftSearchInput');
    if (keywordInput) keywordInput.value = '';
    loadShifts();
}

/**
 * 实时计算排班状态：
 * 1. 历史排班的日期统一实时显示为当天，状态按当前时间自动计算——
 *    上班时间内显示"在岗"，下班后显示"已下班"，上班前显示"未开始"；
 * 2. 若管理员提前一天将下一天的排班状态设为"休息/已下班"等（shiftDate 不小于今天），
 *    则当天以管理员设定的状态为准，不做自动覆盖；
 * 3. 管理员未特别设置（状态为"在岗"）时，一律按当天当前时间自动计算。
 */
function resolveShiftStatus(s) {
    var today = todayStr();
    var shiftDate = s.shiftDate || today;
    // 管理员为今天设定的特殊状态优先（如"休息"）
    if (shiftDate === today && s.status && s.status !== '在岗') return s.status;
    // 非今天的排班：未来未开始、历史已结束
    if (shiftDate > today) return '未开始';
    if (shiftDate < today) return '已结束';
    var now = new Date();
    var pad = function (n) { return ('0' + n).slice(-2); };
    var cur = pad(now.getHours()) + ':' + pad(now.getMinutes());
    var start = timeOnly(s.startTime);
    var end = timeOnly(s.endTime);
    if (cur >= start && cur <= end) return '在岗';
    if (cur > end) return '已下班';
    return '未开始';
}

function renderShiftTable() {
    var tbody = document.getElementById('shiftTableBody');
    if (!tbody) return;
    renderPager('shiftPager', 'shifts', shiftList.length, renderShiftTable);
    if (!shiftList.length) {
        var keywordInput = document.getElementById('shiftSearchInput');
        var keyword = keywordInput ? keywordInput.value.trim() : '';
        tbody.innerHTML = '<tr><td colspan="6" class="empty-tip">'
            + (keyword ? '未找到与「' + esc(keyword) + '」匹配的排班记录' : '暂无排班记录') + '</td></tr>';
        return;
    }
    var today = todayStr();
    var pageRows = pagerSlice('shifts', shiftList);
    var html = '';
    pageRows.forEach(function (s) {
        var status = resolveShiftStatus(s);
        var tagClass = status === '在岗' ? 'tag-on' : (status === '休息' ? 'tag-off' : 'tag-gray');
        // 显示真实排班日期；仅当是今天时才加「今天」标记
        var isToday = s.shiftDate === today;
        var dateHtml = esc(s.shiftDate || today)
            + (isToday ? ' <span class="tag tag-on">今天</span>' : '');
        html += '<tr><td>' + dateHtml + '</td>'
            + '<td>' + esc(s.staffName) + '</td>'
            + '<td>' + esc(s.position || '-') + '</td>'
            + '<td>' + esc(timeOnly(s.startTime)) + ' - ' + esc(timeOnly(s.endTime)) + '</td>'
            + '<td><span class="tag ' + tagClass + '">' + esc(status) + '</span></td>'
            + '<td><button class="btn btn-sm btn-default" onclick="showShiftModal(' + s.id + ')">编辑</button> '
            + '<button class="btn btn-sm btn-danger" onclick="deleteShift(' + s.id + ')">删除</button></td></tr>';
    });
    tbody.innerHTML = html;
}

// 每秒检测是否跨天，跨天后立即刷新日期与在岗状态；同一日期内每30秒重算一次状态
var shiftRenderDate = todayStr();
var shiftTickCount = 0;
setInterval(function () {
    if (currentPage !== 'shift' || !shiftList.length) return;
    shiftTickCount++;
    var today = todayStr();
    if (today !== shiftRenderDate || shiftTickCount >= 30) {
        shiftRenderDate = today;
        shiftTickCount = 0;
        renderShiftTable();
    }
}, 1000);

function showShiftModal(id) {
    var shift = null;
    if (id) {
        for (var i = 0; i < shiftList.length; i++) {
            if (Number(shiftList[i].id) === Number(id)) { shift = shiftList[i]; break; }
        }
    }
    document.getElementById('shiftModalTitle').textContent = shift ? '编辑排班' : '新增排班';
    document.getElementById('shiftId').value = shift ? shift.id : '0';
    document.getElementById('shiftEmployee').value = shift ? shift.staffName : '';
    document.getElementById('shiftPosition').value = shift && shift.position ? shift.position : '前台';
    // 历史排班编辑时日期默认为当天（与列表显示一致）；预排的未来日期保留原日期
    var today = todayStr();
    document.getElementById('shiftDate').value = shift
        ? (shift.shiftDate && shift.shiftDate > today ? shift.shiftDate : today)
        : today;
    document.getElementById('shiftStatus').value = shift && shift.status ? shift.status : '在岗';
    document.getElementById('shiftStart').value = shift ? timeOnly(shift.startTime) : '09:00';
    document.getElementById('shiftEnd').value = shift ? timeOnly(shift.endTime) : '18:00';
    document.getElementById('shiftRemark').value = shift && shift.remark ? shift.remark : '';
    openModal('shiftModal');
    document.getElementById('shiftEmployee').focus();
}

function saveShift() {
    var id = Number(document.getElementById('shiftId').value);
    var params = {
        staffName: document.getElementById('shiftEmployee').value.trim(),
        position: document.getElementById('shiftPosition').value,
        shiftDate: document.getElementById('shiftDate').value,
        status: document.getElementById('shiftStatus').value,
        startTime: document.getElementById('shiftStart').value,
        endTime: document.getElementById('shiftEnd').value,
        remark: document.getElementById('shiftRemark').value.trim()
    };
    if (!params.staffName) { toast('请填写员工姓名', 'error'); return; }
    if (!params.shiftDate) { toast('请选择排班日期', 'error'); return; }
    if (!params.startTime || !params.endTime || params.startTime >= params.endTime) {
        toast('请填写正确的班次时间', 'error');
        return;
    }
    if (id) {
        params.id = id;
        params.action = 'update';
    }
    apiPost('api/workshifts', params).then(function (res) {
        if (res.success) {
            toast(id ? '排班已更新' : '排班已添加', 'success');
            closeModal('shiftModal');
            loadShifts(true);
        } else {
            toast('排班保存失败', 'error');
        }
    }).catch(showError);
}

function deleteShift(id) {
    if (!confirm('确认删除该排班记录？')) return;
    apiPost('api/workshifts', { action: 'delete', id: id }).then(function (res) {
        if (res.success) {
            toast('排班已删除', 'success');
            loadShifts(true);
        } else {
            toast('删除失败', 'error');
        }
    }).catch(showError);
}
