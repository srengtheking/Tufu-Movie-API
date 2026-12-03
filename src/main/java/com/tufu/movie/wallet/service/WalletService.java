package com.tufu.movie.wallet.service;

import java.util.List;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.tufu.movie.client.entity.Client;
import com.tufu.movie.client.repository.ClientRepository;
import com.tufu.movie.common.ContentStatus;
import com.tufu.movie.common.PageResponse;
import com.tufu.movie.common.Pages;
import com.tufu.movie.exception.BadRequestException;
import com.tufu.movie.exception.InsufficientCoinsException;
import com.tufu.movie.exception.ResourceNotFoundException;
import com.tufu.movie.content.movie.entity.Movie;
import com.tufu.movie.content.movie.mapper.MovieMapper;
import com.tufu.movie.content.movie.repository.MovieRepository;
import com.tufu.movie.content.series.entity.Series;
import com.tufu.movie.content.series.mapper.SeriesMapper;
import com.tufu.movie.content.series.repository.SeriesRepository;
import com.tufu.movie.common.ViewerState;
import com.tufu.movie.wallet.dto.PurchaseRequest;
import com.tufu.movie.wallet.dto.PurchaseResponse;
import com.tufu.movie.wallet.dto.WalletResponse;
import com.tufu.movie.wallet.dto.WalletTransactionResponse;
import com.tufu.movie.wallet.entity.Purchase;
import com.tufu.movie.wallet.entity.WalletTransaction;
import com.tufu.movie.wallet.repository.PurchaseRepository;
import com.tufu.movie.wallet.repository.WalletTransactionRepository;

/**
 * Coin balance changes. Every change locks the client row, updates {@code coinBalance}
 * and appends a ledger entry in the same transaction.
 */
@Service
public class WalletService {

    private static final ViewerState OWNED = new ViewerState(true, null, null);

    private final ClientRepository clientRepository;
    private final WalletTransactionRepository transactionRepository;
    private final PurchaseRepository purchaseRepository;
    private final MovieRepository movieRepository;
    private final SeriesRepository seriesRepository;

    public WalletService(
            ClientRepository clientRepository,
            WalletTransactionRepository transactionRepository,
            PurchaseRepository purchaseRepository,
            MovieRepository movieRepository,
            SeriesRepository seriesRepository) {
        this.clientRepository = clientRepository;
        this.transactionRepository = transactionRepository;
        this.purchaseRepository = purchaseRepository;
        this.movieRepository = movieRepository;
        this.seriesRepository = seriesRepository;
    }

    @Transactional(readOnly = true)
    public WalletResponse wallet(Long clientId) {
        Client client = clientRepository.findById(clientId).orElseThrow(() -> new ResourceNotFoundException("Client"));
        return new WalletResponse(client.getCoinBalance(),
                transactionRepository.findTop20ByClient_IdOrderByCreatedAtDescIdDesc(clientId).stream()
                        .map(WalletTransactionResponse::of)
                        .toList());
    }

    @Transactional(readOnly = true)
    public PageResponse<WalletTransactionResponse> transactions(Long clientId, int page, int size) {
        return PageResponse.of(
                transactionRepository.findByClient_IdOrderByCreatedAtDescIdDesc(clientId, Pages.of(page, size, Sort.unsorted())),
                WalletTransactionResponse::of);
    }

    /** Adds or removes coins. Must run inside the caller's transaction. */
    @Transactional
    public WalletTransaction apply(Long clientId, long amount, WalletTransaction.Type type, String description,
            Long paymentId, Long purchaseId) {
        Client client = clientRepository.findByIdForUpdate(clientId)
                .orElseThrow(() -> new ResourceNotFoundException("Client"));
        long newBalance = client.getCoinBalance() + amount;
        if (newBalance < 0) {
            throw new InsufficientCoinsException(-amount, client.getCoinBalance());
        }
        client.setCoinBalance(newBalance);

        WalletTransaction tx = new WalletTransaction();
        tx.setClient(client);
        tx.setType(type);
        tx.setAmount(amount);
        tx.setBalanceAfter(newBalance);
        tx.setDescription(description.length() > 255 ? description.substring(0, 255) : description);
        tx.setPaymentId(paymentId);
        tx.setPurchaseId(purchaseId);
        return transactionRepository.save(tx);
    }

