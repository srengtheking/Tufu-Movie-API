package com.tufu.movie.content.series.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.tufu.movie.common.ContentStatus;
import com.tufu.movie.content.series.entity.Series;

public interface SeriesRepository extends JpaRepository<Series, Long> {

    @Query("""
            select s from Series s
            where (:status is null or s.status = :status)
              and (:q is null or lower(s.title) like :q escape '\\')
              and (:genreId is null or exists (
                    select 1 from Series s2 join s2.genres g where s2 = s and g.id = :genreId))
            """)
    Page<Series> search(@Param("status") ContentStatus status, @Param("q") String likePattern,
            @Param("genreId") Long genreId, Pageable pageable);

    Optional<Series> findByIdAndStatus(Long id, ContentStatus status);

    List<Series> findTop12ByStatusOrderByPublishedAtDesc(ContentStatus status);

    long countByStatus(ContentStatus status);
}
