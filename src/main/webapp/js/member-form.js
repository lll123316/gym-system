// ==================== 会员新增 / 编辑（多卡模型） ====================
var memberStaffRole = 'coach';
var memberStaffFiltered = [];
var memberFormPackages = [];

function memberStaffRoleLabel(role) {
    return role === 'consultant' ? '会籍' : '教练';
}

function memberStaffInputId(role) {
    return role === 'consultant' ? 'memberConsultantName' : 'memberCoachName';
}

function openMemberStaffModal(role) {
    memberStaffRole = role === 'consultant' ? 'consultant' : 'coach';
    document.getElementById('memberStaffTitle').textContent = '选择' + memberStaffRoleLabel(memberStaffRole);
    var search = document.getElementById('memberStaffSearch');
    if (search) search.value = '';
    var box = document.getElementById('memberStaffList');
    if (box) box.innerHTML = '<div class="empty-tip">员工加载中...</div>';
    openModal('memberStaffModal');
    if (search) search.focus();
    apiGet('api2/staffs').then(function (list) {
        var roleLabel = memberStaffRoleLabel(memberStaffRole);
        memberStaffFiltered = (list || []).filter(function (s) {
            return (s.position || '') === roleLabel && Number(s.status) !== 0;
        });
        renderMemberStaffCandidates();
    }).catch(function (err) {
        showError(err);
        if (box) box.innerHTML = '<div class="empty-tip">员工列表加载失败</div>';
    });
}

function renderMemberStaffCandidates() {
    var box = document.getElementById('memberStaffList');
    if (!box) return;
    var search = document.getElementById('memberStaffSearch');
    var kw = search ? search.value.trim().toLowerCase() : '';
    var current = (document.getElementById(memberStaffInputId(memberStaffRole)) || {}).value || '';
    var list = memberStaffFiltered.filter(function (s) {
        if (!kw) return true;
        return ((s.name || '') + ' ' + (s.position || '')).toLowerCase().indexOf(kw) >= 0;
    });
    var html = '';
    list.forEach(function (s, i) {
        var picked = (s.name || '').trim() === current;
        html += '<div class="pick-item' + (picked ? ' selected' : '') + '" onclick="pickMemberStaff(' + i + ')">'
            + '<span class="pick-name">' + esc(s.name) + '</span>'
            + '<span class="pick-sub">' + esc(s.position) + (s.phone ? ' · ' + esc(s.phone) : '') + '</span>'
            + '</div>';
    });
    if (!html) html = '<div class="empty-tip">' + (kw ? '没有匹配的' + memberStaffRoleLabel(memberStaffRole) : '暂无在职' + memberStaffRoleLabel(memberStaffRole)) + '</div>';
    box.innerHTML = html;
    box._list = list;
}

function pickMemberStaff(index) {
    var list = document.getElementById('memberStaffList')._list || [];
    var s = list[index];
    if (!s) return;
    document.getElementById(memberStaffInputId(memberStaffRole)).value = (s.name || '').trim();
    closeModal('memberStaffModal');
}

function clearMemberStaff() {
    document.getElementById(memberStaffInputId(memberStaffRole)).value = '';
    closeModal('memberStaffModal');
}

// ==================== 新增会员 ====================
function loadMemberPackageOptions() {
    var sel = document.getElementById('memberPackageId');
    if (!sel) return;
    sel.innerHTML = '<option value="0">暂不办卡，仅建档</option>';
    document.getElementById('memberNewCardBox').style.display = '';
    document.getElementById('memberEditCardBox').style.display = 'none';
    document.getElementById('memberPackageInfo').style.display = 'none';
    document.getElementById('memberPackagePayRow').style.display = 'none';
    apiGet('api/packages').then(function (list) {
        memberFormPackages = list || [];
        var html = '<option value="0">暂不办卡，仅建档</option>';
        memberFormPackages.forEach(function (p) {
            html += '<option value="' + p.id + '">' + esc(p.name) + ' · ' + money(p.price)
                + '（' + esc(p.cardType) + (p.times > 0 ? ' ' + p.times + '次' : ' 不限次') + ' / ' + p.validDays + '天）</option>';
        });
        sel.innerHTML = html;
    }).catch(function () { });
}

function onMemberPackageChange() {
    var pid = Number((document.getElementById('memberPackageId') || {}).value) || 0;
    var info = document.getElementById('memberPackageInfo');
    var payRow = document.getElementById('memberPackagePayRow');
    var pkg = null;
    memberFormPackages.forEach(function (p) { if (Number(p.id) === pid) pkg = p; });
    if (!pkg) {
        if (info) info.style.display = 'none';
        if (payRow) payRow.style.display = 'none';
        return;
    }
    if (info) {
        info.style.display = '';
        info.innerHTML = '应收 <b class="text-red">' + money(pkg.price) + '</b> · ' + esc(pkg.cardType)
            + ' · ' + (pkg.times > 0 ? pkg.times + ' 次' : '不限次') + ' · 有效期 ' + pkg.validDays + ' 天';
    }
    if (payRow) payRow.style.display = '';
}

