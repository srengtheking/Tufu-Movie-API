package com.tufu.movie.wallet.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.tufu.movie.wallet.entity.CoinPackage;

public interface CoinPackageRepository extends JpaRepository<CoinPackage, Long> {

    List<CoinPackage> findByActiveTrueOrderBySortOrderAscPriceCentsAsc();

    List<CoinPackage> findAllByOrderBySortOrderAscPriceCentsAsc();
}
