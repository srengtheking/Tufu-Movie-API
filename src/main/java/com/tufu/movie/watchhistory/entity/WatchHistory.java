package com.tufu.movie.watchhistory.entity;

import java.time.Instant;

import org.hibernate.annotations.Check;

import com.tufu.movie.client.entity.Client;
import com.tufu.movie.content.episode.entity.Episode;
import com.tufu.movie.content.movie.entity.Movie;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.Setter;

/**
 * Playback progress for one movie or one episode. One row per client per title,
 * updated in place.
 */
@Entity
@Table(name = "watch_history", uniqueConstraints = {
                @UniqueConstraint(name = "uk_history_client_movie", columnNames = { "client_id", "movie_id" }),
                @UniqueConstraint(name = "uk_history_client_episode", columnNames = { "client_id", "episode_id" })
}, indexes = @Index(name = "idx_history_client_updated", columnList = "client_id, updated_at"))
@Check(name = "ck_history_one_target", constraints = "(movie_id is null) <> (episode_id is null)")
@Getter
@Setter
public class WatchHistory {

        @Id
        @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Long id;

        @ManyToOne(fetch = FetchType.LAZY, optional = false)
        @JoinColumn(name = "client_id", nullable = false)
        private Client client;

        @ManyToOne(fetch = FetchType.LAZY)
        @JoinColumn(name = "movie_id")
        private Movie movie;

        @ManyToOne(fetch = FetchType.LAZY)
        @JoinColumn(name = "episode_id")
        private Episode episode;

        @Column(name = "progress_seconds", nullable = false)
        private int progressSeconds;

        @Column(name = "duration_seconds")
        private Integer durationSeconds;

        @Column(nullable = false)
        private boolean completed;

        @Column(name = "updated_at", nullable = false)
        private Instant updatedAt;
}
