package com.ferry;

import com.ferry.util.MD5Util;
import com.ferry.util.PasswordUtil;
import org.junit.Test;

import java.util.Base64;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

/** 密码摘要：新密码带盐可校验，旧 MD5 可兼容并标记升级，损坏数据不抛异常。 */
public class PasswordUtilTest {

    @Test
    public void hashUsesPbkdf2AndVerifies() {
        String stored = PasswordUtil.hash("S3cret!密码");
        assertTrue(stored, stored.startsWith("pbkdf2-sha256$"));
        assertTrue("摘要长度应兼容 VARCHAR(100)", stored.length() <= 100);
        assertTrue(PasswordUtil.verify("S3cret!密码", stored));
        assertFalse(PasswordUtil.verify("s3cret!密码", stored));
        assertFalse(PasswordUtil.verify("", stored));
    }

    @Test
    public void samePasswordGetsDifferentSaltEveryTime() {
        String first = PasswordUtil.hash("123456");
        String second = PasswordUtil.hash("123456");
        assertNotEquals(first, second);
        assertTrue(PasswordUtil.verify("123456", first));
        assertTrue(PasswordUtil.verify("123456", second));
    }

    @Test
    public void algorithmAndIterationsAreEmbedded() {
        String stored = PasswordUtil.hash("123456");
        String[] parts = stored.split("\\$");
        assertEquals(4, parts.length);
        assertEquals("pbkdf2-sha256", parts[0]);
        assertEquals(String.valueOf(PasswordUtil.ITERATIONS), parts[1]);
        assertEquals(16, Base64.getDecoder().decode(parts[2]).length);
        assertEquals(32, Base64.getDecoder().decode(parts[3]).length);
        assertFalse(PasswordUtil.needsUpgrade(stored));
    }

    @Test
    public void legacyMd5StillVerifiesAndIsMarkedForUpgrade() {
        String legacy = MD5Util.md5("123456");
        assertEquals("e10adc3949ba59abbe56e057f20f883e", legacy);
        assertTrue(PasswordUtil.verify("123456", legacy));
        assertFalse(PasswordUtil.verify("1234567", legacy));
        assertTrue(PasswordUtil.needsUpgrade(legacy));
        assertTrue(PasswordUtil.needsUpgrade(null));
    }

    @Test
    public void malformedStoredValuesAreRejectedWithoutException() {
        String badIterations = "pbkdf2-sha256$abc$AAAAAAAAAAAAAAAAAAAAAA==$"
                + "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=";
        String shortHash = "pbkdf2-sha256$100000$AAAAAAAAAAAAAAAAAAAAAA==$AAAA";
        assertFalse(PasswordUtil.verify("123456", ""));
        assertFalse(PasswordUtil.verify("123456", "not-a-hash"));
        assertFalse(PasswordUtil.verify("123456", badIterations));
        assertFalse(PasswordUtil.verify("123456", shortHash));
        assertFalse(PasswordUtil.verify("123456", "123456"));
        assertFalse(PasswordUtil.verify(null, PasswordUtil.hash("123456")));
        assertFalse(PasswordUtil.verify("123456", null));
    }

    @Test
    public void longPasswordRoundTrips() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 20; i++) sb.append("轮渡-abc-123-");
        String raw = sb.toString();
        String stored = PasswordUtil.hash(raw);
        assertTrue(PasswordUtil.verify(raw, stored));
        assertFalse(PasswordUtil.verify(raw + "x", stored));
    }
}
