package com.tufu.movie.playback.service;

import static org.mockito.Mockito.mock;

import java.util.List;

import com.tufu.movie.content.episode.repository.EpisodeRepository;
import com.tufu.movie.content.movie.repository.MovieRepository;
import com.tufu.movie.playback.dto.PlaybackResponse;
import com.tufu.movie.storage.hls.VideoRenditionRepository;
import com.tufu.movie.storage.service.StorageService;
import com.tufu.movie.viewer.service.ViewerStateService;
import com.tufu.movie.watchhistory.repository.WatchHistoryRepository;

/** Lets tests in other packages ask PlaybackService which source it would hand out. */
public final class PlaybackServiceAccess {

    private PlaybackServiceAccess() {
    }

    private static PlaybackService.Source source(StorageService storage, VideoRenditionRepository repo, String key) {
        return new PlaybackService(mock(MovieRepository.class), mock(EpisodeRepository.class),
                mock(WatchHistoryRepository.class), mock(ViewerStateService.class), storage, repo)
                .source(key, null);
    }

    public static String url(StorageService storage, VideoRenditionRepository repo, String key) {
        return source(storage, repo, key).url();
    }

    public static List<PlaybackResponse.Quality> qualities(StorageService storage, VideoRenditionRepository repo,
            String key) {
        return source(storage, repo, key).qualities();
    }
}
