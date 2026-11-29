package com.ferry;

import com.ferry.util.TicketQrPolicy;
import org.junit.Test;

import java.sql.Timestamp;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** 检票二维码只在订单有效、票未使用且未过检票关闭时间时可用。 */
public class TicketQrPolicyTest {
    private static final long MINUTE = 60L * 1000L;
    private static final long NOW = 1_800_000_000_000L;

    @Test
    public void paidTicketBeforeDepartureIsViewable() {
        assertTrue(TicketQrPolicy.canShow("已支付", "已支付", "售票中",
                new Timestamp(NOW + 30 * MINUTE), new java.util.Date(NOW)));
    }

    @Test
    public void refundedOrCompletedOrderIsNotViewable() {
        assertFalse(TicketQrPolicy.canShow("已退票", "已退票", "售票中",
                new Timestamp(NOW + 30 * MINUTE), new java.util.Date(NOW)));
        assertFalse(TicketQrPolicy.canShow("已完成", "已检票", "已完成",
                new Timestamp(NOW - 30 * MINUTE), new java.util.Date(NOW)));
        assertFalse(TicketQrPolicy.canShow("已取消", "已取消", "已取消",
                new Timestamp(NOW + 30 * MINUTE), new java.util.Date(NOW)));
    }

    @Test
    public void checkedOrUnpaidTicketIsNotViewable() {
        assertFalse(TicketQrPolicy.canShow("已检票", "已检票", "售票中",
                new Timestamp(NOW + 30 * MINUTE), new java.util.Date(NOW)));
        assertFalse(TicketQrPolicy.canShow("待支付", "待支付", "售票中",
                new Timestamp(NOW + 30 * MINUTE), new java.util.Date(NOW)));
    }

    @Test
    public void cancelledOrFinishedScheduleIsNotViewable() {
        assertFalse(TicketQrPolicy.canShow("已支付", "已支付", "已取消",
                new Timestamp(NOW + 30 * MINUTE), new java.util.Date(NOW)));
        assertFalse(TicketQrPolicy.canShow("已支付", "已支付", "已完成",
                new Timestamp(NOW + 30 * MINUTE), new java.util.Date(NOW)));
    }

    @Test
    public void keepsTenMinuteGraceAfterDeparture() {
        assertTrue("发船后 10 分钟内仍可查看",
                TicketQrPolicy.canShow("已支付", "已支付", "已发船",
                        new Timestamp(NOW - 10 * MINUTE), new java.util.Date(NOW)));
        assertFalse("超过发船后 10 分钟即失效",
                TicketQrPolicy.canShow("已支付", "已支付", "已发船",
                        new Timestamp(NOW - 10 * MINUTE - 1000L), new java.util.Date(NOW)));
    }

    @Test
    public void missingDepartureTimeIsNotViewable() {
        assertFalse(TicketQrPolicy.canShow("已支付", "已支付", "售票中", null,
                new java.util.Date(NOW)));
    }
}
