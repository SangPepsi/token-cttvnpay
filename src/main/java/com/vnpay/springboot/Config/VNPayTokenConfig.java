package com.vnpay.springboot.Config;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.validation.annotation.Validated;

@Configuration
@ConfigurationProperties(prefix = "vnpay.token")
@Validated
public class VNPayTokenConfig {

    @NotBlank
    private String tmnCode;

    @NotBlank
    private String secretKey;

    @NotBlank
    private String createTokenUrl;

    @NotBlank
    private String payCreateTokenUrl;

    @NotBlank
    private String paymentTokenUrl;

    @NotBlank
    private String removeTokenUrl;

    @NotBlank
    private String returnUrl;

    @NotBlank
    private String cancelUrl;

    @NotBlank
    private String version;

    public String getTmnCode() {
        return tmnCode;
    }

    public void setTmnCode(String tmnCode) {
        this.tmnCode = tmnCode;
    }

    public String getSecretKey() {
        return secretKey;
    }

    public void setSecretKey(String secretKey) {
        this.secretKey = secretKey;
    }

    public String getCreateTokenUrl() {
        return createTokenUrl;
    }

    public void setCreateTokenUrl(String createTokenUrl) {
        this.createTokenUrl = createTokenUrl;
    }

    public String getPayCreateTokenUrl() {
        return payCreateTokenUrl;
    }

    public void setPayCreateTokenUrl(String payCreateTokenUrl) {
        this.payCreateTokenUrl = payCreateTokenUrl;
    }

    public String getPaymentTokenUrl() {
        return paymentTokenUrl;
    }

    public void setPaymentTokenUrl(String paymentTokenUrl) {
        this.paymentTokenUrl = paymentTokenUrl;
    }

    public String getRemoveTokenUrl() {
        return removeTokenUrl;
    }

    public void setRemoveTokenUrl(String removeTokenUrl) {
        this.removeTokenUrl = removeTokenUrl;
    }

    public String getReturnUrl() {
        return returnUrl;
    }

    public void setReturnUrl(String returnUrl) {
        this.returnUrl = returnUrl;
    }

    public String getCancelUrl() {
        return cancelUrl;
    }

    public void setCancelUrl(String cancelUrl) {
        this.cancelUrl = cancelUrl;
    }

    public String getVersion() {
        return version;
    }

    public void setVersion(String version) {
        this.version = version;
    }
}
