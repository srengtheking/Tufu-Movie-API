package com.tufu.movie.wallet.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.tufu.movie.wallet.dto.CoinPackageRequest;
import com.tufu.movie.wallet.dto.CoinPackageResponse;
import com.tufu.movie.wallet.dto.WalletAdjustmentRequest;
import com.tufu.movie.wallet.dto.WalletResponse;
import com.tufu.movie.wallet.service.CoinPackageService;
import com.tufu.movie.wallet.service.WalletService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/admin")
public class AdminWalletController {

    private final CoinPackageService coinPackageService;
    private final WalletService walletService;

    public AdminWalletController(CoinPackageService coinPackageService, WalletService walletService) {
        this.coinPackageService = coinPackageService;
        this.walletService = walletService;
    }

    @GetMapping("/coin-packages")
    @PreAuthorize("hasAuthority('PAYMENT_MANAGE')")
    public ResponseEntity<List<CoinPackageResponse>> packages() {
        return ResponseEntity.ok(coinPackageService.all());
    }

    @PostMapping("/coin-packages")
    @PreAuthorize("hasAuthority('PAYMENT_MANAGE')")
    public ResponseEntity<CoinPackageResponse> create(@Valid @RequestBody CoinPackageRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(coinPackageService.create(request));
    }

    @PutMapping("/coin-packages/{id}")
    @PreAuthorize("hasAuthority('PAYMENT_MANAGE')")
    public ResponseEntity<CoinPackageResponse> update(@PathVariable Long id,
            @Valid @RequestBody CoinPackageRequest request) {
        return ResponseEntity.ok(coinPackageService.update(id, request));
    }

    /** Deactivates the package; it stays on past payments. */
    @DeleteMapping("/coin-packages/{id}")
    @PreAuthorize("hasAuthority('PAYMENT_MANAGE')")
    public ResponseEntity<Void> deactivate(@PathVariable Long id) {
        coinPackageService.deactivate(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/clients/{clientId}/wallet")
    @PreAuthorize("hasAuthority('CLIENT_MANAGE')")
    public ResponseEntity<WalletResponse> wallet(@PathVariable Long clientId) {
        return ResponseEntity.ok(walletService.wallet(clientId));
    }

    @PostMapping("/clients/{clientId}/wallet-adjustments")
    @PreAuthorize("hasAuthority('CLIENT_MANAGE')")
    public ResponseEntity<WalletResponse> adjust(@PathVariable Long clientId,
            @Valid @RequestBody WalletAdjustmentRequest request) {
        return ResponseEntity.ok(walletService.adjust(clientId, request.amount(), request.reason()));
    }
}
