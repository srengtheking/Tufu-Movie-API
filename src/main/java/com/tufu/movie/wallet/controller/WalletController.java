package com.tufu.movie.wallet.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.tufu.movie.common.PageResponse;
import com.tufu.movie.security.Principals;
import com.tufu.movie.wallet.dto.CoinPackageResponse;
import com.tufu.movie.wallet.dto.PurchaseRequest;
import com.tufu.movie.wallet.dto.PurchaseResponse;
import com.tufu.movie.wallet.dto.WalletResponse;
import com.tufu.movie.wallet.dto.WalletTransactionResponse;
import com.tufu.movie.wallet.service.CoinPackageService;
import com.tufu.movie.wallet.service.WalletService;

@RestController
public class WalletController {

    private final WalletService walletService;
    private final CoinPackageService coinPackageService;

    public WalletController(WalletService walletService, CoinPackageService coinPackageService) {
        this.walletService = walletService;
        this.coinPackageService = coinPackageService;
    }

    /** Coin packs for sale. Public. */
    @GetMapping("/coin-packages")
    public ResponseEntity<List<CoinPackageResponse>> coinPackages() {
        return ResponseEntity.ok(coinPackageService.active());
    }

    @GetMapping("/wallet")
    public ResponseEntity<WalletResponse> wallet(@AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(walletService.wallet(Principals.clientId(jwt)));
    }

    @GetMapping("/wallet/transactions")
    public ResponseEntity<PageResponse<WalletTransactionResponse>> transactions(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(walletService.transactions(Principals.clientId(jwt), page, size));
    }

    /** Titles the client bought. */
    @GetMapping("/purchases")
    public ResponseEntity<List<PurchaseResponse>> library(@AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(walletService.library(Principals.clientId(jwt)));
    }

    /**
     * Buy a movie or series with coins. 402 with {@code shortfall} when the balance
     * is too low.
     */
    @PostMapping("/purchases")
    public ResponseEntity<PurchaseResponse> purchase(@AuthenticationPrincipal Jwt jwt,
            @RequestBody PurchaseRequest request) {
        PurchaseResponse response = walletService.purchase(Principals.clientId(jwt), request);
        return ResponseEntity.status(response.id() == null ? HttpStatus.OK : HttpStatus.CREATED).body(response);
    }
}
