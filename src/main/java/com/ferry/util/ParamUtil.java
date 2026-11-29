package com.ferry.util;

import javax.servlet.http.HttpServletRequest;
import java.util.Locale;

/** 表单参数读取：缺失值统一转为空字符串，避免空指针导致 500。 */
public final class ParamUtil {

    private ParamUtil() {
    }

    public static String trim(HttpServletRequest req, String name) {
        String value = req == null ? null : req.getParameter(name);
        return value == null ? "" : value.trim();
    }

    public static String upperTrim(HttpServletRequest req, String name) {
        return trim(req, name).toUpperCase(Locale.ROOT);
    }
}
