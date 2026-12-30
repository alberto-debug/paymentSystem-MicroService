package com.alberto.paymentsystem.auth.repository;

import com.alberto.paymentsystem.auth.model.Wallet;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface WalletRepository extends JpaRepository<Wallet, UUID> {

    List<Wallet> findByUserId(UUID userId);
    Optional<Wallet> findByUserIdAndCurrency(UUID userId, String currency);

}
