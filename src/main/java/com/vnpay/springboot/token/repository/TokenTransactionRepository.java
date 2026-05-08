package com.vnpay.springboot.token.repository;

import com.vnpay.springboot.token.entity.TokenTransaction;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface TokenTransactionRepository extends JpaRepository<TokenTransaction, Long> {
    Optional<TokenTransaction> findByTxnRef(String txnRef);
    boolean existsByTxnRef(String txnRef);
}