function showAddMemberModal() {
    document.getElementById('memberModalTitle').textContent = '新增会员';
    document.getElementById('memberId').value = '0';
    document.getElementById('memberName').value = '';
    document.getElementById('memberPhone').value = '';
    document.getElementById('memberCardNo').value = '';
    document.getElementById('memberGender').value = '';
    document.getElementById('memberBirthday').value = '';
    document.getElementById('memberSource').value = '';
    document.getElementById('memberCoachName').value = '';
    document.getElementById('memberConsultantName').value = '';
    openModal('memberModal');
    loadMemberPackageOptions();
    setTimeout(function () { document.getElementById('memberName').focus(); }, 30);
}

// ==================== 编辑会员（卡信息在档案里操作） ====================
function showEditMemberModal(id) {
    var m = findMember(id);
    if (!m && memberRecordsLastData && memberRecordsLastData.member
        && Number(memberRecordsLastData.member.id) === Number(id)) {
        m = memberRecordsLastData.member;
    }
    if (!m) { toast('未找到该会员，请刷新后重试', 'error'); return; }
    document.getElementById('memberModalTitle').textContent = '编辑会员';
    document.getElementById('memberId').value = m.id;
    document.getElementById('memberName').value = m.name || '';
    document.getElementById('memberPhone').value = m.phone || '';
    document.getElementById('memberCardNo').value = m.memberNo || '';
    document.getElementById('memberGender').value = m.gender || '';
    document.getElementById('memberBirthday').value = m.birthday || '';
    document.getElementById('memberSource').value = m.source || '';
    document.getElementById('memberCoachName').value = m.coachName || '';
    document.getElementById('memberConsultantName').value = m.consultantName || '';
    document.getElementById('memberNewCardBox').style.display = 'none';
    document.getElementById('memberEditCardBox').style.display = '';
    var hint = document.getElementById('memberEditCardsHint');
    if (hint) hint.innerHTML = '加载中...';
    openModal('memberModal');
    setTimeout(function () { document.getElementById('memberName').focus(); }, 30);
    apiGet('api2/member/profile?memberId=' + id).then(function (data) {
        if (Number(document.getElementById('memberId').value) !== Number(id)) return;
        var cards = (data && data.cards) || [];
        if (!hint) return;
        if (!cards.length) {
            hint.innerHTML = '未办卡（可在档案中点击「办卡 / 续费」办理）';
            return;
        }
        hint.innerHTML = cards.map(function (c) {
            var st = c.effectiveStatus || c.status;
            var tail = c.cardType === '储值卡' ? '余额 ' + money(c.balance)
                : ((c.cardType === '次卡' || c.cardType === '私教课包') ? '剩 ' + (Number(c.remainingTimes) || 0) + ' 次' : '不限次');
            return '<span class="tag ' + (st === '生效' ? 'tag-on' : (st === '冻结' ? 'tag-warn' : 'tag-gray')) + '">'
                + esc(c.cardType) + ' · ' + tail + ' · ' + esc(st) + (c.expireDate ? ' · 至 ' + esc(c.expireDate) : '') + '</span>';
        }).join(' ');
    }).catch(function () {
        if (hint) hint.innerHTML = '持卡信息加载失败';
    });
}

function saveMember() {
    var id = Number(document.getElementById('memberId').value) || 0;
    var name = document.getElementById('memberName').value.trim();
    if (!name) { toast('请填写会员姓名', 'error'); return; }
    var params = {
        id: id,
        memberNo: document.getElementById('memberCardNo').value.trim(),
        name: name,
        phone: document.getElementById('memberPhone').value.trim(),
        gender: document.getElementById('memberGender').value,
        birthday: document.getElementById('memberBirthday').value,
        source: document.getElementById('memberSource').value,
        coachName: document.getElementById('memberCoachName').value.trim(),
        consultantName: document.getElementById('memberConsultantName').value.trim()
    };
    if (id === 0) {
        params.packageId = Number(document.getElementById('memberPackageId').value) || 0;
        params.payMethod = document.getElementById('memberPackagePay').value;
    }
    apiPost('api2/member/save', params).then(function (res) {
        var tip = id > 0 ? ('会员「' + name + '」已更新')
            : ('会员「' + name + '」创建成功' + (res.orderNo ? '，已办卡并生成订单 ' + res.orderNo : ''));
        toast(tip, 'success');
        closeModal('memberModal');
        if (currentPage === 'member') loadMemberPage(true);
        if (currentPage === 'overview' && typeof loadOverview === 'function') loadOverview();
        if (currentPage === 'main') {
            var keyword = document.getElementById('memberSearchInput');
            if (keyword && keyword.value.trim()) searchMemberForCheckin();
        }
        if (memberRecordsMemberId && id > 0) loadMemberRecords(id, true);
        var modal = document.getElementById('memberRecordsModal');
        if (modal && modal.classList.contains('show') && memberRecordsMemberId === id) {
            loadMemberRecords(id, true);
        }
        if (typeof loadDashboard === 'function') loadDashboard(true);
    }).catch(showError);
}

function deleteMember(id) {
    var member = findMember(id);
    var name = member ? member.name : id;
    if (!confirm('确认删除会员「' + name + '」？删除后不可恢复。')) return;
    apiPost('api2/member/delete', { id: id }).then(function () {
        toast('会员已删除', 'success');
        loadMemberPage(true);
        if (typeof loadDashboard === 'function') loadDashboard(true);
    }).catch(function (err) {
        showError(err);
        loadMemberPage(true);
    });
}
