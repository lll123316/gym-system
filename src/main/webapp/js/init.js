// ==================== 初始化 ====================
function initApp() {
    tickClock();
    setInterval(tickClock, 1000);
    renderCart();
    restoreSchedulePanel();
    applyRoleNav();
    initSideNav();

    var role = window.CURRENT_ROLE || 'staff';
    if (role === 'admin' || role === 'staff') {
        loadDashboard();
    } else {
        // 教练 / 会籍：直接进入其可访问的第一个页面（排期 / 看板）
        switchPage(window.__firstNavPage || 'schedule');
    }

    startMetricsPolling();
    loadHotProducts();
    loadRooms();

    var modals = document.querySelectorAll('.modal');
    for (var i = 0; i < modals.length; i++) {
        modals[i].addEventListener('click', function (e) {
            if (e.target === this) this.classList.remove('show');
        });
    }
    document.addEventListener('keydown', function (e) {
        if (e.key === 'Escape') {
            var opened = document.querySelectorAll('.modal.show');
            for (var j = 0; j < opened.length; j++) opened[j].classList.remove('show');
        }
    });
}

initApp();
