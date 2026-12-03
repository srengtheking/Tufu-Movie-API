package com.tufu.movie.wallet.repository;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import com.tufu.movie.wallet.entity.WalletTransaction;

public interface WalletTransactionRepository extends JpaRepository<WalletTransaction, Long> {

    Page<WalletTransaction> findByClient_IdOrderByCreatedAtDescIdDesc(Long clientId, Pageable pageable);

    List<WalletTransaction> findTop20ByClient_IdOrderByCreatedAtDescIdDesc(Long clientId);
}
