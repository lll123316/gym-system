// ==================== 散客门票 ====================
function showWalkinModal() {
    document.getElementById('walkinName').value = '';
    document.getElementById('walkinPhone').value = '';
    document.getElementById('walkinAmount').value = '50';
    document.getElementById('walkinPayMethod').value = '微信';
    document.getElementById('walkinRemark').value = '';
    openModal('walkinModal');
    document.getElementById('walkinName').focus();
}

function submitWalkin() {
    var name = document.getElementById('walkinName').value.trim();
    var amount = Number(document.getElementById('walkinAmount').value);
    if (!name) { toast('请填写散客姓名', 'error'); return; }
    if (!amount || amount <= 0) { toast('门票金额必须大于 0', 'error'); return; }
    var params = {
        name: name,
        phone: document.getElementById('walkinPhone').value.trim(),
        amount: amount,
        payMethod: document.getElementById('walkinPayMethod').value,
        remark: document.getElementById('walkinRemark').value.trim()
    };
    apiPost('api/checkin/walkin', params).then(function (res) {
        if (res.success) {
            toast('散客入场登记成功，订单号 ' + res.orderNo, 'success');
            closeModal('walkinModal');
            loadDashboard(true);
            refreshCheckinRecordsIfVisible();
        } else {
            toast('登记失败，请重试', 'error');
        }
    }).catch(showError);
}
