// ==================== 会员卡操作：充值 / 停卡 / 恢复 / 转卡 / 退卡 ====================
var cardActionMode = '';
var cardActionSearchSeq = 0;

var CARD_ACTION_LABELS = {
    recharge: '储值卡充值',
    freeze: '停卡冻结',
    resume: '恢复用卡',
    transfer: '转卡给其他会员',
    refund: '退卡退款'
};
var CARD_ACTION_BTN = {
    recharge: '确认充值',
    freeze: '确认停卡',
    resume: '确认恢复',
    transfer: '确认转卡',
    refund: '确认退卡'
};

function openCardAction(mode, cardId, memberId) {
    if (!mode || !CARD_ACTION_LABELS[mode]) return;
    var role = window.CURRENT_ROLE || 'staff';
    if ((mode === 'recharge' || mode === 'freeze' || mode === 'resume') && role !== 'admin' && role !== 'staff') {
        toast('当前账号无此操作权限', 'error');
        return;
    }
    if ((mode === 'transfer' || mode === 'refund') && role !== 'admin') {
        toast('仅店长可办理转卡 / 退卡', 'error');
        return;
    }
    cardActionMode = mode;
    document.getElementById('cardActionMode').value = mode;
    document.getElementById('cardActionCardId').value = cardId || 0;
    document.getElementById('cardActionMemberId').value = memberId || 0;
    document.getElementById('cardActionTitle').textContent = CARD_ACTION_LABELS[mode];
    document.getElementById('cardActionSubmitBtn').textContent = CARD_ACTION_BTN[mode];

    var blocks = { recharge: 'cardActRecharge', freeze: 'cardActFreeze', resume: 'cardActResume', transfer: 'cardActTransfer', refund: 'cardActRefund' };
    Object.keys(blocks).forEach(function (k) {
        var el = document.getElementById(blocks[k]);
        if (el) el.style.display = (k === mode) ? '' : 'none';
    });

    var m = typeof findMember === 'function' ? findMember(memberId) : null;
    var info = document.getElementById('cardActionInfo');
    if (info) {
        info.innerHTML = '会员：<b>' + esc(m ? m.name : ('#' + memberId)) + '</b>'
            + (m && m.phone ? ' · ' + esc(m.phone) : '');
    }

    if (mode === 'recharge') {
        document.getElementById('rechargeAmount').value = '';
        document.getElementById('rechargeBonus').value = '0';
        document.getElementById('rechargePay').value = '微信';
    } else if (mode === 'freeze') {
        document.getElementById('freezeRemark').value = '';
    } else if (mode === 'transfer') {
        document.getElementById('transferKeyword').value = '';
        document.getElementById('transferTargetId').value = '0';
        document.getElementById('transferTargetList').innerHTML = '';
        document.getElementById('transferPicked').innerHTML = '';
        searchTransferTargets();
    } else if (mode === 'refund') {
        document.getElementById('cardRefundReason').value = '';
    }
    openModal('cardActionModal');
}

