package com.tufu.movie.wallet.service;

import java.util.List;
import java.util.Locale;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.tufu.movie.exception.ResourceNotFoundException;
import com.tufu.movie.wallet.dto.CoinPackageRequest;
import com.tufu.movie.wallet.dto.CoinPackageResponse;
import com.tufu.movie.wallet.entity.CoinPackage;
import com.tufu.movie.wallet.repository.CoinPackageRepository;

@Service
public class CoinPackageService {

    private final CoinPackageRepository repository;

    public CoinPackageService(CoinPackageRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public List<CoinPackageResponse> active() {
        return repository.findByActiveTrueOrderBySortOrderAscPriceCentsAsc().stream().map(CoinPackageResponse::of).toList();
    }

    @Transactional(readOnly = true)
    public List<CoinPackageResponse> all() {
        return repository.findAllByOrderBySortOrderAscPriceCentsAsc().stream().map(CoinPackageResponse::of).toList();
    }

    @Transactional
    public CoinPackageResponse create(CoinPackageRequest request) {
        CoinPackage pack = new CoinPackage();
        apply(pack, request);
        return CoinPackageResponse.of(repository.save(pack));
    }

    @Transactional
    public CoinPackageResponse update(Long id, CoinPackageRequest request) {
        CoinPackage pack = repository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Coin package"));
        apply(pack, request);
        return CoinPackageResponse.of(pack);
    }

    /** Packages are deactivated rather than deleted, since payments reference them. */
    @Transactional
    public void deactivate(Long id) {
        CoinPackage pack = repository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Coin package"));
        pack.setActive(false);
    }

    private static void apply(CoinPackage pack, CoinPackageRequest request) {
        pack.setName(request.name().trim());
        pack.setCoins(request.coins());
        pack.setBonusCoins(request.bonusCoins() == null ? 0 : request.bonusCoins());
        pack.setPriceCents(request.priceCents());
        pack.setCurrency(request.currency() == null ? "USD" : request.currency().toUpperCase(Locale.ROOT));
        pack.setActive(request.active() == null || request.active());
        pack.setSortOrder(request.sortOrder() == null ? 0 : request.sortOrder());
    }
}
