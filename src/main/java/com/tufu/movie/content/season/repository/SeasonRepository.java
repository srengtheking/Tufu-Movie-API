package com.tufu.movie.content.season.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.tufu.movie.content.season.entity.Season;

public interface SeasonRepository extends JpaRepository<Season, Long> {

    List<Season> findBySeries_IdOrderBySeasonNumberAsc(Long seriesId);

    boolean existsBySeries_IdAndSeasonNumber(Long seriesId, int seasonNumber);

    boolean existsBySeries_IdAndSeasonNumberAndIdNot(Long seriesId, int seasonNumber, Long id);

    @Query("select coalesce(max(s.seasonNumber), 0) from Season s where s.series.id = :seriesId")
    int maxSeasonNumber(@Param("seriesId") Long seriesId);
}
