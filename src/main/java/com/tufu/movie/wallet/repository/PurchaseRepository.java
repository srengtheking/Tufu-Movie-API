package com.tufu.movie.wallet.repository;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.tufu.movie.wallet.entity.Purchase;

public interface PurchaseRepository extends JpaRepository<Purchase, Long> {

    boolean existsByClient_IdAndMovie_Id(Long clientId, Long movieId);

    boolean existsByClient_IdAndSeries_Id(Long clientId, Long seriesId);

    @Query("select p.movie.id from Purchase p where p.client.id = :clientId and p.movie.id in :movieIds")
    List<Long> findOwnedMovieIds(@Param("clientId") Long clientId, @Param("movieIds") Collection<Long> movieIds);

    @Query("select p.series.id from Purchase p where p.client.id = :clientId and p.series.id in :seriesIds")
    List<Long> findOwnedSeriesIds(@Param("clientId") Long clientId, @Param("seriesIds") Collection<Long> seriesIds);

    @EntityGraph(attributePaths = {"movie", "series"})
    List<Purchase> findByClient_IdOrderByCreatedAtDesc(Long clientId);

    boolean existsByMovie_Id(Long movieId);

    boolean existsBySeries_Id(Long seriesId);
}
