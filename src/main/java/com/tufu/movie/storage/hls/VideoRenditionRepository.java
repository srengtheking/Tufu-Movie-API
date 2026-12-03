package com.tufu.movie.storage.hls;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface VideoRenditionRepository extends JpaRepository<VideoRendition, String> {

    List<VideoRendition> findByStatusIn(Collection<HlsStatus> statuses);
}
