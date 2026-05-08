package com.vnpay.springboot.token.dto;

import jakarta.validation.constraints.NotBlank;

public class TokenRemoveRequest {

    @NotBlank
    private String appUserId;

    @NotBlank
    private String token;

    @NotBlank
    private String txnRef;

    private String txnDesc;

    public String getAppUserId() {
        return appUserId;
    }

    public void setAppUserId(String appUserId) {
        this.appUserId = appUserId;
    }

    public String getToken() {
        return token;
    }

    public void setToken(String token) {
        this.token = token;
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
}
