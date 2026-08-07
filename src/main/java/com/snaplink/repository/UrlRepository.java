package com.snaplink.repository;

import com.snaplink.entity.Url;
import com.snaplink.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UrlRepository extends JpaRepository<Url, Long> {

    Optional<Url> findByShortCode(String shortCode);

    Optional<Url> findByCustomAlias(String customAlias);

    boolean existsByShortCode(String shortCode);

    boolean existsByCustomAlias(String customAlias);

    @Query("SELECT u FROM Url u WHERE u.shortCode = :code OR u.customAlias = :code")
    Optional<Url> findByShortCodeOrCustomAlias(@Param("code") String code);

    @Query("SELECT u FROM Url u WHERE u.user = :user AND " +
           "(:search IS NULL OR :search = '' OR " +
           "LOWER(u.originalUrl) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
           "LOWER(u.shortCode) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
           "LOWER(u.customAlias) LIKE LOWER(CONCAT('%', :search, '%')))")
    Page<Url> searchUserUrls(@Param("user") User user, @Param("search") String search, Pageable pageable);
}
