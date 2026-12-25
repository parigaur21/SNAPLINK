package com.snaplink.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(name = "click_events")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
@Builder
public class ClickEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "url_id", nullable = false, updatable = false)
    private Url url;

    @Column(name = "clicked_at", nullable = false, updatable = false)
    private Instant clickedAt;

    /** Host only, e.g. "google.com". Null when the visitor came directly. */
    @Column(name = "referrer_host")
    private String referrerHost;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20, columnDefinition = "varchar(20)")
    private DeviceType device;

    @Column(nullable = false, length = 20)
    private String browser;
}
