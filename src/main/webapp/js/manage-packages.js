// ==================== 套餐管理 ====================
function loadManagePackages() {
    return apiGet('api/manage/packages').then(function (list) {
        allPackages = list || [];
        renderManagePackages();
    }).catch(function (err) {
        showError(err);
        var tbody = document.getElementById('managePackageTableBody');
        if (tbody) tbody.innerHTML = '<tr><td colspan="9" class="empty-tip">套餐加载失败</td></tr>';
    });
}

function renderManagePackages() {
    var tbody = document.getElementById('managePackageTableBody');
    if (!tbody) return;
    if (!allPackages.length) {
        tbody.innerHTML = '<tr><td colspan="9" class="empty-tip">暂无套餐</td></tr>';
        return;
    }
    var html = '';
    allPackages.forEach(function (p) {
        var statusTag = p.status === 1
            ? '<span class="tag tag-on">上架</span>'
            : '<span class="tag tag-gray">下架</span>';
        var toggleBtn = p.status === 1
            ? '<button class="btn btn-sm btn-default" onclick="togglePackageStatus(' + p.id + ',0)">下架</button>'
            : '<button class="btn btn-sm btn-success" onclick="togglePackageStatus(' + p.id + ',1)">上架</button>';
        html += '<tr><td>' + esc(p.name) + '</td>'
            + '<td>' + esc(p.cardType) + '</td>'
            + '<td class="text-red">' + money(p.price) + '</td>'
            + '<td>' + (p.times > 0 ? p.times + ' 次' : '不限次') + '</td>'
            + '<td>' + p.validDays + ' 天</td>'
            + '<td>' + esc(p.suitableCrowd || '-') + '</td>'
            + '<td>' + statusTag + '</td>'
            + '<td><button class="btn btn-sm btn-default" onclick="showPackageDetail(' + p.id + ')">查看</button></td>'
            + '<td><button class="btn btn-sm btn-default" onclick="showPackageModal(' + p.id + ')">编辑</button> '
            + toggleBtn + ' '
            + '<button class="btn btn-sm btn-danger" onclick="deletePackage(' + p.id + ')">删除</button></td></tr>';
    });
    tbody.innerHTML = html;
}

function togglePackageStatus(id, status) {
    apiPost('api/manage/package/status', { id: id, status: status }).then(function (res) {
        if (res.success) {
            toast(status === 1 ? '套餐已上架' : '套餐已下架', 'success');
            loadManagePackages();
            loadRenewPackages();
        } else {
            toast('操作失败', 'error');
        }
    }).catch(showError);
}

function showPackageModal(id) {
    var pkg = null;
    for (var i = 0; i < allPackages.length; i++) {
        if (Number(allPackages[i].id) === Number(id)) { pkg = allPackages[i]; break; }
    }
    document.getElementById('packageModalTitle').textContent = pkg ? '编辑会员卡套餐' : '新增会员卡套餐';
    document.getElementById('packageId').value = pkg ? pkg.id : '0';
    document.getElementById('pkgName').value = pkg ? pkg.name : '';
    document.getElementById('pkgCardType').value = pkg && pkg.cardType ? pkg.cardType : '月卡';
    document.getElementById('pkgPrice').value = pkg ? pkg.price : '';
    document.getElementById('pkgTimes').value = pkg ? pkg.times : 0;
    document.getElementById('pkgValidDays').value = pkg ? pkg.validDays : 30;
    document.getElementById('pkgCrowd').value = pkg ? pkg.suitableCrowd : '';
    document.getElementById('pkgItems').value = '';
    document.getElementById('pkgDesc').value = pkg ? pkg.description : '';
    if (pkg) {
        apiGet('api/packages/items?packageId=' + pkg.id).then(function (items) {
            var text = (items || []).map(function (it) { return it.itemName + '×' + it.qty; }).join(',');
            document.getElementById('pkgItems').value = text;
        }).catch(function () {});
    }
    openModal('packageModal');
    document.getElementById('pkgName').focus();
}

function savePackage() {
    var id = Number(document.getElementById('packageId').value);
    var name = document.getElementById('pkgName').value.trim();
    if (!name) { toast('请填写套餐名称', 'error'); return; }
    var params = {
        name: name,
        cardType: document.getElementById('pkgCardType').value,
        price: document.getElementById('pkgPrice').value || 0,
        times: document.getElementById('pkgTimes').value || 0,
        validDays: document.getElementById('pkgValidDays').value || 1,
        suitableCrowd: document.getElementById('pkgCrowd').value.trim(),
        description: document.getElementById('pkgDesc').value.trim(),
        items: document.getElementById('pkgItems').value.trim()
    };
    if (id) { params.id = id; }
    var url = id ? 'api/manage/package/update' : 'api/manage/package/add';
    apiPost(url, params).then(function (res) {
        if (res.success) {
            toast(id ? '套餐已更新' : '套餐已添加', 'success');
            closeModal('packageModal');
            loadManagePackages();
            loadRenewPackages();
        } else {
            toast('套餐保存失败', 'error');
        }
    }).catch(showError);
}

function findPackageById(id) {
    for (var i = 0; i < allPackages.length; i++) {
        if (Number(allPackages[i].id) === Number(id)) return allPackages[i];
    }
    return null;
}

function deletePackage(id) {
    var pkg = findPackageById(id);
    if (!confirm('确认删除套餐「' + (pkg ? pkg.name : id) + '」？')) return;
    apiPost('api/manage/package/delete', { id: id }).then(function (res) {
        if (res.success) {
            toast('套餐已删除', 'success');
            loadManagePackages();
            loadRenewPackages();
        } else {
            toast('删除失败', 'error');
        }
    }).catch(showError);
}

function showPackageDetail(id, name) {
    if (!name) {
        var pkg = findPackageById(id);
        name = pkg ? pkg.name : id;
    }
    document.getElementById('packageDetailTitle').textContent = '套餐明细 · ' + name;
    document.getElementById('packageDetailContent').innerHTML = '<div class="empty-tip">加载中...</div>';
    openModal('packageDetailModal');
    apiGet('api/packages/items?packageId=' + id).then(function (items) {
        var box = document.getElementById('packageDetailContent');
        if (!items.length) {
            box.innerHTML = '<div class="empty-tip">该套餐暂无赠送商品明细</div>';
            return;
        }
        var html = '<table class="data-table"><thead><tr><th>赠送商品</th><th>数量</th></tr></thead><tbody>';
        items.forEach(function (item) {
            html += '<tr><td>' + esc(item.itemName) + '</td><td>' + item.qty + '</td></tr>';
        });
        box.innerHTML = html + '</tbody></table>';
    }).catch(function (err) {
        showError(err);
        document.getElementById('packageDetailContent').innerHTML = '<div class="empty-tip">明细加载失败</div>';
    });
}
