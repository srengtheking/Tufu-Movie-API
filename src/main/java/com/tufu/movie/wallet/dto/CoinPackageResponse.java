package com.tufu.movie.wallet.dto;

import com.tufu.movie.wallet.entity.CoinPackage;

public record CoinPackageResponse(
        Long id,
        String name,
        int coins,
        int bonusCoins,
        int totalCoins,
        long priceCents,
        String currency,
        boolean active,
        int sortOrder) {

    public static CoinPackageResponse of(CoinPackage p) {
        return new CoinPackageResponse(p.getId(), p.getName(), p.getCoins(), p.getBonusCoins(), p.totalCoins(),
                p.getPriceCents(), p.getCurrency(), p.isActive(), p.getSortOrder());
    }
}
