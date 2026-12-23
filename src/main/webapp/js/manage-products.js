// ==================== 商品管理 ====================
function loadManageProducts() {
    return apiGet('api/manage/products').then(function (list) {
        manageProducts = list || [];
        renderManageProducts();
    }).catch(function (err) {
        showError(err);
        var tbody = document.getElementById('manageProductTableBody');
        if (tbody) tbody.innerHTML = '<tr><td colspan="7" class="empty-tip">商品加载失败</td></tr>';
    });
}

function renderManageProducts() {
    var tbody = document.getElementById('manageProductTableBody');
    if (!tbody) return;
    var keywordInput = document.getElementById('manageProductSearch');
    var keyword = keywordInput ? keywordInput.value.trim() : '';
    var list = manageProducts.filter(function (p) {
        return !keyword || (p.name && p.name.indexOf(keyword) >= 0) || (p.category && p.category.indexOf(keyword) >= 0);
    });
    if (!list.length) {
        tbody.innerHTML = '<tr><td colspan="7" class="empty-tip">暂无商品</td></tr>';
        return;
    }
    var html = '';
    list.forEach(function (p) {
        var statusTag = p.status === 1
            ? '<span class="tag tag-on">上架</span>'
            : '<span class="tag tag-gray">下架</span>';
        var toggleBtn = p.status === 1
            ? '<button class="btn btn-sm btn-default" onclick="toggleProductStatus(' + p.id + ',0)">下架</button>'
            : '<button class="btn btn-sm btn-success" onclick="toggleProductStatus(' + p.id + ',1)">上架</button>';
        html += '<tr><td>' + esc(p.name) + '</td>'
            + '<td>' + esc(p.category) + '</td>'
            + '<td class="text-red">' + money(p.price) + '</td>'
            + '<td>' + esc(p.unit) + '</td>'
            + '<td>' + (p.hot === 1 ? '<span class="tag tag-on">热销</span>' : '<span class="tag tag-gray">普通</span>') + '</td>'
            + '<td>' + statusTag + '</td>'
            + '<td><button class="btn btn-sm btn-default" onclick="showProductModal(' + p.id + ')">编辑</button> '
            + toggleBtn + ' '
            + '<button class="btn btn-sm btn-danger" onclick="deleteProduct(' + p.id + ')">删除</button></td></tr>';
    });
    tbody.innerHTML = html;
}

function toggleProductStatus(id, status) {
    apiPost('api/manage/product/status', { id: id, status: status }).then(function (res) {
        if (res.success) {
            toast(status === 1 ? '商品已上架' : '商品已下架', 'success');
            loadManageProducts();
            loadHotProducts();
        } else {
            toast('操作失败', 'error');
        }
    }).catch(showError);
}

function showProductModal(id) {
    var product = null;
    for (var i = 0; i < manageProducts.length; i++) {
        if (Number(manageProducts[i].id) === Number(id)) { product = manageProducts[i]; break; }
    }
    document.getElementById('productModalTitle').textContent = product ? '编辑商品' : '新增商品';
    document.getElementById('productId').value = product ? product.id : '0';
    document.getElementById('productName').value = product ? product.name : '';
    document.getElementById('productCategory').value = product && product.category ? product.category : '饮料';
    document.getElementById('productPrice').value = product ? product.price : '';
    document.getElementById('productUnit').value = product ? product.unit : '件';
    document.getElementById('productHot').value = product && product.hot === 1 ? '1' : '0';
    openModal('productModal');
    document.getElementById('productName').focus();
}

function saveProduct() {
    var id = Number(document.getElementById('productId').value);
    var name = document.getElementById('productName').value.trim();
    if (!name) { toast('请填写商品名称', 'error'); return; }
    var params = {
        name: name,
        category: document.getElementById('productCategory').value,
        price: document.getElementById('productPrice').value || 0,
        unit: document.getElementById('productUnit').value.trim() || '件',
        hot: document.getElementById('productHot').value
    };
    if (id) { params.id = id; }
    var url = id ? 'api/manage/product/update' : 'api/manage/product/add';
    apiPost(url, params).then(function (res) {
        if (res.success) {
            toast(id ? '商品已更新' : '商品已添加', 'success');
            closeModal('productModal');
            loadManageProducts();
            loadHotProducts();
        } else {
            toast('商品保存失败', 'error');
        }
    }).catch(showError);
}

function deleteProduct(id) {
    var name = '';
    for (var i = 0; i < manageProducts.length; i++) {
        if (Number(manageProducts[i].id) === Number(id)) { name = manageProducts[i].name; break; }
    }
    if (!confirm('确认删除商品「' + (name || id) + '」？')) return;
    apiPost('api/manage/product/delete', { id: id }).then(function (res) {
        if (res.success) {
            toast('商品已删除', 'success');
            loadManageProducts();
            loadHotProducts();
        } else {
            toast('删除失败', 'error');
        }
    }).catch(showError);
}
