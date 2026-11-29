package com.ferry;

import com.ferry.util.DbErrorUtil;
import org.junit.Test;

import java.sql.SQLException;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class DbErrorUtilTest {

    @Test
    public void keepsBusinessValidationMessages() {
        SQLException business = new SQLException("座位数不能少于已售座位数 3");
        assertFalse(DbErrorUtil.isDatabaseFailure(business));
        assertEquals("座位数不能少于已售座位数 3",
                DbErrorUtil.message(business, "操作失败，请稍后重试"));
    }

    @Test
    public void hidesDriverMessagesAndRecognizesUniqueConstraint() {
        SQLException driver = new SQLException(
                "Violation of UNIQUE KEY constraint 'UQ_route'", "23000", 2627);
        assertTrue(DbErrorUtil.isDatabaseFailure(driver));
        assertTrue(DbErrorUtil.violatesUnique(driver, "UQ_route"));
        assertFalse(DbErrorUtil.violatesUnique(driver, "UQ_ship"));
        assertEquals("保存失败，请稍后重试",
                DbErrorUtil.message(driver, "保存失败，请稍后重试"));
    }

    @Test
    public void checksNestedDriverExceptions() {
        SQLException outer = new SQLException("outer");
        outer.setNextException(new SQLException("duplicate", "23000", 2601));
        assertTrue(DbErrorUtil.isDatabaseFailure(outer));
        assertTrue(DbErrorUtil.violatesUnique(outer, null));
    }
}
