package com.ferry;

import com.ferry.util.HtmlUtil;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class HtmlUtilTest {
    @Test
    public void escapesTextForHtmlTextAndAttributes() {
        assertEquals("&lt;script&gt;alert(&quot;x&quot;)&lt;/script&gt;",
                HtmlUtil.escape("<script>alert(\"x\")</script>"));
        assertEquals("a&amp;b&#39;c", HtmlUtil.escape("a&b'c"));
        assertEquals("", HtmlUtil.escape(null));
    }
}
