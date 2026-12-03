package com.tufu.movie.content.movie.entity;

import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.Set;

import com.tufu.movie.common.ContentStatus;
import com.tufu.movie.content.genre.entity.Genre;

import org.hibernate.annotations.Formula;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/**
 * Movie metadata and a reference to its video. The video itself lives in storage
 * ({@link #videoAssetKey}) or at an external URL ({@link #videoUrl}); never in the database.
 */
@Entity
@Table(name = "movies", indexes = @Index(name = "idx_movies_status", columnList = "status"))
@Getter
@Setter
public class Movie {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(columnDefinition = "text")
    private String description;

    @Column(name = "release_year")
    private Integer releaseYear;

    @Column(name = "duration_minutes")
    private Integer durationMinutes;

    @Column(name = "age_rating", length = 10)
    private String ageRating;

    /** Score out of 10, e.g. 8.7. */
    private Double rating;

    @Column(name = "poster_url", length = 1024)
    private String posterUrl;

    @Column(name = "backdrop_url", length = 1024)
    private String backdropUrl;

    @Column(name = "trailer_url", length = 1024)
    private String trailerUrl;

    /** Storage key of an uploaded video, e.g. {@code videos/uuid.mp4}. Takes precedence over videoUrl. */
    @Column(name = "video_asset_id", length = 120)
    private String videoAssetKey;

    /** External video URL (CDN, HLS manifest, ...), used when no asset was uploaded. */
    @Column(name = "video_url", length = 1024)
    private String videoUrl;

    /**
     * Status of the uploaded video's HLS transcode (PENDING, PROCESSING, READY, FAILED);
     * null without an upload or before it was queued. Read-only, from {@code video_renditions}.
     */
    @Formula("(select r.status from video_renditions r where r.asset_key = video_asset_id)")
    private String videoProcessing;

    /** Price in coins. 0 = free to watch. */
    @Column(nullable = false)
    private int price;

    @Column(nullable = false)
    private boolean featured;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private ContentStatus status = ContentStatus.DRAFT;

    @ManyToMany
    @JoinTable(name = "movie_genres",
            joinColumns = @JoinColumn(name = "movie_id"),
            inverseJoinColumns = @JoinColumn(name = "genre_id"))
    private Set<Genre> genres = new LinkedHashSet<>();

    @Column(name = "published_at")
    private Instant publishedAt;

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

    public boolean isFree() {
        return price <= 0;
    }
}
