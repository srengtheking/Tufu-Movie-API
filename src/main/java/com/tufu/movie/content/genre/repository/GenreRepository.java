package com.tufu.movie.content.genre.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.tufu.movie.content.genre.entity.Genre;

public interface GenreRepository extends JpaRepository<Genre, Long> {

    List<Genre> findAllByOrderByNameAsc();

    boolean existsByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);

    boolean existsBySlug(String slug);

    @Modifying
    @Query(value = "delete from movie_genres where genre_id = :id", nativeQuery = true)
    void detachFromMovies(@Param("id") Long id);

    @Modifying
    @Query(value = "delete from series_genres where genre_id = :id", nativeQuery = true)
    void detachFromSeries(@Param("id") Long id);
}
