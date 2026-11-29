package com.ferry;

import org.junit.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** 检票相关页面必须使用同一套角色自适应外壳，避免侧栏菜单来回变化。 */
public class CheckinLayoutConsistencyTest {
    private static final Path ROOT = Paths.get("src", "main");

    @Test
    public void allCheckinPagesUseStaffShellAndFullSellerMenu() throws IOException {
        String[] pages = {
                "webapp/seller/checkin.jsp",
                "webapp/seller/checkin_records.jsp",
                "webapp/seller/checkin_stats.jsp",
                "webapp/seller/checkin_success.jsp"
        };
        for (String page : pages) {
            String source = read(page);
            assertTrue(page + " 未使用统一顶栏",
                    source.contains("/WEB-INF/includes/staff-topbar.jspf"));
            assertTrue(page + " 未使用统一侧栏",
                    source.contains("/WEB-INF/includes/staff-nav.jspf"));
            assertFalse(page + " 仍混用售票端旧外壳",
                    source.contains("/WEB-INF/includes/seller-topbar.jspf")
                            || source.contains("/WEB-INF/includes/seller-nav.jspf"));
            assertTrue(page + " 未按角色切换桌面布局", source.contains("<%= shell %>"));
        }

        String nav = read("webapp/WEB-INF/includes/staff-nav.jspf");
        assertTrue("检票页应复用售票员侧栏", nav.contains("/WEB-INF/includes/seller-nav.jspf"));
        assertTrue("检票页应复用管理员侧栏", nav.contains("/WEB-INF/includes/admin-nav.jspf"));

        String topbar = read("webapp/WEB-INF/includes/staff-topbar.jspf");
        assertTrue("检票页应复用售票员顶栏", topbar.contains("/WEB-INF/includes/seller-topbar.jspf"));
        assertTrue("检票页应复用管理员顶栏", topbar.contains("/WEB-INF/includes/admin-topbar.jspf"));

        String sellerNav = read("webapp/WEB-INF/includes/seller-nav.jspf");
        assertTrue("售票员侧栏缺少“我的业绩”", sellerNav.contains("我的业绩"));
        assertTrue("售票员侧栏缺少业绩入口", sellerNav.contains("/seller/performance"));

        String servlet = read("java/com/ferry/servlet/CheckInServlet.java");
        assertTrue("管理员检票后应回到管理员路径", servlet.contains("\"/admin/checkin\""));
        assertTrue("检票跳转应根据角色选择路径", servlet.contains("checkinPath(u)"));
    }

    private String read(String relativePath) throws IOException {
        Path path = ROOT.resolve(relativePath);
        assertTrue("文件不存在：" + path.toAbsolutePath(), Files.isRegularFile(path));
        return Files.readString(path, StandardCharsets.UTF_8);
    }
}
