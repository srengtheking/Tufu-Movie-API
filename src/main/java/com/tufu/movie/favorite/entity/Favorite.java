package com.tufu.movie.favorite.entity;

import java.time.Instant;

import org.hibernate.annotations.Check;

import com.tufu.movie.client.entity.Client;
import com.tufu.movie.content.movie.entity.Movie;
import com.tufu.movie.content.series.entity.Series;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.Setter;

/** "My List" entry: a movie or a series. Exactly one of the two references is set. */
@Entity
@Table(name = "favorites", uniqueConstraints = {
        @UniqueConstraint(name = "uk_favorite_client_movie", columnNames = {"client_id", "movie_id"}),
        @UniqueConstraint(name = "uk_favorite_client_series", columnNames = {"client_id", "series_id"})
})
@Check(name = "ck_favorite_one_target", constraints = "(movie_id is null) <> (series_id is null)")
@Getter
@Setter
public class Favorite {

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
    @JoinColumn(name = "series_id")
    private Series series;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
    }
}
