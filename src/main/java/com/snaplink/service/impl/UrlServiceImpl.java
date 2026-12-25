package com.snaplink.service.impl;

import com.snaplink.dto.LinkAnalytics;
import com.snaplink.dto.LinkAnalytics.DailyClicks;
import com.snaplink.dto.LinkAnalytics.LabelCount;
import com.snaplink.dto.PageResponse;
import com.snaplink.dto.UrlRequest;
import com.snaplink.dto.UrlResponse;
import com.snaplink.dto.UrlUpdateRequest;
import com.snaplink.dto.UserStats;
import com.snaplink.entity.ClickEvent;
import com.snaplink.entity.Url;
import com.snaplink.entity.User;
import com.snaplink.exception.BadRequestException;
import com.snaplink.exception.DuplicateAliasException;
import com.snaplink.exception.ExpiredURLException;
import com.snaplink.exception.ResourceNotFoundException;
import com.snaplink.exception.UnauthorizedException;
import com.snaplink.mapper.UrlMapper;
import com.snaplink.repository.ClickEventRepository;
import com.snaplink.repository.ClickEventRepository.DayCount;
import com.snaplink.repository.ClickEventRepository.GroupCount;
import com.snaplink.repository.UrlRepository;
import com.snaplink.repository.UserRepository;
import com.snaplink.service.UrlService;
import com.snaplink.util.Base62Util;
import com.snaplink.util.ClickSource;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Limit;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URI;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class UrlServiceImpl implements UrlService {

    private static final int MAX_CODE_ATTEMPTS = 5;
    private static final int MAX_PAGE_SIZE = 100;
    private static final int MAX_ANALYTICS_DAYS = 90;
    private static final int TOP_REFERRERS = 5;

    /** Only these reach the ORDER BY clause; anything else from the client is a 400. */
    private static final Set<String> SORTABLE_FIELDS = Set.of("createdAt", "clickCount", "originalUrl", "expiresAt");

    /** Short links live at the root path, so an alias must not hide an API or frontend route. */
    private static final Set<String> RESERVED_ALIASES = Set.of(
            "auth", "urls", "users", "actuator", "error", "swagger-ui", "v3",
            "login", "register", "dashboard", "profile", "links", "assets", "api", "admin");

    private final UrlRepository urlRepository;
    private final UserRepository userRepository;
    private final ClickEventRepository clickEventRepository;
    private final UrlMapper urlMapper;

    @Override
    @Transactional
    public UrlResponse createShortUrl(UrlRequest request, String userEmail) {
        User user = findUser(userEmail);
        String alias = normalizeAlias(request.getCustomAlias());
        if (alias != null) {
            requireAliasAvailable(alias);
        }

        Url saved = urlRepository.save(Url.builder()
                .originalUrl(cleanDestination(request.getOriginalUrl()))
                .shortCode(generateUniqueCode())
                .customAlias(alias)
                .expiresAt(request.getExpiresAt())
                .user(user)
                .build());
        log.info("Created link id={} code={}", saved.getId(), saved.getShortCode());
        return urlMapper.toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public UrlResponse getUrlById(Long id, String userEmail) {
        return urlMapper.toResponse(findOwnedUrl(id, userEmail));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<UrlResponse> getUserUrls(String userEmail, String search, int page, int size,
                                                 String sortBy, String sortDirection) {
        if (!SORTABLE_FIELDS.contains(sortBy)) {
            throw new BadRequestException("Cannot sort by '" + sortBy + "'");
        }
        Sort.Direction direction = Sort.Direction.fromOptionalString(sortDirection)
                .orElseThrow(() -> new BadRequestException("sortDirection must be 'asc' or 'desc'"));
        // The id tie-breaker keeps pages stable when many rows share the same value
        Sort sort = Sort.by(direction, sortBy).and(Sort.by(direction, "id"));
        PageRequest pageable = PageRequest.of(Math.max(page, 0), Math.clamp(size, 1, MAX_PAGE_SIZE), sort);

        return PageResponse.from(urlRepository
                .searchUserUrls(findUser(userEmail), search == null ? "" : search.trim(), pageable)
                .map(urlMapper::toResponse));
    }

    @Override
    @Transactional
    public UrlResponse updateUrl(Long id, UrlUpdateRequest request, String userEmail) {
        Url url = findOwnedUrl(id, userEmail);

        String alias = normalizeAlias(request.getCustomAlias());
        if (alias != null && !alias.equals(url.getCustomAlias())) {
            requireAliasAvailable(alias);
        }
        Instant expiresAt = request.getExpiresAt();
        if (expiresAt != null && !Objects.equals(expiresAt, url.getExpiresAt()) && !expiresAt.isAfter(Instant.now())) {
            throw new BadRequestException("Expiration date must be in the future");
        }

        url.setCustomAlias(alias);
        url.setOriginalUrl(cleanDestination(request.getOriginalUrl()));
        url.setExpiresAt(expiresAt);
        url.setActive(request.isActive());
        return urlMapper.toResponse(urlRepository.save(url));
    }

    @Override
    @Transactional
    public void deleteUrl(Long id, String userEmail) {
        urlRepository.delete(findOwnedUrl(id, userEmail));
        log.info("Deleted link id={}", id);
    }

    @Override
    @Transactional(readOnly = true)
    public UserStats getStats(String userEmail) {
        return urlRepository.statsFor(userEmail, Instant.now());
    }

    @Override
    @Transactional(readOnly = true)
    public LinkAnalytics getAnalytics(Long id, int days, String userEmail) {
        if (days < 1 || days > MAX_ANALYTICS_DAYS) {
            throw new BadRequestException("days must be between 1 and " + MAX_ANALYTICS_DAYS);
        }
        Url url = findOwnedUrl(id, userEmail);
        LocalDate firstDay = LocalDate.now(ZoneOffset.UTC).minusDays(days - 1L);
        Instant since = firstDay.atStartOfDay(ZoneOffset.UTC).toInstant();

        Map<LocalDate, Long> counted = clickEventRepository.countPerDay(id, since).stream()
                .collect(Collectors.toMap(DayCount::getDay, DayCount::getClicks));
        // SQL returns only days that had clicks; the chart needs the empty ones too
        List<DailyClicks> perDay = firstDay.datesUntil(firstDay.plusDays(days))
                .map(day -> new DailyClicks(day, counted.getOrDefault(day, 0L)))
                .toList();

        return new LinkAnalytics(
                urlMapper.toResponse(url),
                days,
                perDay.stream().mapToLong(DailyClicks::clicks).sum(),
                perDay,
                toLabelCounts(clickEventRepository.topReferrers(id, since, Limit.of(TOP_REFERRERS))),
                toLabelCounts(clickEventRepository.countPerDevice(id, since)),
                toLabelCounts(clickEventRepository.countPerBrowser(id, since)));
    }

    @Override
    @Transactional
    public String resolveAndRecordClick(String shortCodeOrAlias, ClickSource source) {
        Url url = urlRepository.findByShortCodeOrCustomAlias(shortCodeOrAlias)
                .orElseThrow(() -> new ResourceNotFoundException("Short URL not found: " + shortCodeOrAlias));
        Instant now = Instant.now();
        if (!url.isActive()) {
            throw new ExpiredURLException("This short URL has been deactivated");
        }
        // Expiry is worked out from the date, never stored as a second flag that could disagree with it
        if (url.isExpiredAt(now)) {
            throw new ExpiredURLException("This short URL has expired");
        }

        urlRepository.incrementClickCount(url.getId());
        clickEventRepository.save(ClickEvent.builder()
                .url(url)
                .clickedAt(now)
                .referrerHost(source.referrerHost())
                .device(source.device())
                .browser(source.browser())
                .build());
        return url.getOriginalUrl();
    }

    private User findUser(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    private Url findOwnedUrl(Long id, String userEmail) {
        Url url = urlRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("URL not found with id: " + id));
        if (!url.getUser().getEmail().equalsIgnoreCase(userEmail)) {
            throw new UnauthorizedException("You are not authorized to access or modify this URL resource");
        }
        return url;
    }

    private String normalizeAlias(String alias) {
        if (alias == null || alias.isBlank()) {
            return null;
        }
        String trimmed = alias.trim();
        if (RESERVED_ALIASES.contains(trimmed.toLowerCase(Locale.ROOT))) {
            throw new BadRequestException("The alias '" + trimmed + "' is reserved. Please choose another one.");
        }
        return trimmed;
    }

    /**
     * Gives a friendly error in the normal case. If two requests pass this check together,
     * the unique constraint stops the second one and the exception handler returns 409.
     */
    private void requireAliasAvailable(String alias) {
        if (isTaken(alias)) {
            throw new DuplicateAliasException("Custom alias '" + alias + "' is already in use");
        }
    }

    private String generateUniqueCode() {
        for (int attempt = 0; attempt < MAX_CODE_ATTEMPTS; attempt++) {
            String code = Base62Util.generateShortCode();
            if (!isTaken(code)) {
                return code;
            }
        }
        throw new IllegalStateException("No free short code after " + MAX_CODE_ATTEMPTS + " attempts");
    }

    private boolean isTaken(String code) {
        return urlRepository.existsByShortCode(code) || urlRepository.existsByCustomAlias(code);
    }

    /** Already checked by @HttpUrl. Non-ASCII characters are escaped so the Location header is valid. */
    private String cleanDestination(String originalUrl) {
        String destination = URI.create(originalUrl.trim()).toASCIIString();
        if (destination.length() > 2048) {
            throw new BadRequestException("URL must be at most 2048 characters");
        }
        if (urlMapper.isOwnUrl(destination)) {
            throw new BadRequestException("This is already a SnapLink URL");
        }
        return destination;
    }

    private List<LabelCount> toLabelCounts(List<GroupCount> rows) {
        return rows.stream().map(row -> new LabelCount(row.getLabel(), row.getClicks())).toList();
    }
}
