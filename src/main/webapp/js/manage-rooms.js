// ==================== 场地信息管理 ====================
function loadManageRooms() {
    return apiGet('api/manage/rooms').then(function (list) {
        manageRooms = list || [];
        renderManageRooms();
    }).catch(function (err) {
        showError(err);
        var tbody = document.getElementById('manageRoomTableBody');
        if (tbody) tbody.innerHTML = '<tr><td colspan="5" class="empty-tip">场地加载失败</td></tr>';
    });
}

function renderManageRooms() {
    var tbody = document.getElementById('manageRoomTableBody');
    if (!tbody) return;
    if (!manageRooms.length) {
        tbody.innerHTML = '<tr><td colspan="5" class="empty-tip">暂无场地</td></tr>';
        return;
    }
    var html = '';
    manageRooms.forEach(function (r) {
        html += '<tr><td>' + esc(r.name) + '</td>'
            + '<td>' + esc(r.type || '-') + '</td>'
            + '<td>' + esc(r.remark || '-') + '</td>'
            + '<td>' + (r.status === 1 ? '<span class="tag tag-on">启用</span>' : '<span class="tag tag-off">停用</span>') + '</td>'
            + '<td><button class="btn btn-sm btn-default" onclick="showRoomModal(' + r.id + ')">编辑</button> '
            + '<button class="btn btn-sm btn-danger" onclick="deleteRoom(' + r.id + ')">删除</button></td></tr>';
    });
    tbody.innerHTML = html;
}

function showRoomModal(id) {
    var room = null;
    if (id) {
        for (var i = 0; i < manageRooms.length; i++) {
            if (Number(manageRooms[i].id) === Number(id)) { room = manageRooms[i]; break; }
        }
    }
    document.getElementById('roomModalTitle').textContent = room ? '编辑场地' : '新增场地';
    document.getElementById('roomId').value = room ? room.id : '0';
    document.getElementById('roomName').value = room ? room.name : '';
    document.getElementById('roomType').value = room && room.type ? room.type : '瑜伽室';
    document.getElementById('roomStatus').value = room && room.status === 0 ? '0' : '1';
    document.getElementById('roomRemark').value = room && room.remark ? room.remark : '';
    openModal('roomModal');
    document.getElementById('roomName').focus();
}

function saveRoom() {
    var id = Number(document.getElementById('roomId').value);
    var name = document.getElementById('roomName').value.trim();
    if (!name) { toast('请填写场地名称', 'error'); return; }
    var params = {
        name: name,
        type: document.getElementById('roomType').value,
        status: document.getElementById('roomStatus').value,
        remark: document.getElementById('roomRemark').value.trim()
    };
    if (id) { params.id = id; }
    var url = id ? 'api/manage/room/update' : 'api/manage/room/add';
    apiPost(url, params).then(function (res) {
        if (res.success) {
            toast(id ? '场地已更新' : '场地已添加', 'success');
            closeModal('roomModal');
            loadManageRooms();
            loadRooms();
        } else {
            toast('场地保存失败', 'error');
        }
    }).catch(showError);
}

function deleteRoom(id) {
    var name = '';
    for (var i = 0; i < manageRooms.length; i++) {
        if (Number(manageRooms[i].id) === Number(id)) { name = manageRooms[i].name; break; }
    }
    if (!confirm('确认删除场地「' + (name || id) + '」？')) return;
    apiPost('api/manage/room/delete', { id: id }).then(function (res) {
        if (res.success) {
            toast('场地已删除', 'success');
            loadManageRooms();
            loadRooms();
        } else {
            toast('删除失败：' + ((res && res.error) || '该场地存在课程排期记录'), 'error');
        }
    }).catch(showError);
}
