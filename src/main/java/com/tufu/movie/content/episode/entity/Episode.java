package com.tufu.movie.content.episode.entity;

import java.time.Instant;

import com.tufu.movie.common.ContentStatus;
import com.tufu.movie.content.season.entity.Season;

import org.hibernate.annotations.Formula;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "episodes", uniqueConstraints = @UniqueConstraint(name = "uk_episode_season_number", columnNames = {
        "season_id", "episode_number" }))
@Getter
@Setter
public class Episode {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "season_id", nullable = false)
    private Season season;

    @Column(name = "episode_number", nullable = false)
    private int episodeNumber;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(columnDefinition = "text")
    private String description;

    @Column(name = "duration_minutes")
    private Integer durationMinutes;

    @Column(name = "thumbnail_url", length = 1024)
    private String thumbnailUrl;

    @Column(name = "video_asset_id", length = 120)
    private String videoAssetKey;

    @Column(name = "video_url", length = 1024)
    private String videoUrl;

    /**
     * Status of the uploaded video's HLS transcode (PENDING, PROCESSING, READY,
     * FAILED);
     * null without an upload or before it was queued. Read-only, from
     * {@code video_renditions}.
     */
    @Formula("(select r.status from video_renditions r where r.asset_key = video_asset_id)")
    private String videoProcessing;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private ContentStatus status = ContentStatus.DRAFT;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
        updatedAt = createdAt;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }

    public boolean hasVideo() {
        return (videoAssetKey != null && !videoAssetKey.isBlank()) || (videoUrl != null && !videoUrl.isBlank());
    }

    public boolean isPublished() {
        return status == ContentStatus.PUBLISHED;
    }
}
