package com.tufu.movie.favorite.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.tufu.movie.favorite.entity.Favorite;

public interface FavoriteRepository extends JpaRepository<Favorite, Long> {

    @EntityGraph(attributePaths = {"movie", "series"})
    List<Favorite> findByClient_IdOrderByCreatedAtDesc(Long clientId);

    Optional<Favorite> findByIdAndClient_Id(Long id, Long clientId);

    Optional<Favorite> findByClient_IdAndMovie_Id(Long clientId, Long movieId);

    Optional<Favorite> findByClient_IdAndSeries_Id(Long clientId, Long seriesId);

    @Query("select f from Favorite f where f.client.id = :clientId and f.movie.id in :movieIds")
    List<Favorite> findForMovies(@Param("clientId") Long clientId, @Param("movieIds") Collection<Long> movieIds);

    @Query("select f from Favorite f where f.client.id = :clientId and f.series.id in :seriesIds")
    List<Favorite> findForSeries(@Param("clientId") Long clientId, @Param("seriesIds") Collection<Long> seriesIds);

    @Modifying
    @Query("delete from Favorite f where f.movie.id = :movieId")
    void deleteByMovieId(@Param("movieId") Long movieId);

    @Modifying
    @Query("delete from Favorite f where f.series.id = :seriesId")
    void deleteBySeriesId(@Param("seriesId") Long seriesId);
}
