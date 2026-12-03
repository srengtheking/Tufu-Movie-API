package com.tufu.movie.content.episode.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.tufu.movie.common.ContentStatus;
import com.tufu.movie.exception.BadRequestException;
import com.tufu.movie.exception.ConflictException;
import com.tufu.movie.exception.ResourceNotFoundException;
import com.tufu.movie.content.ContentRules;
import com.tufu.movie.content.episode.dto.EpisodeRequest;
import com.tufu.movie.content.episode.dto.EpisodeResponse;
import com.tufu.movie.content.episode.entity.Episode;
import com.tufu.movie.content.episode.mapper.EpisodeMapper;
import com.tufu.movie.content.episode.repository.EpisodeRepository;
import com.tufu.movie.content.season.entity.Season;
import com.tufu.movie.content.season.repository.SeasonRepository;
import com.tufu.movie.storage.MediaUrls;
import com.tufu.movie.storage.service.StorageService;
import com.tufu.movie.watchhistory.repository.WatchHistoryRepository;

@Service
public class EpisodeService {

    private final EpisodeRepository episodeRepository;
    private final SeasonRepository seasonRepository;
    private final StorageService storageService;
    private final WatchHistoryRepository watchHistoryRepository;

    public EpisodeService(
            EpisodeRepository episodeRepository,
            SeasonRepository seasonRepository,
            StorageService storageService,
            WatchHistoryRepository watchHistoryRepository) {
        this.episodeRepository = episodeRepository;
        this.seasonRepository = seasonRepository;
        this.storageService = storageService;
        this.watchHistoryRepository = watchHistoryRepository;
    }

    @Transactional(readOnly = true)
    public List<EpisodeResponse> adminList(Long seasonId) {
        if (!seasonRepository.existsById(seasonId)) {
            throw new ResourceNotFoundException("Season");
        }
        return episodeRepository.findBySeason_IdOrderByEpisodeNumberAsc(seasonId).stream()
                .map(EpisodeMapper::toAdminResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public EpisodeResponse adminGet(Long id) {
        return EpisodeMapper.toAdminResponse(get(id));
    }

    @Transactional
    public EpisodeResponse create(Long seasonId, EpisodeRequest request) {
        Season season = seasonRepository.findById(seasonId).orElseThrow(() -> new ResourceNotFoundException("Season"));
        int number = request.episodeNumber() != null
                ? request.episodeNumber()
                : episodeRepository.maxEpisodeNumber(seasonId) + 1;
        if (episodeRepository.existsBySeason_IdAndEpisodeNumber(seasonId, number)) {
            throw new ConflictException("Episode " + number + " already exists in this season");
        }
        Episode episode = new Episode();
        episode.setSeason(season);
        episode.setEpisodeNumber(number);
        apply(episode, request);
        return EpisodeMapper.toAdminResponse(episodeRepository.save(episode));
    }

    @Transactional
    public EpisodeResponse update(Long id, EpisodeRequest request) {
        Episode episode = get(id);
        if (request.episodeNumber() != null && request.episodeNumber() != episode.getEpisodeNumber()) {
            if (episodeRepository.existsBySeason_IdAndEpisodeNumberAndIdNot(episode.getSeason().getId(),
                    request.episodeNumber(), id)) {
                throw new ConflictException("Episode " + request.episodeNumber() + " already exists in this season");
            }
            episode.setEpisodeNumber(request.episodeNumber());
        }
        apply(episode, request);
        return EpisodeMapper.toAdminResponse(episode);
    }

    @Transactional
    public EpisodeResponse updateStatus(Long id, ContentStatus status) {
        Episode episode = get(id);
        setStatus(episode, status);
        return EpisodeMapper.toAdminResponse(episode);
    }

    @Transactional
    public void delete(Long id) {
        Episode episode = get(id);
        watchHistoryRepository.deleteByEpisodeIds(List.of(id));
        episodeRepository.delete(episode);
    }

    private void apply(Episode episode, EpisodeRequest request) {
        episode.setTitle(request.title().trim());
        episode.setDescription(request.description());
        episode.setDurationMinutes(request.durationMinutes());
        episode.setThumbnailUrl(MediaUrls.toStored(request.thumbnailUrl()));
        episode.setVideoAssetKey(ContentRules.videoAssetKey(request.videoAssetKey(), storageService));
        episode.setVideoUrl(ContentRules.externalUrl(request.videoUrl(), "Video URL"));
        setStatus(episode, request.status() == null ? episode.getStatus() : request.status());
    }

    private void setStatus(Episode episode, ContentStatus status) {
        if (status == ContentStatus.PUBLISHED && !episode.hasVideo()) {
            throw new BadRequestException("Add a video before publishing this episode");
        }
        episode.setStatus(status);
    }

    private Episode get(Long id) {
        return episodeRepository.findWithSeriesById(id).orElseThrow(() -> new ResourceNotFoundException("Episode"));
    }
}
