package com.tufu.movie.content.season.entity;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import com.tufu.movie.content.episode.entity.Episode;
import com.tufu.movie.content.series.entity.Series;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "seasons", uniqueConstraints =
        @UniqueConstraint(name = "uk_season_series_number", columnNames = {"series_id", "season_number"}))
@Getter
@Setter
public class Season {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "series_id", nullable = false)
    private Series series;

    @Column(name = "season_number", nullable = false)
    private int seasonNumber;

    @Column(length = 200)
    private String title;

    @Column(columnDefinition = "text")
    private String description;

    @OneToMany(mappedBy = "season")
    @OrderBy("episodeNumber ASC")
    private List<Episode> episodes = new ArrayList<>();

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
    }
}
