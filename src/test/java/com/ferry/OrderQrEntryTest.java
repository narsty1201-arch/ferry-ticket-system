package com.ferry;

import org.junit.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** 订单页二维码入口必须与统一规则一致，失效订单不得再出现查看按钮。 */
public class OrderQrEntryTest {
    private static final Path ROOT = Paths.get("src", "main");

    @Test
    public void orderListUsesSharedPolicyAndProminentEntry() throws IOException {
        String list = read("webapp/passenger/orders.jsp");
        assertTrue("订单列表应引用统一二维码规则", list.contains("TicketQrPolicy.canShow"));
        assertTrue("订单列表应使用醒目二维码按钮", list.contains("class=\"btn-qr\""));
        assertTrue("可查看时按钮文案应明确", list.contains("查看检票二维码"));
        assertTrue("已退票应提示二维码失效", list.contains("已退票，检票二维码已失效"));
        assertTrue("已完成订单应提示二维码失效", list.contains("订单已完成，检票二维码已失效"));
        assertFalse("订单列表不应再按旧逻辑判断待检票",
                list.contains("\"待检票\".equals(ticket.getDisplayStatus())"));
    }

    @Test
    public void detailAndPrintPagesUseSharedPolicy() throws IOException {
        assertTrue(read("webapp/passenger/order_detail.jsp").contains("TicketQrPolicy.canShow"));
        assertTrue(read("webapp/seller/ticket_print.jsp").contains("TicketQrPolicy.canShow"));
    }

    @Test
    public void stylesProvidePrimaryQrButton() throws IOException {
        String css = read("webapp/css/style.css");
        assertTrue("缺少二维码主按钮样式", css.contains(".btn-qr {"));
        assertTrue("缺少二维码失效提示样式", css.contains(".qr-state {"));
    }

    private String read(String relativePath) throws IOException {
        Path path = ROOT.resolve(relativePath);
        assertTrue("文件不存在：" + path.toAbsolutePath(), Files.isRegularFile(path));
        return Files.readString(path, StandardCharsets.UTF_8);
    }
}
