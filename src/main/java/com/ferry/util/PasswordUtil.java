package com.ferry.util;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * 密码哈希：新密码统一使用带随机盐的 PBKDF2-HMAC-SHA256。
 *
 * 存储格式：{@code pbkdf2-sha256$迭代次数$盐(Base64)$摘要(Base64)}。
 * 旧的无盐 MD5 仍可校验，但只用于登录兼容；登录成功后会立即升级为新格式。
 */
public final class PasswordUtil {

    public static final String PREFIX = "pbkdf2-sha256";
    public static final int ITERATIONS = 120_000;

    private static final int SALT_BYTES = 16;
    private static final int KEY_BITS = 256;
    private static final int MAX_ITERATIONS = 1_000_000;
    private static final SecureRandom RANDOM = new SecureRandom();

    private PasswordUtil() {
    }

    /** 生成带随机盐的新密码摘要。 */
    public static String hash(String rawPassword) {
        String value = rawPassword == null ? "" : rawPassword;
        byte[] salt = new byte[SALT_BYTES];
        RANDOM.nextBytes(salt);
        byte[] key = pbkdf2(value, salt, ITERATIONS, KEY_BITS);
        return PREFIX + "$" + ITERATIONS + "$"
                + Base64.getEncoder().encodeToString(salt) + "$"
                + Base64.getEncoder().encodeToString(key);
    }

    /** 校验密码，同时兼容历史 MD5 摘要；存储值损坏时返回 false 而不抛异常。 */
    public static boolean verify(String rawPassword, String stored) {
        if (rawPassword == null || stored == null) return false;
        String value = stored.trim();
        if (isLegacyMd5(value)) {
            byte[] expected = value.toLowerCase().getBytes(StandardCharsets.US_ASCII);
            byte[] actual = MD5Util.md5(rawPassword).getBytes(StandardCharsets.US_ASCII);
            return MessageDigest.isEqual(expected, actual);
        }
        String[] parts = value.split("\\$");
        if (parts.length != 4 || !PREFIX.equals(parts[0])) return false;
        int iterations;
        byte[] salt;
        byte[] expected;
        try {
            iterations = Integer.parseInt(parts[1]);
            salt = Base64.getDecoder().decode(parts[2]);
            expected = Base64.getDecoder().decode(parts[3]);
        } catch (IllegalArgumentException e) {
            return false;
        }
        if (iterations < 1_000 || iterations > MAX_ITERATIONS) return false;
        if (salt.length < 8 || salt.length > 64) return false;
        if (expected.length < 16 || expected.length > 64) return false;
        byte[] actual = pbkdf2(rawPassword, salt, iterations, expected.length * 8);
        return MessageDigest.isEqual(expected, actual);
    }

    /** 历史 MD5 或缺失摘要需要升级；新格式不需要。 */
    public static boolean needsUpgrade(String stored) {
        return stored == null || !stored.trim().startsWith(PREFIX + "$");
    }

    private static boolean isLegacyMd5(String value) {
        if (value.length() != 32) return false;
        for (int i = 0; i < value.length(); i++) {
            char c = Character.toLowerCase(value.charAt(i));
            boolean hex = (c >= '0' && c <= '9') || (c >= 'a' && c <= 'f');
            if (!hex) return false;
        }
        return true;
    }

    private static byte[] pbkdf2(String password, byte[] salt, int iterations, int bits) {
        PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, iterations, bits);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(spec).getEncoded();
        } catch (Exception e) {
            throw new IllegalStateException("无法计算密码摘要", e);
        } finally {
            spec.clearPassword();
        }
    }
}
