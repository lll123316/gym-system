// ==================== 线索跟进（CRM） ====================
var leadList = [];
var leadStaffNames = null;
var LEAD_STATUSES = ['新线索', '已联系', '已到店', '体验中', '已成交', '已流失'];

function loadLeads(keepPage) {
    var keyword = (document.getElementById('leadSearchInput') || {}).value || '';
    var status = (document.getElementById('leadStatusFilter') || {}).value || '';
    var due = (document.getElementById('leadDueFilter') || {}).value || '';
    if (!keepPage) pagerReset('leads');
    var tbody = document.getElementById('leadTableBody');
    if (tbody) tbody.innerHTML = '<tr><td colspan="8" class="empty-tip">加载中...</td></tr>';
    clearPager('leadPager');
    var url = 'api2/leads?keyword=' + encodeURIComponent(keyword.trim())
        + '&status=' + encodeURIComponent(status) + '&due=' + encodeURIComponent(due);
    return apiGet(url).then(function (list) {
        leadList = list || [];
        renderLeadStats(leadList);
        renderLeadTable(leadList);
    }).catch(function (err) {
        showError(err);
        if (tbody) tbody.innerHTML = '<tr><td colspan="8" class="empty-tip">线索加载失败</td></tr>';
    });
}

function renderLeadStats(list) {
    var box = document.getElementById('leadStats');
    if (!box) return;
    var byStatus = {};
    var overdue = 0, dueToday = 0;
    var today = typeof todayStr === 'function' ? todayStr() : '';
    (list || []).forEach(function (l) {
        byStatus[l.status] = (byStatus[l.status] || 0) + 1;
        if (l.overdue) overdue++;
        var nt = String(l.nextFollowTime || '');
        if (nt && !l.overdue && nt.substring(0, 10) === today && l.status !== '已成交' && l.status !== '已流失') dueToday++;
    });
    var html = '';
    html += '<div class="stat-card blue"><div class="label">线索总数</div><div class="num">' + (list || []).length + '</div></div>';
    html += '<div class="stat-card orange"><div class="label">待跟进</div><div class="num">' + ((byStatus['新线索'] || 0) + (byStatus['已联系'] || 0) + (byStatus['已到店'] || 0) + (byStatus['体验中'] || 0)) + '</div></div>';
    html += '<div class="stat-card red"><div class="label">超时未跟进</div><div class="num">' + overdue + '</div></div>';
    html += '<div class="stat-card green"><div class="label">已成交</div><div class="num">' + (byStatus['已成交'] || 0) + '</div></div>';
    box.innerHTML = html;
}

function leadStatusTag(status) {
    if (status === '已成交') return '<span class="tag tag-on">已成交</span>';
    if (status === '已流失') return '<span class="tag tag-off">已流失</span>';
    if (status === '体验中' || status === '已到店') return '<span class="tag tag-warn">' + esc(status) + '</span>';
    return '<span class="tag tag-gray">' + esc(status || '新线索') + '</span>';
}

function leadStatusSelect(l) {
    var html = '<select class="inline-select" onchange="setLeadStatus(' + l.id + ', this.value)" title="修改状态">';
    LEAD_STATUSES.forEach(function (s) {
        html += '<option value="' + s + '"' + (s === l.status ? ' selected' : '') + '>' + s + '</option>';
    });
    return html + '</select>';
}

function fmtDateTimeShort(v) {
    if (!v) return '';
    return String(v).replace('T', ' ').substring(0, 16);
}

