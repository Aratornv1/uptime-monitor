package com.uptimemonitor.web.html;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class HtmlTest {

    @Test
    void escapesSpecialCharacters() {
        assertEquals("&lt;script&gt;alert(&quot;1&quot;)&lt;/script&gt; &amp; &#39;x&#39;",
                Html.escape("<script>alert(\"1\")</script> & 'x'"));
    }

    @Test
    void keepsOtherTextUnchanged() {
        assertEquals("Мій сайт 🚀 100%", Html.escape("Мій сайт 🚀 100%"));
    }

    @Test
    void escapesThePageTitle() {
        assertTrue(Page.forVisitors("<b>", "").contains("<title>&lt;b&gt;</title>"));
    }
}
