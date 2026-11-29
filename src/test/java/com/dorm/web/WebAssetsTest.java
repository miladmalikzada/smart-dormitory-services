package com.dorm.web;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

/** Guards the website files: no browser dialogs, no inline code (the CSP forbids it), valid input patterns. */
class WebAssetsTest {
    private static String read(String name) throws IOException {
        try (var in = WebAssetsTest.class.getResourceAsStream("/web/" + name)) {
            assertNotNull(in, name);
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    @Test void noBrowserDialogsInTheScript() throws IOException {
        String js = read("app.js");
        for (String banned : new String[] {"prompt(", "confirm(", "alert("}) {
            Matcher m = Pattern.compile("(?<![A-Za-z.])" + Pattern.quote(banned)).matcher(js);
            assertFalse(m.find(), banned + " would open a plain browser box; use dialog() or confirmBox()");
        }
    }

    @Test void noInlineScriptsOrStylesInThePage() throws IOException {
        String html = read("index.html");
        assertFalse(Pattern.compile("<script(?![^>]*\\bsrc=)[^>]*>").matcher(html).find(), "inline <script>");
        assertFalse(html.contains("<style"), "inline <style>");
        assertFalse(Pattern.compile("\\sstyle=").matcher(html).find(), "style attribute");
        assertFalse(Pattern.compile("\\son[a-z]+=").matcher(html).find(), "inline event handler");
    }

    @Test void patternAttributesAreValidForTheBrowser() throws IOException {
        Matcher m = Pattern.compile("pattern=\"([^\"]*)\"").matcher(read("index.html"));
        int found = 0;
        while (m.find()) {
            found++;
            String p = m.group(1);
            assertDoesNotThrow(() -> Pattern.compile(p), p);
            // Chrome compiles patterns with the "v" flag, where a dash at the end of a class must be escaped
            assertFalse(p.matches(".*[^\\\\]-\\].*"), "unescaped dash before ] in " + p);
        }
        assertTrue(found >= 1);
    }
}
