// ==================== 办卡 / 续费 / 买课 ====================
var renewOpening = false;

function loadRenewPackages() {
    return apiGet('api/packages').then(function (list) {
        allPackages = list || [];
        renderRenewPackages();
    }).catch(function (err) {
        showError(err);
        var grid = document.getElementById('renewPackageGrid');
        if (grid) grid.innerHTML = '<div class="empty-tip" style="grid-column:1/-1;">套餐加载失败</div>';
    });
}

function renderRenewPackages() {
    var grid = document.getElementById('renewPackageGrid');
    if (!grid) return;
    var list = allPackages.filter(function (p) { return p.status !== 0; });
    if (!list.length) {
        grid.innerHTML = '<div class="empty-tip" style="grid-column:1/-1;">暂无可售套餐，请到后台添加</div>';
        return;
    }
    var html = '';
    list.forEach(function (p) {
        var selected = selectedRenewPkg && Number(selectedRenewPkg.id) === Number(p.id);
        html += '<div class="pkg-card' + (selected ? ' selected' : '') + '" onclick="selectRenewPkg(' + p.id + ')">'
            + '<div class="pn">' + esc(p.name) + '</div>'
            + '<div class="pp">' + money(p.price) + '</div>'
            + '<div class="pd">' + esc(p.cardType) + ' · '
            + (p.times > 0 ? p.times + '次' : '不限次') + ' · ' + p.validDays + '天</div>'
            + '</div>';
    });
    grid.innerHTML = html;
}

function selectRenewPkg(id) {
    selectedRenewPkg = null;
    for (var i = 0; i < allPackages.length; i++) {
        if (Number(allPackages[i].id) === Number(id)) { selectedRenewPkg = allPackages[i]; break; }
    }
    renderRenewPackages();
    var detail = document.getElementById('renewPackageDetail');
    var amount = document.getElementById('renewAmount');
    if (!selectedRenewPkg) {
        if (detail) detail.style.display = 'none';
        if (amount) amount.textContent = money(0);
        return;
    }
    if (amount) amount.textContent = money(selectedRenewPkg.price);
    if (detail) {
        detail.style.display = 'block';
        detail.innerHTML = '<b>' + esc(selectedRenewPkg.name) + '</b><br>'
            + '卡类型：' + esc(selectedRenewPkg.cardType) + '　次数：'
            + (selectedRenewPkg.times > 0 ? selectedRenewPkg.times + ' 次' : '不限次')
            + '　有效期：' + selectedRenewPkg.validDays + ' 天<br>'
            + '适用人群：' + esc(selectedRenewPkg.suitableCrowd || '不限') + '<br>'
            + esc(selectedRenewPkg.description || '');
    }
}

function showRenewModal() {
    var member = selectedMember;
    if (!member && memberLookupResults.length === 1) member = memberLookupResults[0];
    if (!member) {
        toast('请先在左侧查询并选择会员', 'info');
        focusMemberSearch();
        return;
    }
    openRenewFor(member);
}

function openRenewById(id) {
    var m = findMember(id);
    if (m) { openRenewFor(m); return; }
    if (memberRecordsLastData && memberRecordsLastData.member && Number(memberRecordsLastData.member.id) === Number(id)) {
        openRenewFor(memberRecordsLastData.member);
        return;
    }
    if (renewOpening) return;
    renewOpening = true;
    apiGet('api2/member/profile?memberId=' + id).then(function (data) {
        renewOpening = false;
        if (!data || !data.member) { toast('会员信息不存在', 'error'); return; }
        openRenewFor(data.member);
    }).catch(function (err) {
        renewOpening = false;
        showError(err);
    });
}

function openRenewFor(member) {
    document.getElementById('renewMemberId').value = member.id;
    document.getElementById('renewMemberInfo').className = 'cart-member';
    document.getElementById('renewMemberInfo').innerHTML =
        '<span><span class="name">' + esc(member.name) + '</span>'
        + esc(member.memberNo || '-') + ' · ' + esc(member.cardType || '未办卡')
        + (member.expireDate ? ' · 到期 ' + esc(member.expireDate) : '') + '</span>';
    document.getElementById('renewRemark').value = '';
    document.getElementById('renewPayMethod').value = '微信';
    selectedRenewPkg = null;
    selectRenewPkg(0);
    openModal('renewModal');
    loadRenewPackages();
}

function submitRenew() {
    var memberId = Number(document.getElementById('renewMemberId').value);
    if (!memberId) { toast('请选择会员', 'error'); return; }
    if (!selectedRenewPkg) { toast('请选择会员卡套餐', 'error'); return; }
    var params = {
        memberId: memberId,
        packageId: selectedRenewPkg.id,
        payMethod: document.getElementById('renewPayMethod').value,
        remark: document.getElementById('renewRemark').value
    };
    apiPost('api2/member/renew', params).then(function (res) {
        if (res.success) {
            var type = res.cardType || '';
            var tail = type === '储值卡'
                ? ('充值 ' + money(res.totalAmount) + '，当前余额 ' + money(res.balance))
                : ((type === '次卡' || type === '私教课包')
                    ? ('剩余 ' + res.remainingTimes + ' 次，到期 ' + (res.expireDate || '长期'))
                    : ('到期 ' + (res.expireDate || '长期')));
            toast((res.newCard ? '办卡成功：' : '已叠加/续费：') + type + '，' + tail, 'success');
            closeModal('renewModal');
            var m = findMember(memberId);
            if (m) {
                m.cardType = res.cardType;
                m.expireDate = res.expireDate;
                m.remainingTimes = res.remainingTimes;
            }
            if (currentPage === 'member') loadMemberPage(true);
            if (currentPage === 'main' && document.getElementById('memberSearchInput') && document.getElementById('memberSearchInput').value.trim()) {
                searchMemberForCheckin();
            }
            if (typeof refreshMemberRecordsIfOpen === 'function') refreshMemberRecordsIfOpen();
            if (currentPage === 'overview' && typeof loadOverview === 'function') loadOverview();
            if (typeof loadDashboard === 'function') loadDashboard(true);
        }
    }).catch(showError);
}
