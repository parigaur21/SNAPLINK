package com.snaplink.repository;

import com.snaplink.dto.UserStats;
import com.snaplink.entity.Url;
import com.snaplink.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;

public interface UrlRepository extends JpaRepository<Url, Long> {

    boolean existsByShortCode(String shortCode);

    boolean existsByCustomAlias(String customAlias);

    @Query("SELECT u FROM Url u WHERE u.shortCode = :code OR u.customAlias = :code")
    Optional<Url> findByShortCodeOrCustomAlias(@Param("code") String code);

    /**
     * Adds one inside the database. Reading the count in Java and saving count + 1
     * loses clicks when two visitors arrive at the same moment.
     */
    @Modifying
    @Query("UPDATE Url u SET u.clickCount = u.clickCount + 1 WHERE u.id = :id")
    void incrementClickCount(@Param("id") Long id);

    @Query("SELECT u FROM Url u WHERE u.user = :user AND " +
           "(:search = '' OR " +
           "LOWER(u.originalUrl) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
           "LOWER(u.shortCode) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
           "LOWER(u.customAlias) LIKE LOWER(CONCAT('%', :search, '%')))")
    Page<Url> searchUserUrls(@Param("user") User user, @Param("search") String search, Pageable pageable);

    @Query("""
            SELECT new com.snaplink.dto.UserStats(
                COUNT(u),
                COALESCE(SUM(CASE WHEN u.active = true AND (u.expiresAt IS NULL OR u.expiresAt > :now) THEN 1L ELSE 0L END), 0L),
                COALESCE(SUM(u.clickCount), 0L))
            FROM Url u WHERE u.user.email = :email""")
    UserStats statsFor(@Param("email") String email, @Param("now") Instant now);
}
