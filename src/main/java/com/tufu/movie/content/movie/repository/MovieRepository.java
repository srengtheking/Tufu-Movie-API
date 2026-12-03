package com.tufu.movie.content.movie.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.tufu.movie.common.ContentStatus;
import com.tufu.movie.content.movie.entity.Movie;

public interface MovieRepository extends JpaRepository<Movie, Long> {

    /**
     * Filters by optional status, title search (lower-cased LIKE pattern) and genre.
     * Genres load in batches (hibernate.default_batch_fetch_size), not per row.
     */
    @Query("""
            select m from Movie m
            where (:status is null or m.status = :status)
              and (:q is null or lower(m.title) like :q escape '\\')
              and (:genreId is null or exists (
                    select 1 from Movie m2 join m2.genres g where m2 = m and g.id = :genreId))
            """)
    Page<Movie> search(@Param("status") ContentStatus status, @Param("q") String likePattern,
            @Param("genreId") Long genreId, Pageable pageable);

    Optional<Movie> findByIdAndStatus(Long id, ContentStatus status);

    List<Movie> findTop12ByStatusOrderByPublishedAtDesc(ContentStatus status);

    List<Movie> findTop12ByStatusOrderByRatingDescPublishedAtDesc(ContentStatus status);

    Optional<Movie> findFirstByStatusAndFeaturedTrueOrderByPublishedAtDesc(ContentStatus status);

    @Query("""
            select distinct m from Movie m join m.genres g
            where m.status = :status and m.id <> :excludeId and g.id in :genreIds
            order by m.rating desc nulls last
            """)
    List<Movie> findSimilar(@Param("status") ContentStatus status, @Param("excludeId") Long excludeId,
            @Param("genreIds") List<Long> genreIds, Pageable pageable);

    long countByStatus(ContentStatus status);
}
