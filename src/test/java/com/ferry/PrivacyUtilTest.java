package com.ferry;

import com.ferry.util.PrivacyUtil;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class PrivacyUtilTest {

    @Test
    public void masksIdCardButKeepsVerificationSegments() {
        assertEquals("110101********1234", PrivacyUtil.maskIdCard("110101199001011234"));
        assertEquals("110101********123X", PrivacyUtil.maskIdCard(" 11010119900101123X "));
    }

    @Test
    public void masksPhone() {
        assertEquals("138****5678", PrivacyUtil.maskPhone("13812345678"));
    }

    @Test
    public void leavesShortOrEmptyValuesReadable() {
        assertEquals("", PrivacyUtil.maskIdCard(null));
        assertEquals("", PrivacyUtil.maskPhone(null));
        assertEquals("123", PrivacyUtil.maskIdCard("123"));
        assertEquals("12345", PrivacyUtil.maskPhone("12345"));
    }
}
