package com.tufu.movie.storage.hls;

import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/**
 * HLS output of one uploaded video, keyed by its storage key ({@code videos/uuid.mp4}).
 * <p>
 * Keyed by the asset rather than by a movie or episode because transcoding starts at
 * upload time, before the video is attached to a title, and one upload can back several
 * titles. Movies and episodes read the status through a formula column
 * ({@code videoProcessing}).
 */
@Entity
@Table(name = "video_renditions")
@Getter
@Setter
public class VideoRendition {

    @Id
    @Column(name = "asset_key", length = 120)
    private String assetKey;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private HlsStatus status;

    /** Comma-separated rendition heights once READY, e.g. {@code 360,480,720}. */
    @Column(length = 64)
    private String heights;

    @Column(length = 1000)
    private String error;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public VideoRendition() {
    }

    public VideoRendition(String assetKey, HlsStatus status) {
        this.assetKey = assetKey;
        this.status = status;
    }

    public List<Integer> heightList() {
        if (heights == null || heights.isBlank()) {
            return List.of();
        }
        return Arrays.stream(heights.split(",")).map(String::trim).map(Integer::valueOf).toList();
    }

    public void setHeightList(List<Integer> values) {
        this.heights = values == null || values.isEmpty() ? null
                : values.stream().map(String::valueOf).collect(Collectors.joining(","));
    }

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
        updatedAt = createdAt;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }
}
