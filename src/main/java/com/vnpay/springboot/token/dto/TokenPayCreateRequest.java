package com.vnpay.springboot.token.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public class TokenPayCreateRequest {

    @NotBlank
    private String appUserId;

    @NotBlank
    private String cardType;

    @NotBlank
    private String txnRef;

    @NotBlank
    private String txnDesc;

    @NotNull
    @Min(1)
    private Long amount;

    private String bankCode;
    private String locale;
    private Integer storeToken;

    public String getAppUserId() {
        return appUserId;
    }

    public void setAppUserId(String appUserId) {
        this.appUserId = appUserId;
    }

    public String getCardType() {
        return cardType;
    }

    public void setCardType(String cardType) {
        this.cardType = cardType;
    }

    public String getTxnRef() {
        return txnRef;
    }

    public void setTxnRef(String txnRef) {
        this.txnRef = txnRef;
    }

    public String getTxnDesc() {
        return txnDesc;
    }

    public void setTxnDesc(String txnDesc) {
        this.txnDesc = txnDesc;
    }

    public Long getAmount() {
        return amount;
    }

    public void setAmount(Long amount) {
        this.amount = amount;
    }

    public String getBankCode() {
        return bankCode;
    }

    public void setBankCode(String bankCode) {
        this.bankCode = bankCode;
    }

    public String getLocale() {
        return locale;
    }

    public void setLocale(String locale) {
        this.locale = locale;
    }

    public Integer getStoreToken() {
        return storeToken;
    }

    public void setStoreToken(Integer storeToken) {
        this.storeToken = storeToken;
    }
}
