package com.vnpay.springboot.token.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "token_transactions", indexes = {
        @Index(name = "idx_token_txn_ref", columnList = "txn_ref", unique = true),
        @Index(name = "idx_token_app_user_id", columnList = "app_user_id"),
        @Index(name = "idx_token_token_id", columnList = "token_id")
})
public class TokenTransaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "command", nullable = false, length = 32)
    private String command;

    @Column(name = "txn_ref", nullable = false, length = 64, unique = true)
    private String txnRef;

    @Column(name = "app_user_id", length = 255)
    private String appUserId;

    @Column(name = "token_id", length = 255)
    private String tokenId;

    @Column(name = "card_number", length = 50)
    private String cardNumber;

    @Column(name = "amount_minor")
    private Long amountMinor;

    @Column(name = "response_code", length = 10)
    private String responseCode;

    @Column(name = "transaction_status", length = 10)
    private String transactionStatus;

    @Column(name = "transaction_no", length = 32)
    private String transactionNo;

    @Column(name = "pay_date", length = 20)
    private String payDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private TokenTransactionStatus status = TokenTransactionStatus.PENDING;

    @Column(name = "raw_return", length = 4000)
    private String rawReturn;

    @Column(name = "raw_ipn", length = 4000)
    private String rawIpn;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    public void prePersist() {
        LocalDateTime now = LocalDateTime.now();
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    public void preUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public String getCommand() {
        return command;
    }

    public void setCommand(String command) {
        this.command = command;
    }

    public String getTxnRef() {
        return txnRef;
    }

    public void setTxnRef(String txnRef) {
        this.txnRef = txnRef;
    }

    public String getAppUserId() {
        return appUserId;
    }

    public void setAppUserId(String appUserId) {
        this.appUserId = appUserId;
    }

    public String getTokenId() {
        return tokenId;
    }

    public void setTokenId(String tokenId) {
        this.tokenId = tokenId;
    }

    public String getCardNumber() {
        return cardNumber;
    }

    public void setCardNumber(String cardNumber) {
        this.cardNumber = cardNumber;
    }

    public Long getAmountMinor() {
        return amountMinor;
    }

    public void setAmountMinor(Long amountMinor) {
        this.amountMinor = amountMinor;
    }

    public String getResponseCode() {
        return responseCode;
    }

    public void setResponseCode(String responseCode) {
        this.responseCode = responseCode;
    }

    public String getTransactionStatus() {
        return transactionStatus;
    }

    public void setTransactionStatus(String transactionStatus) {
        this.transactionStatus = transactionStatus;
    }

    public String getTransactionNo() {
        return transactionNo;
    }

    public void setTransactionNo(String transactionNo) {
        this.transactionNo = transactionNo;
    }

    public String getPayDate() {
        return payDate;
    }

    public void setPayDate(String payDate) {
        this.payDate = payDate;
    }

    public TokenTransactionStatus getStatus() {
        return status;
    }

    public void setStatus(TokenTransactionStatus status) {
        this.status = status;
    }

    public String getRawReturn() {
        return rawReturn;
    }

    public void setRawReturn(String rawReturn) {
        this.rawReturn = rawReturn;
    }

    public String getRawIpn() {
        return rawIpn;
    }

    public void setRawIpn(String rawIpn) {
        this.rawIpn = rawIpn;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}

