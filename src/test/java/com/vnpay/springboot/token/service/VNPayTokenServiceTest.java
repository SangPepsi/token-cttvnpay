package com.vnpay.springboot.token.service;

import com.vnpay.springboot.Config.VNPayTokenConfig;
import com.vnpay.springboot.Util.VNPayUtils;
import com.vnpay.springboot.audit.service.VNPayAuditLogService;
import com.vnpay.springboot.token.dto.TokenCreateRequest;
import com.vnpay.springboot.token.dto.TokenReturnResult;
import com.vnpay.springboot.token.entity.TokenTransaction;
import com.vnpay.springboot.token.entity.TokenTransactionStatus;
import com.vnpay.springboot.token.repository.TokenTransactionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class VNPayTokenServiceTest {

    private VNPayTokenConfig config;
    private TokenTransactionRepository transactionRepository;
    private VNPayAuditLogService auditLogService;
    private VNPayTokenService service;

    @BeforeEach
    void setUp() {
        config = new VNPayTokenConfig();
        config.setTmnCode("TEST_TMN");
        config.setSecretKey("HCDEW5K3A4PLRDZIIYJX5RN3VTZ0ASF7");
        config.setCreateTokenUrl("https://sandbox.vnpayment.vn/token_ui/create-token.html");
        config.setReturnUrl("http://localhost:9999/vnpay/token/return");
        config.setCancelUrl("http://localhost:9999/vnpay/token/return");
        config.setVersion("2.1.0");

        transactionRepository = mock(TokenTransactionRepository.class);
        auditLogService = mock(VNPayAuditLogService.class);
        when(transactionRepository.existsByTxnRef(any())).thenReturn(false);
        when(transactionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        service = new VNPayTokenService(config, transactionRepository, auditLogService);
    }

    @Test
    void buildTokenCreateUrl_shouldThrowWhenTxnRefBlank() {
        TokenCreateRequest req = new TokenCreateRequest();
        req.setTxnRef("");
        req.setAppUserId("user1");
        req.setCardType("01");
        req.setTxnDesc("Test");

        assertThatThrownBy(() -> service.buildTokenCreateUrl(req, "127.0.0.1"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("TxnRef");
    }

    @Test
    void buildTokenCreateUrl_shouldThrowWhenTxnRefDuplicate() {
        when(transactionRepository.existsByTxnRef("DUP001")).thenReturn(true);
        TokenCreateRequest req = new TokenCreateRequest();
        req.setTxnRef("DUP001");
        req.setAppUserId("user1");
        req.setCardType("01");
        req.setTxnDesc("Test");

        assertThatThrownBy(() -> service.buildTokenCreateUrl(req, "127.0.0.1"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("đã tồn tại");
    }

    @Test
    void buildTokenCreateUrl_shouldReturnSignedUrl() {
        TokenCreateRequest req = new TokenCreateRequest();
        req.setTxnRef("TOK001");
        req.setAppUserId("user1");
        req.setCardType("01");
        req.setTxnDesc("Test token");

        String url = service.buildTokenCreateUrl(req, "127.0.0.1");

        assertThat(url).startsWith(config.getCreateTokenUrl());
        assertThat(url).contains("vnp_command=token_create");
        assertThat(url).contains("vnp_txn_ref=TOK001");
        assertThat(url).contains("vnp_secure_hash=");

        verify(transactionRepository).save(any());
    }

    @Test
    void processReturn_shouldFailWhenInvalidSignature() {
        Map<String, String> params = new HashMap<>();
        params.put("vnp_txn_ref", "TOK001");
        params.put("vnp_response_code", "00");
        params.put("vnp_secure_hash", "invalid_hash");

        TokenReturnResult result = service.processReturn(params);

        assertThat(result.isSignatureValid()).isFalse();
        assertThat(result.isSuccess()).isFalse();
    }

    @Test
    void processReturn_shouldSucceedWhenValidSignature() throws Exception {
        Map<String, String> params = buildValidTokenParams("TOK001", "00");
        when(transactionRepository.findByTxnRef("TOK001")).thenReturn(Optional.empty());
        when(transactionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        TokenReturnResult result = service.processReturn(params);

        assertThat(result.isSignatureValid()).isTrue();
        assertThat(result.isSuccess()).isTrue();
        assertThat(result.getResponseCode()).isEqualTo("00");
    }

    @Test
    void processIpn_shouldReturn97WhenInvalidChecksum() {
        Map<String, String> params = new HashMap<>();
        params.put("vnp_txn_ref", "IPN001");
        params.put("vnp_response_code", "00");
        params.put("vnp_secure_hash", "bad");

        Map<String, String> resp = service.processIpn(params);

        assertThat(resp.get("RspCode")).isEqualTo("97");
        assertThat(resp.get("Message")).contains("Invalid Checksum");
    }

    @Test
    void processIpn_shouldReturn01WhenTxnRefMissing() throws Exception {
        Map<String, String> params = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        params.put("vnp_response_code", "00");
        params.put("vnp_transaction_status", "00");
        params.put("vnp_amount", "100000");
        String hash = computeTokenHash(params);
        params.put("vnp_secure_hash", hash);
        // vnp_txn_ref intentionally omitted -> "Order not Found"

        Map<String, String> resp = service.processIpn(params);

        assertThat(resp.get("RspCode")).isEqualTo("01");
        assertThat(resp.get("Message")).contains("Order not Found");
    }

    @Test
    void processIpn_shouldReturn04WhenAmountMismatch() throws Exception {
        Map<String, String> params = buildValidTokenParams("IPN004", "00");
        TokenTransaction tx = pending("IPN004", 200000L);
        when(transactionRepository.findByTxnRef("IPN004")).thenReturn(Optional.of(tx));

        Map<String, String> resp = service.processIpn(params);

        assertThat(resp.get("RspCode")).isEqualTo("04");
        assertThat(resp.get("Message")).contains("Invalid Amount");
        verify(transactionRepository, never()).save(any());
    }

    @Test
    void processIpn_shouldReturn02WhenOrderAlreadyConfirmed() throws Exception {
        Map<String, String> params = buildValidTokenParams("IPN002", "00");
        TokenTransaction tx = pending("IPN002", 100000L);
        tx.setStatus(TokenTransactionStatus.SUCCESS);
        when(transactionRepository.findByTxnRef("IPN002")).thenReturn(Optional.of(tx));

        Map<String, String> resp = service.processIpn(params);

        assertThat(resp.get("RspCode")).isEqualTo("02");
        assertThat(resp.get("Message")).contains("already confirmed");
        verify(transactionRepository, never()).save(any());
    }

    private Map<String, String> buildValidTokenParams(String txnRef, String responseCode) throws Exception {
        Map<String, String> params = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        params.put("vnp_response_code", responseCode);
        params.put("vnp_txn_ref", txnRef);
        params.put("vnp_transaction_status", "00");
        params.put("vnp_amount", "100000");
        params.put("vnp_create_date", "20260304120000");

        String hash = computeTokenHash(params);
        params.put("vnp_secure_hash", hash);
        return new HashMap<>(params);
    }

    private String computeTokenHash(Map<String, String> params) throws Exception {
        List<String> keys = new ArrayList<>(params.keySet());
        keys.removeIf(k -> "vnp_secure_hash".equalsIgnoreCase(k) || "vnp_secure_hash_type".equalsIgnoreCase(k));
        Collections.sort(keys);

        StringBuilder hashData = new StringBuilder();
        for (String k : keys) {
            String v = params.get(k);
            if (v == null || v.isEmpty()) continue;
            String enc = URLEncoder.encode(v, StandardCharsets.US_ASCII);
            hashData.append(k).append('=').append(enc).append('&');
        }
        if (hashData.length() > 0) hashData.setLength(hashData.length() - 1);
        return VNPayUtils.hmacSHA512(config.getSecretKey(), hashData.toString());
    }

    private TokenTransaction pending(String txnRef, Long amountMinor) {
        TokenTransaction tx = new TokenTransaction();
        tx.setTxnRef(txnRef);
        tx.setStatus(TokenTransactionStatus.PENDING);
        tx.setAmountMinor(amountMinor);
        return tx;
    }
}
