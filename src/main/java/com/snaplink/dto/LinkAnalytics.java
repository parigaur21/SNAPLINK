package com.snaplink.dto;

import java.time.LocalDate;
import java.util.List;

/** Click breakdown for one link. {@code link.clickCount} is all-time; everything else covers the period. */
public record LinkAnalytics(
        UrlResponse link,
        int days,
        long clicksInPeriod,
        List<DailyClicks> clicksPerDay,
        List<LabelCount> referrers,
        List<LabelCount> devices,
        List<LabelCount> browsers) {

    /** Dates are UTC days. */
    public record DailyClicks(LocalDate date, long clicks) {
    }

    public record LabelCount(String label, long clicks) {
    }
}
