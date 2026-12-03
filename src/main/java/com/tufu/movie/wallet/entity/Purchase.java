package com.tufu.movie.wallet.entity;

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

/**
 * A title the client bought with coins: either a movie or a whole series (all episodes).
 * Separate nullable foreign keys, with a check that exactly one is set, keep referential
 * integrity that a polymorphic content_type/content_id pair could not.
 */
@Entity
@Table(name = "purchases", uniqueConstraints = {
        @UniqueConstraint(name = "uk_purchase_client_movie", columnNames = {"client_id", "movie_id"}),
        @UniqueConstraint(name = "uk_purchase_client_series", columnNames = {"client_id", "series_id"})
})
@Check(name = "ck_purchase_one_target", constraints = "(movie_id is null) <> (series_id is null)")
@Getter
@Setter
public class Purchase {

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

    /** Coins paid. */
    @Column(nullable = false)
    private int price;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
    }
}
