package com.tufu.movie.dashboard.controller;

import java.util.List;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import com.tufu.movie.client.dto.ClientResponse;
import com.tufu.movie.client.mapper.ClientMapper;
import com.tufu.movie.client.repository.ClientRepository;
import com.tufu.movie.common.ContentStatus;
import com.tufu.movie.content.episode.repository.EpisodeRepository;
import com.tufu.movie.content.movie.repository.MovieRepository;
import com.tufu.movie.content.series.repository.SeriesRepository;
import com.tufu.movie.payment.dto.PaymentResponse;
import com.tufu.movie.payment.entity.Payment;
import com.tufu.movie.payment.repository.PaymentRepository;
import com.tufu.movie.wallet.repository.PurchaseRepository;

/** Headline numbers for the admin overview. */
@RestController
public class DashboardController {

    public record ContentCounts(long total, long published, long draft) {
    }

    public record DashboardResponse(
            ContentCounts movies,
            ContentCounts series,
            ContentCounts episodes,
            long clients,
            long purchases,
            long paidPayments,
            long pendingPayments,
            long revenueCents,
            long coinsSold,
            List<PaymentResponse> recentPayments,
            List<ClientResponse> recentClients) {
    }

    private final MovieRepository movieRepository;
    private final SeriesRepository seriesRepository;
    private final EpisodeRepository episodeRepository;
    private final ClientRepository clientRepository;
    private final PaymentRepository paymentRepository;
    private final PurchaseRepository purchaseRepository;

    public DashboardController(
            MovieRepository movieRepository,
            SeriesRepository seriesRepository,
            EpisodeRepository episodeRepository,
            ClientRepository clientRepository,
            PaymentRepository paymentRepository,
            PurchaseRepository purchaseRepository) {
        this.movieRepository = movieRepository;
        this.seriesRepository = seriesRepository;
        this.episodeRepository = episodeRepository;
        this.clientRepository = clientRepository;
        this.paymentRepository = paymentRepository;
        this.purchaseRepository = purchaseRepository;
    }

    @GetMapping("/admin/dashboard")
    @PreAuthorize("hasAuthority('DASHBOARD_VIEW')")
    @Transactional(readOnly = true)
    public ResponseEntity<DashboardResponse> dashboard() {
        return ResponseEntity.ok(new DashboardResponse(
                new ContentCounts(movieRepository.count(), movieRepository.countByStatus(ContentStatus.PUBLISHED),
                        movieRepository.countByStatus(ContentStatus.DRAFT)),
                new ContentCounts(seriesRepository.count(), seriesRepository.countByStatus(ContentStatus.PUBLISHED),
                        seriesRepository.countByStatus(ContentStatus.DRAFT)),
                new ContentCounts(episodeRepository.count(), episodeRepository.countByStatus(ContentStatus.PUBLISHED),
                        episodeRepository.countByStatus(ContentStatus.DRAFT)),
                clientRepository.countByDeletedAtIsNull(),
                purchaseRepository.count(),
                paymentRepository.countByStatus(Payment.Status.PAID),
                paymentRepository.countByStatus(Payment.Status.PENDING),
                paymentRepository.sumAmountByStatus(Payment.Status.PAID),
                paymentRepository.sumCoinsByStatus(Payment.Status.PAID),
                paymentRepository.findTop5ByOrderByCreatedAtDesc().stream().map(PaymentResponse::forAdmin).toList(),
                clientRepository.search(null, PageRequest.of(0, 5, Sort.by(Sort.Direction.DESC, "createdAt")))
                        .map(ClientMapper::toResponse).getContent()));
    }
}
