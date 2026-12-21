// ==================== 购物车 ====================
var cartLastPage = 1;

function findSellableProduct(productId) {
    var i;
    for (i = 0; i < hotProducts.length; i++) {
        if (Number(hotProducts[i].id) === Number(productId)) return hotProducts[i];
    }
    for (i = 0; i < otherProducts.length; i++) {
        if (Number(otherProducts[i].id) === Number(productId)) return otherProducts[i];
    }
    return null;
}

function addToCart(productId) {
    var product = findSellableProduct(productId);
    if (!product) return;
    var exist = null;
    for (var j = 0; j < cart.length; j++) {
        if (cart[j].type === '商品' && Number(cart[j].id) === Number(productId)) { exist = cart[j]; break; }
    }
    if (exist) {
        exist.qty += 1;
    } else {
        cart.push({ type: '商品', id: product.id, name: product.name, price: Number(product.price), qty: 1, unit: product.unit || '件' });
    }
    renderCart();
}

function changeQty(index, delta) {
    var item = cart[index];
    if (!item) return;
    if (item.type === '课程') {
        toast('课程按学员收费，每项固定 1 人；如需为其他学员收款请在课程排期里点该学员的「收银」', 'info');
        return;
    }
    item.qty += delta;
    if (item.qty <= 0) cart.splice(index, 1);
    renderCart();
}

function removeItem(index) {
    if (!cart[index]) return;
    cart.splice(index, 1);
    renderCart();
}

function clearCart() {
    if (!cart.length) { toast('购物车已经是空的', 'info'); return; }
    if (!confirm('确认清空购物车？')) return;
    cart = [];
    selectedMember = null;
    renderCart();
}

function cartTotal() {
    var total = 0;
    cart.forEach(function (item) { total += Number(item.price) * Number(item.qty); });
    return total;
}

function cartCount() {
    var count = 0;
    cart.forEach(function (item) { count += Number(item.qty); });
    return count;
}
function renderCart() {
    var box = document.getElementById('cartItems');
    var countEl = document.getElementById('cartCount');
    var totalEl = document.getElementById('cartTotal');
    var memberBar = document.getElementById('cartMemberBar');
    if (countEl) countEl.textContent = cartCount() + ' 件';
    if (totalEl) totalEl.textContent = money(cartTotal());

    if (memberBar) {
        if (selectedMember) {
            memberBar.className = 'cart-member';
            memberBar.innerHTML = '<span><span class="name">' + esc(selectedMember.name) + '</span>'
                + esc(selectedMember.cardType || '未办卡') + ' · ' + esc(selectedMember.phone || '-') + '</span>'
                + '<button class="btn btn-sm btn-default" onclick="clearMember()">取消</button>';
        } else {
            memberBar.className = 'cart-member empty';
            memberBar.innerHTML = '<span>未关联会员（可选）</span>'
                + '<button class="btn btn-sm btn-default" onclick="focusMemberSearch()">选择会员</button>';
        }
    }

    if (!box) return;
    if (!cart.length) {
        pagerReset('cart');
        cartLastPage = 1;
        clearPager('cartPager');
        box.innerHTML = '<div class="cart-empty">购物车为空<br>点击左侧热销商品加入</div>';
        return;
    }
    // 收银台商品较多时分页显示（默认每页 5 条），按钮仍使用购物车真实下标
    var pageRows = pagerSlice('cart', cart);
    var st = pagerGet('cart');
    var start = (st.page - 1) * st.size;
    if (pagerNeedPager('cart', cart.length)) {
        renderPager('cartPager', 'cart', cart.length, renderCart);
    } else {
        clearPager('cartPager');
    }
    if (st.page !== cartLastPage) {
        cartLastPage = st.page;
        if (box.parentNode) box.parentNode.scrollTop = 0;
    }
    var html = '';
    pageRows.forEach(function (item, i) {
        var index = start + i;
        html += '<div class="cart-item">'
            + '<div class="info"><div class="n">' + esc(item.name) + '</div>'
            + '<div class="p">' + money(item.price) + ' / ' + esc(item.unit)
            + (item.meta ? ' · ' + esc(item.meta) : '') + '</div></div>'
            + (item.type === '课程'
                ? '<div class="qty-box"><span title="课程按学员收费，数量固定为 1">1</span></div>'
                : '<div class="qty-box"><button onclick="changeQty(' + index + ',-1)">−</button>'
                    + '<span>' + item.qty + '</span>'
                    + '<button onclick="changeQty(' + index + ',1)">+</button></div>')
            + '<div class="line-total">' + money(item.price * item.qty) + '</div>'
            + '<button class="rm" title="移除" onclick="removeItem(' + index + ')">×</button>'
            + '</div>';
    });
    box.innerHTML = html;
}

function clearMember() {
    selectedMember = null;
    renderCart();
}

function checkout() {
    if (!cart.length) { toast('购物车为空，请先选择商品', 'info'); return; }
    var payMethod = document.getElementById('payMethod').value;
    var discount = Number((document.getElementById('cartDiscount') || {}).value) || 0;
    var couponCode = ((document.getElementById('cartCouponCode') || {}).value || '').trim().toUpperCase();
    if (discount < 0) { toast('手工优惠不能为负数', 'error'); return; }
    if (payMethod === '储值余额' && !selectedMember) {
        toast('使用储值余额支付需先选择会员', 'info');
        return;
    }
    if (discount > 0 && !confirm('确认给予手工优惠 ' + money(discount) + '？')) return;
    var params = {
        itemCount: cart.length,
        payMethod: payMethod,
        couponCode: couponCode,
        discount: discount,
        remark: document.getElementById('cartRemark').value,
        memberId: selectedMember ? selectedMember.id : 0,
        memberName: selectedMember ? selectedMember.name : ''
    };
    cart.forEach(function (item, i) {
        params['item' + i + 'Type'] = item.type;
        params['item' + i + 'Id'] = item.id;
        params['item' + i + 'Name'] = item.name;
        params['item' + i + 'Price'] = item.price;
        params['item' + i + 'Qty'] = item.qty;
    });
    apiPost('api2/orders/checkout', params).then(function (res) {
        if (res.success) {
            var tip = '结算成功 ' + res.orderNo + '，实收 ' + money(res.totalAmount);
            if (Number(res.discountAmount) > 0) tip += '（原价 ' + money(res.originalAmount) + '，优惠 ' + money(res.discountAmount) + (res.couponName ? ' · ' + res.couponName : '') + '）';
            toast(tip, 'success');
            cart = [];
            selectedMember = null;
            ['cartRemark', 'cartDiscount', 'cartCouponCode'].forEach(function (id) {
                var el = document.getElementById(id);
                if (el) el.value = '';
            });
            renderCart();
            loadDashboard(true);
            if (currentPage === 'overview' && typeof loadOverview === 'function') loadOverview();
            if (currentPage === 'member' && typeof loadMemberPage === 'function') loadMemberPage(true);
        }
    }).catch(showError);
}
