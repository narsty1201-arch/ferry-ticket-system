package com.ferry.util;

import java.sql.SQLException;

/** 数据库异常分类：保留业务校验提示，隐藏驱动/表结构细节。 */
public final class DbErrorUtil {

    private DbErrorUtil() {
    }

    /** 由 DAO 主动抛出的业务异常通常没有 SQLState/错误码；驱动异常两者至少有一个。 */
    public static boolean isDatabaseFailure(SQLException error) {
        for (SQLException current = error; current != null; current = current.getNextException()) {
            String state = current.getSQLState();
            if ((state != null && !state.trim().isEmpty()) || current.getErrorCode() != 0) {
                return true;
            }
        }
        return false;
    }

    /** 唯一键/唯一索引冲突（SQL Server 2601/2627），可按约束名进一步区分。 */
    public static boolean violatesUnique(SQLException error, String constraintName) {
        for (SQLException current = error; current != null; current = current.getNextException()) {
            int code = current.getErrorCode();
            if (code != 2601 && code != 2627) continue;
            String message = current.getMessage();
            if (constraintName == null || (message != null && message.contains(constraintName))) {
                return true;
            }
        }
        return false;
    }

    /** 业务校验异常返回原始提示；数据库驱动异常统一返回安全文案。 */
    public static String message(SQLException error, String fallback) {
        if (error != null && !isDatabaseFailure(error)) {
            String message = error.getMessage();
            if (message != null && !message.trim().isEmpty()) return message.trim();
        }
        return fallback;
    }
}
