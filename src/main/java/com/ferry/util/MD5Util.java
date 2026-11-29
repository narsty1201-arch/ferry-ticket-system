package com.ferry.util;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/**
 * 历史密码摘要工具，仅用于校验旧账号的 32 位 MD5。
 * 新密码请使用 {@link PasswordUtil} 的带盐 PBKDF2，不要再用 MD5 保存密码。
 */
public class MD5Util {
    public static String md5(String plain) {
        try {
            MessageDigest md = MessageDigest.getInstance("MD5");
            byte[] bytes = md.digest(plain.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : bytes) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
