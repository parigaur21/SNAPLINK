package com.snaplink.util;

import com.snaplink.entity.DeviceType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class ClickSourceTest {

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 Chrome/131.0 Safari/537.36           | DESKTOP | Chrome
            Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 Chrome/131.0 Safari/537.36 Edg/131.0 | DESKTOP | Edge
            Mozilla/5.0 (Macintosh; Intel Mac OS X 10.15; rv:133.0) Gecko/20100101 Firefox/133.0              | DESKTOP | Firefox
            Mozilla/5.0 (iPhone; CPU iPhone OS 18_0 like Mac OS X) Version/18.0 Mobile/15E148 Safari/604.1    | MOBILE  | Safari
            Mozilla/5.0 (Linux; Android 15; Pixel 9) AppleWebKit/537.36 Chrome/131.0 Mobile Safari/537.36     | MOBILE  | Chrome
            Mozilla/5.0 (Linux; Android 14; SM-X710) AppleWebKit/537.36 Chrome/131.0 Safari/537.36            | TABLET  | Chrome
            Mozilla/5.0 (compatible; Googlebot/2.1; +http://www.google.com/bot.html)                          | BOT     | Other
            """)
    void recognisesDeviceAndBrowser(String userAgent, DeviceType device, String browser) {
        ClickSource source = ClickSource.from(null, userAgent);

        assertEquals(device, source.device());
        assertEquals(browser, source.browser());
    }

    @Test
    void keepsOnlyTheReferrerHost() {
        assertEquals("google.com", ClickSource.from("https://www.Google.com/search?q=private", null).referrerHost());
    }

    @Test
    void survivesMissingOrMalformedHeaders() {
        assertNull(ClickSource.from("not a url %%%", "").referrerHost());
        assertEquals(DeviceType.UNKNOWN, ClickSource.from(null, null).device());
    }
}
