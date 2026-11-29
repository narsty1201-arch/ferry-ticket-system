package com.ferry.util;

import java.sql.Timestamp;
import java.util.Date;

/**
 * 检票二维码的唯一判定规则：订单仍有效、船票未使用、班次未结束，且未超过检票关闭时间。
 * 页面展示与二维码图片接口共用，避免两边口径漂移。
 */
public final class TicketQrPolicy {
    /** 与检票规则一致：发船后 10 分钟关闭，宽限期内仍可出示二维码。 */
    public static final long CLOSE_GRACE_MILLIS = 10L * 60L * 1000L;

    private TicketQrPolicy() {
    }

    public static boolean canShow(String orderStatus, String ticketStatus, String scheduleStatus,
            Timestamp departTime, Date now) {
        if (!"已支付".equals(orderStatus) || !"已支付".equals(ticketStatus)) return false;
        if ("已取消".equals(scheduleStatus) || "已完成".equals(scheduleStatus)) return false;
        if (departTime == null) return false;
        long current = now == null ? System.currentTimeMillis() : now.getTime();
        return current <= departTime.getTime() + CLOSE_GRACE_MILLIS;
    }
}
