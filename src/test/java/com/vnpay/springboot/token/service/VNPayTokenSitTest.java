package com.vnpay.springboot.token.service;

import com.vnpay.springboot.Config.VNPayTokenConfig;
import com.vnpay.springboot.Util.VNPayUtils;
import com.vnpay.springboot.audit.service.VNPayAuditLogService;
import com.vnpay.springboot.token.entity.TokenTransaction;
import com.vnpay.springboot.token.entity.TokenTransactionStatus;
import com.vnpay.springboot.token.repository.TokenTransactionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class VNPayTokenSitTest {

    private static final String SECRET_KEY = "TOKEN_SIT_SECRET";

    private TokenTransactionRepository transactionRepository;
    private VNPayTokenService service;

    @BeforeEach
    void setUp() {
        VNPayTokenConfig config = new VNPayTokenConfig();
        config.setTmnCode("TMN_TOKEN");
        config.setSecretKey(SECRET_KEY);
        config.setVersion("2.1.0");
        config.setCreateTokenUrl("https://sandbox.vnpayment.vn/token_ui/create-token.html");
        config.setPayCreateTokenUrl("https://sandbox.vnpayment.vn/token_ui/pay-create-token.html");
        config.setPaymentTokenUrl("https://sandbox.vnpayment.vn/token_ui/payment-token.html");
        config.setRemoveTokenUrl("https://sandbox.vnpayment.vn/token_ui/remove-token.html");
        config.setReturnUrl("http://localhost:9999/vnpay/token/return");
        config.setCancelUrl("http://localhost:9999/vnpay/token/return");

        transactionRepository = mock(TokenTransactionRepository.class);
        VNPayAuditLogService auditLogService = mock(VNPayAuditLogService.class);
        service = new VNPayTokenService(config, transactionRepository, auditLogService);
    }

    @Test
    void sit_ipnSuccess_shouldReturn00AndMarkSuccess() throws Exception {
        when(transactionRepository.findByTxnRef("TOKSIT01")).thenReturn(Optional.of(pending("TOKSIT01")));
        when(transactionRepository.save(any(TokenTransaction.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Map<String, String> response = service.processIpn(signedParams("TOKSIT01", "00", "00"));

        assertThat(response.get("RspCode")).isEqualTo("00");
        verify(transactionRepository).save(argThat(tx -> tx.getStatus() == TokenTransactionStatus.SUCCESS));
    }

    @Test
    void sit_ipnFailed_shouldReturn00AndMarkFailed() throws Exception {
        when(transactionRepository.findByTxnRef("TOKSIT02")).thenReturn(Optional.of(pending("TOKSIT02")));
        when(transactionRepository.save(any(TokenTransaction.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Map<String, String> response = service.processIpn(signedParams("TOKSIT02", "24", "24"));

        assertThat(response.get("RspCode")).isEqualTo("00");
        verify(transactionRepository).save(argThat(tx -> tx.getStatus() == TokenTransactionStatus.FAILED));
    }

    @Test
    void sit_ipnMissingTxnRef_shouldReturn01() throws Exception {
        Map<String, String> params = new TreeMap<>();
        params.put("vnp_response_code", "00");
        params.put("vnp_transaction_status", "00");
        params.put("vnp_amount", "1000000");
        params.put("vnp_secure_hash", computeHash(params));

        Map<String, String> response = service.processIpn(new HashMap<>(params));

        assertThat(response.get("RspCode")).isEqualTo("01");
    }

    @Test
    void sit_ipnInvalidSignature_shouldReturn97() {
        Map<String, String> params = new HashMap<>();
        params.put("vnp_txn_ref", "TOKSIT97");
        params.put("vnp_response_code", "00");
        params.put("vnp_transaction_status", "00");
        params.put("vnp_secure_hash", "invalid");

        Map<String, String> response = service.processIpn(params);

        assertThat(response.get("RspCode")).isEqualTo("97");
    }

    @Test
    void sit_ipnAmountMismatch_shouldReturn04() throws Exception {
        TokenTransaction tx = pending("TOKSIT04");
        tx.setAmountMinor(2000000L);
        when(transactionRepository.findByTxnRef("TOKSIT04")).thenReturn(Optional.of(tx));

        Map<String, String> response = service.processIpn(signedParams("TOKSIT04", "00", "00"));

        assertThat(response.get("RspCode")).isEqualTo("04");
    }

    @Test
    void sit_ipnAlreadyConfirmed_shouldReturn02() throws Exception {
        TokenTransaction tx = pending("TOKSIT02DONE");
        tx.setStatus(TokenTransactionStatus.SUCCESS);
        tx.setAmountMinor(1000000L);
        when(transactionRepository.findByTxnRef("TOKSIT02DONE")).thenReturn(Optional.of(tx));

        Map<String, String> response = service.processIpn(signedParams("TOKSIT02DONE", "00", "00"));

        assertThat(response.get("RspCode")).isEqualTo("02");
    }

    private TokenTransaction pending(String txnRef) {
        TokenTransaction tx = new TokenTransaction();
        tx.setTxnRef(txnRef);
        tx.setCommand("token_pay");
        tx.setStatus(TokenTransactionStatus.PENDING);
        return tx;
    }

    private Map<String, String> signedParams(String txnRef, String responseCode, String transactionStatus) throws Exception {
        Map<String, String> params = new TreeMap<>();
        params.put("vnp_txn_ref", txnRef);
        params.put("vnp_response_code", responseCode);
        params.put("vnp_transaction_status", transactionStatus);
        params.put("vnp_amount", "1000000");
        params.put("vnp_secure_hash", computeHash(params));
        return new HashMap<>(params);
    }

    private String computeHash(Map<String, String> params) throws Exception {
        List<String> keys = new ArrayList<>(params.keySet());
        keys.removeIf(k -> "vnp_secure_hash".equalsIgnoreCase(k) || "vnp_secure_hash_type".equalsIgnoreCase(k));
        Collections.sort(keys);
        StringBuilder hashData = new StringBuilder();
        for (String key : keys) {
            String value = params.get(key);
            if (value == null || value.isEmpty()) {
                continue;
            }
            String encoded = URLEncoder.encode(value, StandardCharsets.US_ASCII.toString());
            hashData.append(key).append('=').append(encoded).append('&');
        }
        if (hashData.length() > 0) {
            hashData.setLength(hashData.length() - 1);
        }
        return VNPayUtils.hmacSHA512(SECRET_KEY, hashData.toString());
    }
}
