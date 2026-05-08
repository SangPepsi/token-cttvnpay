package com.vnpay.springboot.Config;

import com.vnpay.springboot.audit.entity.VNPayAuditFlow;
import com.vnpay.springboot.audit.service.VNPayUrlConfigService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * Logs Return URL and IPN URL for this standalone demo.
 */
@Component
@Order(1)
public class VNPayUrlStartupLogger implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(VNPayUrlStartupLogger.class);

    private final VNPayTokenConfig tokenConfig;
    private final VNPayUrlConfigService urlConfigService;

    public VNPayUrlStartupLogger(VNPayTokenConfig tokenConfig, VNPayUrlConfigService urlConfigService) {
        this.tokenConfig = tokenConfig;
        this.urlConfigService = urlConfigService;
    }

    @Override
    public void run(ApplicationArguments args) {
        String returnUrl = tokenConfig.getReturnUrl();
        String ipnUrl = returnUrl.replace("/return", "") + "/ipn";
        urlConfigService.saveUrlConfig(VNPayAuditFlow.TOKEN, returnUrl, ipnUrl);
        log.info("=== VNPAY Token Demo Return URL & IPN URL ===");
        log.info("Return URL: {}", returnUrl);
        log.info("IPN URL:    {}", ipnUrl);
    }
}