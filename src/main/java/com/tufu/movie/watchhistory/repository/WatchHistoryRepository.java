package com.tufu.movie.watchhistory.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.tufu.movie.watchhistory.entity.WatchHistory;

public interface WatchHistoryRepository extends JpaRepository<WatchHistory, Long> {

    @EntityGraph(attributePaths = {"movie", "episode", "episode.season", "episode.season.series"})
    Page<WatchHistory> findByClient_Id(Long clientId, Pageable pageable);

    Optional<WatchHistory> findByIdAndClient_Id(Long id, Long clientId);

    Optional<WatchHistory> findByClient_IdAndMovie_Id(Long clientId, Long movieId);

    Optional<WatchHistory> findByClient_IdAndEpisode_Id(Long clientId, Long episodeId);

    @Query("select h from WatchHistory h where h.client.id = :clientId and h.movie.id in :movieIds")
    List<WatchHistory> findForMovies(@Param("clientId") Long clientId, @Param("movieIds") Collection<Long> movieIds);

    @Query("select h from WatchHistory h where h.client.id = :clientId and h.episode.id in :episodeIds")
    List<WatchHistory> findForEpisodes(@Param("clientId") Long clientId, @Param("episodeIds") Collection<Long> episodeIds);

    @Modifying
    @Query("delete from WatchHistory h where h.movie.id = :movieId")
    void deleteByMovieId(@Param("movieId") Long movieId);

    @Modifying
    @Query("delete from WatchHistory h where h.episode.id in :episodeIds")
    void deleteByEpisodeIds(@Param("episodeIds") Collection<Long> episodeIds);
}
