package com.snaplink.repository;

import com.snaplink.entity.ClickEvent;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/** The database does the grouping, so a link with a million clicks still returns a handful of rows. */
public interface ClickEventRepository extends JpaRepository<ClickEvent, Long> {

    interface DayCount {
        LocalDate getDay();
        long getClicks();
    }

    interface GroupCount {
        String getLabel();
        long getClicks();
    }

    @Query("""
            SELECT CAST(e.clickedAt AS LocalDate) AS day, COUNT(e) AS clicks
            FROM ClickEvent e WHERE e.url.id = :urlId AND e.clickedAt >= :since
            GROUP BY CAST(e.clickedAt AS LocalDate)""")
    List<DayCount> countPerDay(@Param("urlId") Long urlId, @Param("since") Instant since);

    @Query("""
            SELECT COALESCE(e.referrerHost, 'Direct') AS label, COUNT(e) AS clicks
            FROM ClickEvent e WHERE e.url.id = :urlId AND e.clickedAt >= :since
            GROUP BY e.referrerHost ORDER BY COUNT(e) DESC""")
    List<GroupCount> topReferrers(@Param("urlId") Long urlId, @Param("since") Instant since, Limit limit);

    @Query("""
            SELECT CAST(e.device AS String) AS label, COUNT(e) AS clicks
            FROM ClickEvent e WHERE e.url.id = :urlId AND e.clickedAt >= :since
            GROUP BY e.device ORDER BY COUNT(e) DESC""")
    List<GroupCount> countPerDevice(@Param("urlId") Long urlId, @Param("since") Instant since);

    @Query("""
            SELECT e.browser AS label, COUNT(e) AS clicks
            FROM ClickEvent e WHERE e.url.id = :urlId AND e.clickedAt >= :since
            GROUP BY e.browser ORDER BY COUNT(e) DESC""")
    List<GroupCount> countPerBrowser(@Param("urlId") Long urlId, @Param("since") Instant since);
}
