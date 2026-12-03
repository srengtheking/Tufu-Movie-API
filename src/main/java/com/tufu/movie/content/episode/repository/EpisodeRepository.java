package com.tufu.movie.content.episode.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.tufu.movie.common.ContentStatus;
import com.tufu.movie.content.episode.entity.Episode;

public interface EpisodeRepository extends JpaRepository<Episode, Long> {

    List<Episode> findBySeason_IdOrderByEpisodeNumberAsc(Long seasonId);

    List<Episode> findBySeason_IdAndStatusOrderByEpisodeNumberAsc(Long seasonId, ContentStatus status);

    @EntityGraph(attributePaths = {"season", "season.series"})
    Optional<Episode> findWithSeriesById(Long id);

    boolean existsBySeason_IdAndEpisodeNumber(Long seasonId, int episodeNumber);

    boolean existsBySeason_IdAndEpisodeNumberAndIdNot(Long seasonId, int episodeNumber, Long id);

    @Query("select coalesce(max(e.episodeNumber), 0) from Episode e where e.season.id = :seasonId")
    int maxEpisodeNumber(@Param("seasonId") Long seasonId);

    @Query("select e.id from Episode e where e.season.id = :seasonId")
    List<Long> findIdsBySeasonId(@Param("seasonId") Long seasonId);

    @Query("select e.id from Episode e where e.season.series.id = :seriesId")
    List<Long> findIdsBySeriesId(@Param("seriesId") Long seriesId);

    /** Published episodes of a series in watch order, for "next episode". */
    @Query("""
            select e from Episode e join e.season s
            where s.series.id = :seriesId and e.status = :status
            order by s.seasonNumber asc, e.episodeNumber asc
            """)
    List<Episode> findInOrder(@Param("seriesId") Long seriesId, @Param("status") ContentStatus status);

    @Query("select count(e) from Episode e where e.season.series.id = :seriesId and e.status = :status")
    long countBySeriesAndStatus(@Param("seriesId") Long seriesId, @Param("status") ContentStatus status);

    long countByStatus(ContentStatus status);
}