    /**
     * Buys a movie or a series with coins. Buying something already owned (or free) is not
     * an error: it returns the existing entitlement without charging again.
     */
    @Transactional
    public PurchaseResponse purchase(Long clientId, PurchaseRequest request) {
        if ((request.movieId() == null) == (request.seriesId() == null)) {
            throw new BadRequestException("Choose a movie or a series to buy");
        }
        // Lock first so two simultaneous purchases of the same title can't both charge.
        Client client = clientRepository.findByIdForUpdate(clientId)
                .orElseThrow(() -> new ResourceNotFoundException("Client"));

        if (request.movieId() != null) {
            Movie movie = movieRepository.findByIdAndStatus(request.movieId(), ContentStatus.PUBLISHED)
                    .orElseThrow(() -> new ResourceNotFoundException("Movie"));
            if (movie.isFree() || purchaseRepository.existsByClient_IdAndMovie_Id(clientId, movie.getId())) {
                return new PurchaseResponse(null, "MOVIE", MovieMapper.toResponse(movie, OWNED), null, 0,
                        client.getCoinBalance(), null);
            }
            requireBalance(client, movie.getPrice());
            Purchase purchase = new Purchase();
            purchase.setClient(client);
            purchase.setMovie(movie);
            purchase.setPrice(movie.getPrice());
            purchase = purchaseRepository.save(purchase);
            WalletTransaction tx = apply(clientId, -movie.getPrice(), WalletTransaction.Type.PURCHASE,
                    "Bought " + movie.getTitle(), null, purchase.getId());
            return new PurchaseResponse(purchase.getId(), "MOVIE", MovieMapper.toResponse(movie, OWNED), null,
                    purchase.getPrice(), tx.getBalanceAfter(), purchase.getCreatedAt());
        }

        Series series = seriesRepository.findByIdAndStatus(request.seriesId(), ContentStatus.PUBLISHED)
                .orElseThrow(() -> new ResourceNotFoundException("Series"));
        if (series.isFree() || purchaseRepository.existsByClient_IdAndSeries_Id(clientId, series.getId())) {
            return new PurchaseResponse(null, "SERIES", null, SeriesMapper.toResponse(series, OWNED), 0,
                    client.getCoinBalance(), null);
        }
        requireBalance(client, series.getPrice());
        Purchase purchase = new Purchase();
        purchase.setClient(client);
        purchase.setSeries(series);
        purchase.setPrice(series.getPrice());
        purchase = purchaseRepository.save(purchase);
        WalletTransaction tx = apply(clientId, -series.getPrice(), WalletTransaction.Type.PURCHASE,
                "Bought " + series.getTitle(), null, purchase.getId());
        return new PurchaseResponse(purchase.getId(), "SERIES", null, SeriesMapper.toResponse(series, OWNED),
                purchase.getPrice(), tx.getBalanceAfter(), purchase.getCreatedAt());
    }

    /** Titles the client bought, newest first. */
    @Transactional(readOnly = true)
    public List<PurchaseResponse> library(Long clientId) {
        return purchaseRepository.findByClient_IdOrderByCreatedAtDesc(clientId).stream()
                .map(p -> p.getMovie() != null
                        ? new PurchaseResponse(p.getId(), "MOVIE", MovieMapper.toResponse(p.getMovie(), OWNED), null,
                                p.getPrice(), null, p.getCreatedAt())
                        : new PurchaseResponse(p.getId(), "SERIES", null, SeriesMapper.toResponse(p.getSeries(), OWNED),
                                p.getPrice(), null, p.getCreatedAt()))
                .toList();
    }

    @Transactional
    public WalletResponse adjust(Long clientId, long amount, String reason) {
        if (amount == 0) {
            throw new BadRequestException("Amount cannot be zero");
        }
        apply(clientId, amount, WalletTransaction.Type.ADJUSTMENT, "Adjustment: " + reason.trim(), null, null);
        return wallet(clientId);
    }

    private static void requireBalance(Client client, long price) {
        if (client.getCoinBalance() < price) {
            throw new InsufficientCoinsException(price, client.getCoinBalance());
        }
    }
}