function renderLeadTable(list) {
    var tbody = document.getElementById('leadTableBody');
    if (!tbody) return;
    list = list || [];
    renderPager('leadPager', 'leads', list.length, function () { renderLeadTable(leadList); });
    if (!list.length) {
        tbody.innerHTML = '<tr><td colspan="8" class="empty-tip">暂无线索，点击右上角「登记线索」录入</td></tr>';
        return;
    }
    var rows = pagerSlice('leads', list);
    var html = '';
    rows.forEach(function (l) {
        var next = l.nextFollowTime
            ? '<span class="' + (l.overdue ? 'text-red text-bold' : '') + '">' + esc(fmtDateTimeShort(l.nextFollowTime)) + '</span>'
            + (l.overdue ? ' <span class="tag tag-off">超时</span>' : '')
            : '<span class="text-gray">-</span>';
        var last = l.lastFollow
            ? esc(fmtDateTimeShort(l.lastFollow)) + (l.lastFollowContent ? '<div class="sub-text">' + esc(l.lastFollowContent) + '</div>' : '')
            : '<span class="text-gray">-</span>';
        var actions = '';
        if (l.memberId) {
            actions += '<button class="btn btn-sm btn-default" onclick="showMemberRecords(' + l.memberId + ')">会员档案</button>';
        } else {
            actions += '<button class="btn btn-sm btn-primary" onclick="openLeadFollow(' + l.id + ',\'' + esc(l.name || '').replace(/'/g, '') + '\')">跟进</button>';
            if (l.status !== '已流失') {
                actions += ' <button class="btn btn-sm btn-success" onclick="convertLead(' + l.id + ',\'' + esc(l.name || '').replace(/'/g, '') + '\')">转会员</button>';
            }
        }
        if (currentRoleIsAdmin()) {
            actions += ' <button class="btn btn-sm btn-default" onclick="openLeadForm(' + l.id + ')">编辑</button>';
        }
        actions += ' <button class="btn btn-sm btn-danger" onclick="deleteLead(' + l.id + ',\'' + esc(l.name || '').replace(/'/g, '') + '\',' + (l.memberId ? 'true' : 'false') + ')">删除</button>';
        html += '<tr>'
            + '<td><b>' + esc(l.name) + '</b>' + (l.gender ? ' <span class="sub-text">' + esc(l.gender) + '</span>' : '') + '</td>'
            + '<td>' + esc(l.phone || '-') + '</td>'
            + '<td>' + esc(l.source || '-') + '<div class="sub-text">意向：' + esc(l.intention || '-') + '</div></td>'
            + '<td>' + leadStatusSelect(l) + '</td>'
            + '<td>' + esc(l.owner || '未分配') + '</td>'
            + '<td>' + next + '</td>'
            + '<td>' + last + '</td>'
            + '<td><div class="row-actions">' + actions + '</div></td>'
            + '</tr>';
    });
    tbody.innerHTML = html;
}

function currentRoleIsAdmin() {
    return typeof window.CURRENT_ROLE !== 'undefined' && window.CURRENT_ROLE === 'admin';
}

// 员工归属下拉（会籍/前台/店长优先，去重）
function loadLeadOwnerOptions(callback) {
    if (leadStaffNames) { callback(leadStaffNames); return; }
    apiGet('api2/staffs').then(function (list) {
        var names = [];
        (list || []).forEach(function (s) {
            if (s.status === 0 || s.status === '0') return;
            if (s.name && names.indexOf(s.name) < 0) names.push(s.name);
        });
        leadStaffNames = names;
        callback(names);
    }).catch(function () { callback([]); });
}

function openLeadForm(id) {
    var lead = null;
    if (id) {
        leadList.forEach(function (l) { if (Number(l.id) === Number(id)) lead = l; });
        if (!lead) { toast('线索不存在', 'error'); return; }
    }
    document.getElementById('leadFormTitle').textContent = lead ? '编辑线索' : '登记线索';
    document.getElementById('leadId').value = lead ? lead.id : '0';
    document.getElementById('leadName').value = lead ? (lead.name || '') : '';
    document.getElementById('leadPhone').value = lead ? (lead.phone || '') : '';
    document.getElementById('leadGender').value = lead ? (lead.gender || '') : '';
    document.getElementById('leadSource').value = lead ? (lead.source || '门店') : '门店';
    document.getElementById('leadIntention').value = lead ? (lead.intention || '月卡') : '月卡';
    document.getElementById('leadStatus').value = lead ? (lead.status || '新线索') : '新线索';
    document.getElementById('leadRemark').value = lead ? (lead.remark || '') : '';
    var nt = lead && lead.nextFollowTime ? String(lead.nextFollowTime).replace(' ', 'T').substring(0, 16) : '';
    document.getElementById('leadNextFollow').value = nt;
    var ownerSel = document.getElementById('leadOwner');
    ownerSel.innerHTML = '<option value="">未分配</option>';
    openModal('leadFormModal');
    loadLeadOwnerOptions(function (names) {
        var cur = lead ? (lead.owner || '') : (window.CURRENT_USER || '');
        var html = '<option value="">未分配</option>';
        names.forEach(function (n) {
            html += '<option value="' + esc(n) + '">' + esc(n) + '</option>';
        });
        if (cur && names.indexOf(cur) < 0) html += '<option value="' + esc(cur) + '">' + esc(cur) + '</option>';
        ownerSel.innerHTML = html;
        ownerSel.value = cur;
    });
    setTimeout(function () { document.getElementById('leadName').focus(); }, 30);
}

function saveLead() {
    var id = Number(document.getElementById('leadId').value) || 0;
    var name = document.getElementById('leadName').value.trim();
    if (!name) { toast('请填写客户姓名', 'error'); return; }
    var params = {
        id: id,
        name: name,
        phone: document.getElementById('leadPhone').value.trim(),
        gender: document.getElementById('leadGender').value,
        source: document.getElementById('leadSource').value,
        intention: document.getElementById('leadIntention').value,
        owner: document.getElementById('leadOwner').value,
        status: document.getElementById('leadStatus').value,
        nextFollowTime: document.getElementById('leadNextFollow').value,
        remark: document.getElementById('leadRemark').value.trim()
    };
    apiPost('api2/lead/save', params).then(function () {
        toast(id > 0 ? '线索已更新' : '线索已登记', 'success');
        closeModal('leadFormModal');
        loadLeads(true);
        if (typeof loadOverview === 'function' && currentPage === 'overview') loadOverview();
    }).catch(showError);
}

// ==================== 跟进记录 ====================
var leadFollowId = 0;

function openLeadFollow(id, name) {
    leadFollowId = id;
    document.getElementById('leadFollowLeadId').value = id;
    document.getElementById('leadFollowTitle').textContent = '跟进记录 · ' + (name || ('#' + id));
    document.getElementById('leadFollowContent').value = '';
    document.getElementById('leadFollowNext').value = '';
    document.getElementById('leadFollowMeta').innerHTML = '';
    document.getElementById('leadFollowHistory').innerHTML = '<tr><td colspan="4" class="empty-tip">加载中...</td></tr>';
    var lead = null;
    leadList.forEach(function (l) { if (Number(l.id) === Number(id)) lead = l; });
    if (lead) {
        document.getElementById('leadFollowMeta').innerHTML =
            '<span>电话：' + esc(lead.phone || '-') + '</span>'
            + '<span>来源：' + esc(lead.source || '-') + '</span>'
            + '<span>意向：' + esc(lead.intention || '-') + '</span>'
            + '<span>状态：' + esc(lead.status || '-') + '</span>'
            + '<span>归属：' + esc(lead.owner || '未分配') + '</span>';
    }
    openModal('leadFollowModal');
    loadLeadFollows(id);
}

function loadLeadFollows(id) {
    return apiGet('api2/lead/follows?leadId=' + id).then(function (list) {
        var tbody = document.getElementById('leadFollowHistory');
        if (!tbody || leadFollowId !== id) return;
        list = list || [];
        if (!list.length) {
            tbody.innerHTML = '<tr><td colspan="4" class="empty-tip">暂无跟进记录</td></tr>';
            return;
        }
        var html = '';
        list.forEach(function (f) {
            html += '<tr><td>' + esc(fmtDateTimeShort(f.createTime)) + '</td>'
                + '<td>' + esc(f.content || '') + '</td>'
                + '<td>' + esc(f.nextTime ? fmtDateTimeShort(f.nextTime) : '-') + '</td>'
                + '<td>' + esc(f.operator || '-') + '</td></tr>';
        });
        tbody.innerHTML = html;
    }).catch(function (err) {
        showError(err);
        var tbody = document.getElementById('leadFollowHistory');
        if (tbody) tbody.innerHTML = '<tr><td colspan="4" class="empty-tip">跟进记录加载失败</td></tr>';
    });
}

function saveLeadFollow() {
    var id = Number(document.getElementById('leadFollowLeadId').value) || 0;
    var content = document.getElementById('leadFollowContent').value.trim();
    if (!content) { toast('请填写跟进内容', 'error'); return; }
    apiPost('api2/lead/follow', {
        leadId: id, content: content, nextTime: document.getElementById('leadFollowNext').value
    }).then(function (res) {
        toast('跟进已记录' + (res.status ? '，状态：' + res.status : ''), 'success');
        document.getElementById('leadFollowContent').value = '';
        document.getElementById('leadFollowNext').value = '';
        loadLeadFollows(id);
        loadLeads(true);
        if (typeof loadOverview === 'function' && currentPage === 'overview') loadOverview();
    }).catch(showError);
}

function setLeadStatus(id, status) {
    apiPost('api2/lead/status', { id: id, status: status }).then(function () {
        toast('状态已更新为「' + status + '」', 'success');
        loadLeads(true);
    }).catch(function (err) {
        showError(err);
        loadLeads(true);
    });
}

function convertLead(id, name) {
    if (!confirm('确认将线索「' + name + '」转为会员档案？')) return;
    apiPost('api2/lead/convert', { id: id }).then(function (res) {
        toast('已转为会员 ' + (res.memberNo || ''), 'success');
        loadLeads(true);
        if (typeof loadOverview === 'function' && currentPage === 'overview') loadOverview();
        if (res.memberId && typeof showMemberRecords === 'function') showMemberRecords(res.memberId);
    }).catch(showError);
}

function deleteLead(id, name, hasMember) {
    var tip = '确认删除线索「' + name + '」及其跟进记录？';
    if (hasMember) tip += '（仅删除线索，已生成的会员档案不受影响）';
    if (!confirm(tip)) return;
    apiPost('api2/lead/delete', { id: id }).then(function () {
        toast('线索已删除', 'success');
        loadLeads(true);
        if (typeof loadOverview === 'function' && currentPage === 'overview') loadOverview();
    }).catch(showError);
}
