package com.ferry.util;

/** 敏感信息脱敏：页面与导出列表只展示必要片段，避免完整证件/手机号扩散。 */
public final class PrivacyUtil {

    private PrivacyUtil() {
    }

    /** 身份证保留前 6 位和后 4 位，中间固定 8 个星号。 */
    public static String maskIdCard(String idCard) {
        if (idCard == null) return "";
        String value = idCard.trim();
        if (value.length() < 10) return value;
        return value.substring(0, 6) + "********" + value.substring(value.length() - 4);
    }

    /** 手机号保留前 3 位和后 4 位，中间固定 4 个星号。 */
    public static String maskPhone(String phone) {
        if (phone == null) return "";
        String value = phone.trim();
        if (value.length() < 7) return value;
        return value.substring(0, 3) + "****" + value.substring(value.length() - 4);
    }
}