// 转卡：搜索接收会员（排除原持卡人）
function searchTransferTargets() {
    var keyword = (document.getElementById('transferKeyword').value || '').trim();
    var listBox = document.getElementById('transferTargetList');
    var seq = ++cardActionSearchSeq;
    var excludeId = Number(document.getElementById('cardActionMemberId').value) || 0;
    apiGet('api2/members?limit=20&keyword=' + encodeURIComponent(keyword)).then(function (list) {
        if (seq !== cardActionSearchSeq) return;
        var rows = (list || []).filter(function (m) { return Number(m.id) !== excludeId; });
        if (!rows.length) {
            listBox.innerHTML = '<div class="empty-tip">未找到可转入的会员</div>';
            return;
        }
        var html = '';
        rows.forEach(function (m) {
            html += '<div class="pick-item" onclick="pickTransferTarget(' + m.id + ',\'' + esc(m.name).replace(/'/g, '') + '\')">'
                + '<span class="pick-name">' + esc(m.name) + '</span>'
                + '<span class="pick-sub">' + esc(m.memberNo || '') + ' · ' + esc(m.phone || '无手机号') + '</span></div>';
        });
        listBox.innerHTML = html;
    }).catch(function () {
        if (seq !== cardActionSearchSeq) return;
        listBox.innerHTML = '<div class="empty-tip">搜索失败</div>';
    });
}

function pickTransferTarget(id, name) {
    document.getElementById('transferTargetId').value = id;
    document.getElementById('transferPicked').innerHTML = '<span class="tag tag-on">' + esc(name) + '（#' + id + '）</span>'
        + '<button type="button" class="btn btn-sm btn-default" onclick="document.getElementById(\'transferTargetId\').value=0;this.parentNode.innerHTML=\'\'">清除</button>';
}

function submitCardAction() {
    var cardId = Number(document.getElementById('cardActionCardId').value) || 0;
    if (!cardId) { toast('未指定会员卡', 'error'); return; }
    var memberId = Number(document.getElementById('cardActionMemberId').value) || 0;
    var mode = cardActionMode;

    if (mode === 'recharge') {
        var amount = Number(document.getElementById('rechargeAmount').value);
        var bonus = Number(document.getElementById('rechargeBonus').value) || 0;
        if (!(amount > 0)) { toast('请填写充值金额', 'error'); return; }
        if (bonus < 0) { toast('赠送金额不能为负', 'error'); return; }
        apiPost('api2/member/recharge', {
            memberId: memberId, amount: amount, bonus: bonus,
            payMethod: document.getElementById('rechargePay').value
        }).then(function (res) {
            toast('充值成功，当前余额 ' + money(res.balance), 'success');
            afterCardAction();
        }).catch(showError);
    } else if (mode === 'freeze') {
        apiPost('api2/card/freeze', { cardId: cardId, action: 'freeze', remark: document.getElementById('freezeRemark').value.trim() })
            .then(function () { toast('已停卡冻结，有效期将顺延', 'success'); afterCardAction(); }).catch(showError);
    } else if (mode === 'resume') {
        apiPost('api2/card/freeze', { cardId: cardId, action: 'resume' }).then(function (res) {
            toast('已恢复用卡，到期日顺延 ' + (res.extendedDays || 0) + ' 天' + (res.expireDate ? '（至 ' + res.expireDate + '）' : ''), 'success');
            afterCardAction();
        }).catch(showError);
    } else if (mode === 'transfer') {
        var targetId = Number(document.getElementById('transferTargetId').value) || 0;
        if (!targetId) { toast('请选择接收会员', 'error'); return; }
        if (!confirm('确认将该卡转给所选会员？转卡后原持卡人不再享有该卡权益。')) return;
        apiPost('api2/card/transfer', { cardId: cardId, targetMemberId: targetId }).then(function (res) {
            toast('已转卡给「' + (res.targetMemberName || '') + '」', 'success');
            afterCardAction();
        }).catch(showError);
    } else if (mode === 'refund') {
        var reason = document.getElementById('cardRefundReason').value.trim();
        if (!reason) { toast('请填写退卡原因', 'error'); return; }
        if (!confirm('确认退卡？未使用的卡将按原订单金额退款，已退卡不可恢复。')) return;
        apiPost('api2/card/refund', { cardId: cardId, reason: reason }).then(function (res) {
            toast('退卡成功，退款 ' + money(res.refundAmount), 'success');
            afterCardAction();
        }).catch(showError);
    }
}

function afterCardAction() {
    closeModal('cardActionModal');
    if (typeof refreshMemberRecordsIfOpen === 'function') refreshMemberRecordsIfOpen();
    if (currentPage === 'member' && typeof loadMemberPage === 'function') loadMemberPage(true);
    if (currentPage === 'overview' && typeof loadOverview === 'function') loadOverview();
    if (typeof loadDashboard === 'function') loadDashboard(true);
}

// ==================== 收款小票 ====================
var receiptLastOrder = null;

function openReceipt(orderId, orderNo) {
    var order = null;
    if (typeof lastOrderList !== 'undefined' && lastOrderList) {
        for (var i = 0; i < lastOrderList.length; i++) {
            if (Number(lastOrderList[i].id) === Number(orderId)) { order = lastOrderList[i]; break; }
        }
    }
    receiptLastOrder = order;
    var title = document.getElementById('receiptTitle');
    var box = document.getElementById('receiptContent');
    if (title) title.textContent = '收款小票 · ' + (orderNo || (order && order.orderNo) || orderId);
    if (box) box.innerHTML = '<div class="empty-tip">加载中...</div>';
    openModal('receiptModal');
    apiGet('api/orders/items?orderId=' + orderId).then(function (items) {
        var rows = items || [];
        var total = 0;
        var html = '<div class="receipt">'
            + '<div class="receipt-store">🏋️ FIT 健身房</div>'
            + '<div class="receipt-line"><span>单号</span><b>' + esc((order && order.orderNo) || orderNo || '-') + '</b></div>'
            + '<div class="receipt-line"><span>时间</span><b>' + esc((order && order.createTime) || '-') + '</b></div>'
            + '<div class="receipt-line"><span>类型</span><b>' + esc((order && order.orderType) || '-') + '</b></div>'
            + '<div class="receipt-line"><span>会员</span><b>' + esc((order && order.memberName) || '-') + '</b></div>'
            + '<table class="receipt-table"><thead><tr><th>项目</th><th>数量</th><th>小计</th></tr></thead><tbody>';
        rows.forEach(function (it) {
            total += Number(it.subtotal) || 0;
            html += '<tr><td>' + esc(it.itemName) + '</td><td>' + esc(it.qty) + '</td><td>' + money(it.subtotal) + '</td></tr>';
        });
        html += '</tbody></table>'
            + '<div class="receipt-line receipt-total"><span>实收</span><b>' + money(order ? order.totalAmount : total) + '</b></div>'
            + '<div class="receipt-line"><span>支付方式</span><b>' + esc((order && order.payMethod) || '-') + '</b></div>'
            + (order && Number(order.discountAmount) > 0 ? '<div class="receipt-line"><span>优惠</span><b>-' + money(order.discountAmount) + '</b></div>' : '')
            + (order && order.refundReason ? '<div class="receipt-line"><span>退款原因</span><b>' + esc(order.refundReason) + '</b></div>' : '')
            + '<div class="receipt-foot">请妥善保管，凭票入场 / 售后</div></div>';
        box.innerHTML = html;
    }).catch(function (err) {
        box.innerHTML = '<div class="empty-tip">小票加载失败</div>';
        showError(err);
    });
}

function printReceipt() {
    var box = document.getElementById('receiptContent');
    if (!box || !box.innerHTML) return;
    var w = window.open('', '_blank', 'width=420,height=640');
    if (!w) { toast('浏览器拦截了打印窗口，请允许弹窗', 'error'); return; }
    w.document.write('<html><head><meta charset="utf-8"><title>收款小票</title>'
        + '<style>body{font-family:"Microsoft YaHei",monospace;padding:16px;color:#111;font-size:13px;}'
        + '.receipt-store{text-align:center;font-size:18px;font-weight:700;padding-bottom:8px;border-bottom:1px dashed #999;margin-bottom:8px;}'
        + '.receipt-line{display:flex;justify-content:space-between;padding:3px 0;}'
        + '.receipt-total{font-size:17px;font-weight:700;border-top:1px dashed #999;margin-top:6px;padding-top:6px;}'
        + '.receipt-table{width:100%;border-collapse:collapse;margin:6px 0;}'
        + '.receipt-table th,.receipt-table td{padding:3px 2px;border-bottom:1px dotted #ddd;text-align:left;}'
        + '.receipt-table th:last-child,.receipt-table td:last-child{text-align:right;}'
        + '.receipt-foot{text-align:center;color:#666;margin-top:10px;font-size:12px;}</style></head><body>'
        + box.innerHTML + '</body></html>');
    w.document.close();
    w.focus();
    w.print();
}
