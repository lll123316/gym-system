package com.gym.servlet;

import com.gym.service.DataService;

import javax.servlet.ServletContextEvent;
import javax.servlet.ServletContextListener;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;

/**
 * 课程结束时间到达后自动核销：后台定时把已过结束时间仍为「已预约」的课程改为「已核销」。
 * 只改状态，不重复扣减或返还私教课包次数（次数已在预约时扣减、取消时返还）。
 */
public class BookingAutoCompleteListener implements ServletContextListener {

    private ScheduledExecutorService scheduler;

    @Override
    public void contextInitialized(ServletContextEvent sce) {
        scheduler = Executors.newSingleThreadScheduledExecutor(new ThreadFactory() {
            @Override
            public Thread newThread(Runnable r) {
                Thread t = new Thread(r, "booking-auto-complete");
                t.setDaemon(true);
                return t;
            }
        });
        // 启动 5 秒后先执行一次，之后每 20 秒检查一次
        scheduler.scheduleWithFixedDelay(new Runnable() {
            @Override
            public void run() {
                try {
                    int updated = DataService.autoCompleteExpiredBookings();
                    if (updated > 0) {
                        System.out.println("[自动核销] 已过结束时间的预约课程自动核销 " + updated + " 条");
                    }
                } catch (Throwable e) {
                    e.printStackTrace();
                }
            }
        }, 5, 20, TimeUnit.SECONDS);
    }

    @Override
    public void contextDestroyed(ServletContextEvent sce) {
        if (scheduler != null) {
            scheduler.shutdownNow();
        }
    }
}
