package com.tufu.movie.content.genre.service;

import java.text.Normalizer;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.tufu.movie.exception.BadRequestException;
import com.tufu.movie.exception.ConflictException;
import com.tufu.movie.exception.ResourceNotFoundException;
import com.tufu.movie.content.genre.dto.GenreRequest;
import com.tufu.movie.content.genre.dto.GenreResponse;
import com.tufu.movie.content.genre.entity.Genre;
import com.tufu.movie.content.genre.repository.GenreRepository;

@Service
public class GenreService {

    private final GenreRepository genreRepository;

    public GenreService(GenreRepository genreRepository) {
        this.genreRepository = genreRepository;
    }

    @Transactional(readOnly = true)
    public List<GenreResponse> findAll() {
        return genreRepository.findAllByOrderByNameAsc().stream().map(GenreResponse::of).toList();
    }

    @Transactional
    public GenreResponse create(GenreRequest request) {
        String name = request.name().trim();
        if (genreRepository.existsByNameIgnoreCase(name)) {
            throw new ConflictException("Genre already exists");
        }
        Genre genre = new Genre();
        genre.setName(name);
        genre.setSlug(uniqueSlug(name));
        return GenreResponse.of(genreRepository.save(genre));
    }

    @Transactional
    public GenreResponse update(Long id, GenreRequest request) {
        Genre genre = get(id);
        String name = request.name().trim();
        if (genreRepository.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw new ConflictException("Genre already exists");
        }
        if (!genre.getName().equals(name)) {
            genre.setName(name);
            genre.setSlug(uniqueSlug(name));
        }
        return GenreResponse.of(genre);
    }

    @Transactional
    public void delete(Long id) {
        Genre genre = get(id);
        genreRepository.detachFromMovies(id);
        genreRepository.detachFromSeries(id);
        genreRepository.delete(genre);
    }

    /** Loads genres by id, failing with 400 if any id is unknown. */
    @Transactional(readOnly = true)
    public Set<Genre> resolve(Collection<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return new LinkedHashSet<>();
        }
        Set<Long> unique = new LinkedHashSet<>(ids);
        List<Genre> found = genreRepository.findAllById(unique);
        if (found.size() != unique.size()) {
            throw new BadRequestException("One or more genres do not exist");
        }
        return new LinkedHashSet<>(found);
    }

    private Genre get(Long id) {
        return genreRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Genre"));
    }

    private String uniqueSlug(String name) {
        String base = Normalizer.normalize(name, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("(^-|-$)", "");
        if (base.isEmpty()) {
            base = "genre";
        }
        String slug = base;
        for (int i = 2; genreRepository.existsBySlug(slug); i++) {
            slug = base + "-" + i;
        }
        return slug;
    }
}
