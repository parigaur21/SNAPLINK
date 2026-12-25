package com.snaplink.util;

import com.snaplink.entity.DeviceType;

import java.net.URI;
import java.util.Locale;

/** What we keep about a visitor, derived from two request headers. */
public record ClickSource(String referrerHost, DeviceType device, String browser) {

    public static ClickSource from(String referrer, String userAgent) {
        String ua = userAgent == null ? "" : userAgent.toLowerCase(Locale.ROOT);
        return new ClickSource(hostOf(referrer), deviceOf(ua), browserOf(ua));
    }

    private static String hostOf(String referrer) {
        if (referrer == null || referrer.isBlank()) {
            return null;
        }
        try {
            String host = URI.create(referrer.trim()).getHost();
            if (host == null || host.length() > 255) {
                return null;
            }
            host = host.toLowerCase(Locale.ROOT);
            return host.startsWith("www.") ? host.substring(4) : host;
        } catch (IllegalArgumentException e) {
            return null; // a malformed header must never break the redirect
        }
    }

    private static DeviceType deviceOf(String ua) {
        if (ua.isBlank()) return DeviceType.UNKNOWN;
        if (containsAny(ua, "bot", "crawler", "spider", "preview", "facebookexternalhit")) return DeviceType.BOT;
        // Android tablets send "android" without "mobile"
        if (ua.contains("ipad") || ua.contains("tablet") || (ua.contains("android") && !ua.contains("mobile"))) {
            return DeviceType.TABLET;
        }
        if (containsAny(ua, "mobile", "iphone")) return DeviceType.MOBILE;
        if (containsAny(ua, "windows", "macintosh", "linux", "cros")) return DeviceType.DESKTOP;
        return DeviceType.UNKNOWN;
    }

    private static String browserOf(String ua) {
        // Order matters: Edge and Opera also contain "chrome", and Chrome also contains "safari"
        if (containsAny(ua, "edg/", "edga/", "edgios/")) return "Edge";
        if (containsAny(ua, "opr/", "opera")) return "Opera";
        if (containsAny(ua, "firefox/", "fxios/")) return "Firefox";
        if (containsAny(ua, "chrome/", "crios/")) return "Chrome";
        if (ua.contains("safari/")) return "Safari";
        return "Other";
    }

    private static boolean containsAny(String text, String... parts) {
        for (String part : parts) {
            if (text.contains(part)) return true;
        }
        return false;
    }
}
