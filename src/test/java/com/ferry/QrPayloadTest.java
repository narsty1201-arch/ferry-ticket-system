package com.ferry;

import com.ferry.util.QrCodeUtil;
import com.ferry.util.QrPayload;
import org.junit.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/** 二维码票码格式：新票码可解析，历史票码继续可用，非法内容被拒绝。 */
public class QrPayloadTest {

    @Test
    public void newTokenIsShortUniqueAndParseable() {
        Set<String> tokens = new HashSet<String>();
        for (int i = 0; i < 500; i++) {
            String token = QrCodeUtil.newToken();
            assertTrue(token, token.startsWith("FT1-"));
            assertTrue(token, token.length() <= 50);
            assertTrue("重复票码：" + token, tokens.add(token));

            QrPayload payload = QrPayload.parse(token);
            assertNotNull(payload);
            assertEquals(QrPayload.Kind.TOKEN, payload.getKind());
            assertEquals(token, payload.getToken());
        }
    }

    @Test
    public void lowercaseTokenFromManualInputIsNormalized() {
        QrPayload payload = QrPayload.parse(" ft1-7kq2m9xz4a5b6c7d\n");
        assertNotNull(payload);
        assertEquals("FT1-7KQ2M9XZ4A5B6C7D", payload.getToken());
    }

    @Test
    public void legacySequencePayloadStillParses() {
        QrPayload payload = QrPayload.parse("QR-FD20261129123000123-2");
        assertNotNull(payload);
        assertEquals(QrPayload.Kind.LEGACY_SEQUENCE, payload.getKind());
        assertEquals("FD20261129123000123", payload.getOrderNo());
        assertEquals(2, payload.getTicketSequence());
    }

    @Test
    public void legacyTicketIdPayloadStillParses() {
        QrPayload payload = QrPayload.parse("FERRY-FD20261129123000123-88");
        assertNotNull(payload);
        assertEquals(QrPayload.Kind.LEGACY_TICKET_ID, payload.getKind());
        assertEquals("FD20261129123000123", payload.getOrderNo());
        assertEquals(88, payload.getTicketId());
    }

    @Test
    public void invalidPayloadsAreRejected() {
        assertNull(QrPayload.parse(null));
        assertNull(QrPayload.parse(""));
        assertNull(QrPayload.parse("HELLO"));
        assertNull(QrPayload.parse("FT1-short"));
        assertNull(QrPayload.parse("FT1-7KQ2M9XZ4A5B6C7!"));
        assertNull(QrPayload.parse("QR-ABC-1"));
        assertNull(QrPayload.parse("QR-FD20261129123000123-0"));
        assertNull(QrPayload.parse("FERRY-FD20261129123000123-x"));
        assertNull(QrPayload.parse(repeat('A', 201)));
    }

    @Test
    public void displayFallsBackToResolvableLegacyTicketCode() {
        assertEquals("FT1-7KQ2M9XZ4A5B6C7D",
                QrPayload.display("FT1-7KQ2M9XZ4A5B6C7D", "FD20261129123000123", 7));
        assertEquals("FERRY-FD20261129123000123-7",
                QrPayload.display(null, "FD20261129123000123", 7));
        assertEquals("FERRY-FD20261129123000123-7",
                QrPayload.display("broken value", "FD20261129123000123", 7));
        assertEquals("", QrPayload.display(null, null, 7));
    }

    private static String repeat(char c, int n) {
        StringBuilder sb = new StringBuilder(n);
        for (int i = 0; i < n; i++) sb.append(c);
        return sb.toString();
    }
}
