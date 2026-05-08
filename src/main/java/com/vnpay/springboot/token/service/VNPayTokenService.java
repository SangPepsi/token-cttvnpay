package com.vnpay.springboot.token.service;

import com.vnpay.springboot.Config.VNPayTokenConfig;
import com.vnpay.springboot.Util.VNPayUtils;
import com.vnpay.springboot.audit.entity.VNPayAuditFlow;
import com.vnpay.springboot.audit.service.VNPayAuditLogService;
import com.vnpay.springboot.token.dto.TokenCreateRequest;
import com.vnpay.springboot.token.dto.TokenPayCreateRequest;
import com.vnpay.springboot.token.dto.TokenPayRequest;
import com.vnpay.springboot.token.dto.TokenRemoveRequest;
import com.vnpay.springboot.token.dto.TokenReturnResult;
import com.vnpay.springboot.token.entity.TokenTransaction;
import com.vnpay.springboot.token.entity.TokenTransactionStatus;
import com.vnpay.springboot.token.repository.TokenTransactionRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.*;

@Service
public class VNPayTokenService {

    private static final Logger log = LoggerFactory.getLogger(VNPayTokenService.class);
    private static final String COMMAND_TOKEN_CREATE = "token_create";
    private static final String COMMAND_PAY_AND_CREATE = "pay_and_create";
    private static final String COMMAND_TOKEN_PAY = "token_pay";
    private static final String COMMAND_TOKEN_REMOVE = "token_remove";

    private final VNPayTokenConfig tokenConfig;
    private final TokenTransactionRepository tokenTransactionRepository;
    private final VNPayAuditLogService auditLogService;

    public VNPayTokenService(
            VNPayTokenConfig tokenConfig,
            TokenTransactionRepository tokenTransactionRepository,
            VNPayAuditLogService auditLogService) {
        this.tokenConfig = tokenConfig;
        this.tokenTransactionRepository = tokenTransactionRepository;
        this.auditLogService = auditLogService;
    }

    @Transactional
    public String buildTokenCreateUrl(TokenCreateRequest request, String clientIp) {
        createPendingTransaction(
                COMMAND_TOKEN_CREATE,
                request.getTxnRef(),
                request.getAppUserId(),
                null,
                null
        );
        Map<String, String> params = new HashMap<>();
        params.put("vnp_version", tokenConfig.getVersion());
        params.put("vnp_command", COMMAND_TOKEN_CREATE);
        params.put("vnp_tmn_code", tokenConfig.getTmnCode());
        params.put("vnp_app_user_id", request.getAppUserId());
        params.put("vnp_card_type", request.getCardType());
        params.put("vnp_txn_ref", request.getTxnRef());
        params.put("vnp_txn_desc", request.getTxnDesc());
        params.put("vnp_return_url", tokenConfig.getReturnUrl());
        params.put("vnp_cancel_url", tokenConfig.getCancelUrl());
        params.put("vnp_ip_addr", clientIp);
        params.put("vnp_create_date", getNowGmt7());

        putIfNotBlank(params, "vnp_bank_code", request.getBankCode());
        putIfNotBlank(params, "vnp_locale", normalizeLocale(request.getLocale()));

        return buildSignedUrl(tokenConfig.getCreateTokenUrl(), params);
    }

    @Transactional
    public String buildPayAndCreateUrl(TokenPayCreateRequest request, String clientIp) {
        createPendingTransaction(
                COMMAND_PAY_AND_CREATE,
                request.getTxnRef(),
                request.getAppUserId(),
                null,
                request.getAmount() == null ? null : request.getAmount() * 100
        );
        Map<String, String> params = new HashMap<>();
        params.put("vnp_version", tokenConfig.getVersion());
        params.put("vnp_command", COMMAND_PAY_AND_CREATE);
        params.put("vnp_tmn_code", tokenConfig.getTmnCode());
        params.put("vnp_app_user_id", request.getAppUserId());
        params.put("vnp_card_type", request.getCardType());
        params.put("vnp_txn_ref", request.getTxnRef());
        params.put("vnp_txn_desc", request.getTxnDesc());
        params.put("vnp_amount", String.valueOf(request.getAmount() * 100));
        params.put("vnp_curr_code", "VND");
        params.put("vnp_return_url", tokenConfig.getReturnUrl());
        params.put("vnp_cancel_url", tokenConfig.getCancelUrl());
        params.put("vnp_ip_addr", clientIp);
        params.put("vnp_create_date", getNowGmt7());

        putIfNotBlank(params, "vnp_bank_code", request.getBankCode());
        putIfNotBlank(params, "vnp_locale", normalizeLocale(request.getLocale()));
        if (request.getStoreToken() != null) {
            params.put("vnp_store_token", String.valueOf(request.getStoreToken()));
        }

        return buildSignedUrl(tokenConfig.getPayCreateTokenUrl(), params);
    }

    @Transactional
    public String buildTokenPayUrl(TokenPayRequest request, String clientIp) {
        createPendingTransaction(
                COMMAND_TOKEN_PAY,
                request.getTxnRef(),
                request.getAppUserId(),
                request.getToken(),
                request.getAmount() == null ? null : request.getAmount() * 100
        );
        Map<String, String> params = new HashMap<>();
        params.put("vnp_version", tokenConfig.getVersion());
        params.put("vnp_command", COMMAND_TOKEN_PAY);
        params.put("vnp_tmn_code", tokenConfig.getTmnCode());
        params.put("vnp_app_user_id", request.getAppUserId());
        params.put("vnp_token", request.getToken());
        params.put("vnp_txn_ref", request.getTxnRef());
        params.put("vnp_txn_desc", request.getTxnDesc());
        params.put("vnp_amount", String.valueOf(request.getAmount() * 100));
        params.put("vnp_curr_code", "VND");
        params.put("vnp_return_url", tokenConfig.getReturnUrl());
        params.put("vnp_cancel_url", tokenConfig.getCancelUrl());
        params.put("vnp_ip_addr", clientIp);
        params.put("vnp_create_date", getNowGmt7());

        putIfNotBlank(params, "vnp_locale", normalizeLocale(request.getLocale()));

        return buildSignedUrl(tokenConfig.getPaymentTokenUrl(), params);
    }

    @Transactional
    public String buildTokenRemoveUrl(TokenRemoveRequest request, String clientIp) {
        createPendingTransaction(
                COMMAND_TOKEN_REMOVE,
                request.getTxnRef(),
                request.getAppUserId(),
                request.getToken(),
                null
        );
        Map<String, String> params = new HashMap<>();
        params.put("vnp_version", tokenConfig.getVersion());
        params.put("vnp_command", COMMAND_TOKEN_REMOVE);
        params.put("vnp_tmn_code", tokenConfig.getTmnCode());
        params.put("vnp_app_user_id", request.getAppUserId());
        params.put("vnp_txn_ref", request.getTxnRef());
        params.put("vnp_token", request.getToken());
        params.put("vnp_txn_desc", defaultString(request.getTxnDesc(), "Xoa token"));
        params.put("vnp_ip_addr", clientIp);
        params.put("vnp_create_date", getNowGmt7());

        return buildSignedUrl(tokenConfig.getRemoveTokenUrl(), params);
    }

    @Transactional
    public TokenReturnResult processReturn(Map<String, String> params) {
        TokenReturnResult result = new TokenReturnResult();
        result.setRawResponse(params.toString());

        String receivedHash = getParam(params, "vnp_secure_hash", "vnp_SecureHash");
        String calculatedHash = createSecureHash(params);
        boolean signatureValid = calculatedHash.equalsIgnoreCase(defaultString(receivedHash, ""));
        result.setSignatureValid(signatureValid);

        result.setResponseCode(getParam(params, "vnp_response_code", "vnp_ResponseCode"));
        result.setTransactionStatus(getParam(params, "vnp_transaction_status", "vnp_TransactionStatus"));
        result.setTxnRef(getParam(params, "vnp_txn_ref", "vnp_TxnRef"));
        result.setToken(getParam(params, "vnp_token", "vnp_Token"));
        result.setCardNumber(getParam(params, "vnp_card_number", "vnp_CardNumber"));
        result.setTransactionNo(getParam(params, "vnp_transaction_no", "vnp_TransactionNo"));
        result.setPayDate(getParam(params, "vnp_pay_date", "vnp_PayDate"));

        if (!signatureValid) {
            result.setSuccess(false);
            result.setMessage("Lỗi xác thực dữ liệu (Invalid Signature).");
            return result;
        }

        boolean success = "00".equals(result.getResponseCode())
                && (result.getTransactionStatus() == null || "00".equals(result.getTransactionStatus()));
        result.setSuccess(success);
        result.setMessage(success ? "Giao dịch thành công!" : "Giao dịch không thành công.");

        upsertFromCallback(params, true, result.isSignatureValid(), result.isSuccess());
        return result;
    }

    /**
     * Xử lý IPN (Instant Payment Notification) cho luồng token.
     * Với project demo này, xử lý chính là xác thực chữ ký và trả phản hồi đúng định dạng VNPAY.
     */
    @Transactional
    public Map<String, String> processIpn(Map<String, String> params) {
        try {
            String receivedHash = getParam(params, "vnp_secure_hash", "vnp_SecureHash");
            String calculatedHash = createSecureHash(params);
            if (!calculatedHash.equalsIgnoreCase(defaultString(receivedHash, ""))) {
                return createIpnResponse("97", "Invalid Checksum");
            }

            String txnRef = getParam(params, "vnp_txn_ref", "vnp_TxnRef");
            if (txnRef == null || txnRef.isBlank()) {
                return createIpnResponse("01", "Order not Found");
            }

            Optional<TokenTransaction> txOpt = tokenTransactionRepository.findByTxnRef(txnRef);
            if (txOpt.isEmpty()) {
                return createIpnResponse("01", "Order not Found");
            }

            TokenTransaction tx = txOpt.get();
            Long callbackAmount = parseLongSafe(getParam(params, "vnp_amount", "vnp_Amount"));
            if (tx.getAmountMinor() != null && callbackAmount != null && !tx.getAmountMinor().equals(callbackAmount)) {
                return createIpnResponse("04", "Invalid Amount");
            }

            if (tx.getStatus() != TokenTransactionStatus.PENDING) {
                return createIpnResponse("02", "Order already confirmed");
            }

            tx.setResponseCode(getParam(params, "vnp_response_code", "vnp_ResponseCode"));
            tx.setTransactionStatus(getParam(params, "vnp_transaction_status", "vnp_TransactionStatus"));
            tx.setTransactionNo(getParam(params, "vnp_transaction_no", "vnp_TransactionNo"));
            tx.setPayDate(getParam(params, "vnp_pay_date", "vnp_PayDate"));
            tx.setTokenId(getParam(params, "vnp_token", "vnp_Token", "vnp_token_id", "vnp_TokenId"));
            tx.setCardNumber(getParam(params, "vnp_card_number", "vnp_CardNumber"));
            tx.setRawIpn(params.toString());

            boolean success = "00".equals(tx.getResponseCode())
                    && (tx.getTransactionStatus() == null || "00".equals(tx.getTransactionStatus()));
            tx.setStatus(success ? TokenTransactionStatus.SUCCESS : TokenTransactionStatus.FAILED);
            tokenTransactionRepository.save(tx);

            log.info("Token IPN processed: txnRef={}, command={}, responseCode={}, transactionStatus={}, status={}",
                    txnRef,
                    getParam(params, "vnp_command", "vnp_Command"),
                    tx.getResponseCode(),
                    tx.getTransactionStatus(),
                    tx.getStatus());
            return createIpnResponse("00", "Confirm Success");
        } catch (Exception ex) {
            log.error("Token IPN unexpected error", ex);
            return createIpnResponse("99", "Unknown error");
        }
    }

    private void createPendingTransaction(
            String command,
            String txnRef,
            String appUserId,
            String tokenId,
            Long amountMinor
    ) {
        if (txnRef == null || txnRef.isBlank()) {
            throw new IllegalArgumentException("TxnRef không được để trống.");
        }
        if (tokenTransactionRepository.existsByTxnRef(txnRef)) {
            throw new IllegalArgumentException("TxnRef đã tồn tại, vui lòng tạo mã khác.");
        }
        TokenTransaction tx = new TokenTransaction();
        tx.setCommand(command);
        tx.setTxnRef(txnRef);
        tx.setAppUserId(appUserId);
        tx.setTokenId(tokenId);
        tx.setAmountMinor(amountMinor);
        tx.setStatus(TokenTransactionStatus.PENDING);
        tokenTransactionRepository.save(tx);
    }

    private void upsertFromCallback(Map<String, String> params, boolean isReturn, boolean signatureValid, boolean success) {
        String txnRef = getParam(params, "vnp_txn_ref", "vnp_TxnRef");
        if (txnRef == null || txnRef.isBlank()) {
            return;
        }

        TokenTransaction tx = tokenTransactionRepository.findByTxnRef(txnRef).orElseGet(() -> {
            TokenTransaction t = new TokenTransaction();
            t.setTxnRef(txnRef);
            t.setCommand(defaultString(getParam(params, "vnp_command", "vnp_Command"), "unknown"));
            t.setAppUserId(getParam(params, "vnp_app_user_id", "vnp_AppUserId"));
            t.setStatus(TokenTransactionStatus.PENDING);
            return t;
        });

        tx.setResponseCode(getParam(params, "vnp_response_code", "vnp_ResponseCode"));
        tx.setTransactionStatus(getParam(params, "vnp_transaction_status", "vnp_TransactionStatus"));
        tx.setTransactionNo(getParam(params, "vnp_transaction_no", "vnp_TransactionNo"));
        tx.setPayDate(getParam(params, "vnp_pay_date", "vnp_PayDate"));
        tx.setTokenId(getParam(params, "vnp_token", "vnp_Token", "vnp_token_id", "vnp_TokenId"));
        tx.setCardNumber(getParam(params, "vnp_card_number", "vnp_CardNumber"));
        Long amountMinor = parseLongSafe(getParam(params, "vnp_amount", "vnp_Amount"));
        tx.setAmountMinor(amountMinor);

        if (isReturn) {
            tx.setRawReturn(params.toString());
        } else {
            tx.setRawIpn(params.toString());
        }

        if (!signatureValid) {
            tx.setStatus(TokenTransactionStatus.FAILED);
        } else {
            tx.setStatus(success ? TokenTransactionStatus.SUCCESS : TokenTransactionStatus.FAILED);
        }

        tokenTransactionRepository.save(tx);
    }

    private String buildSignedUrl(String baseUrl, Map<String, String> params) {
        List<String> fieldNames = new ArrayList<>(params.keySet());
        Collections.sort(fieldNames);

        StringBuilder hashData = new StringBuilder();
        StringBuilder query = new StringBuilder();

        for (String fieldName : fieldNames) {
            String fieldValue = params.get(fieldName);
            if (fieldValue == null || fieldValue.isEmpty()) {
                continue;
            }
            String encodedFieldName = URLEncoder.encode(fieldName, StandardCharsets.US_ASCII);
            String encodedFieldValue = URLEncoder.encode(fieldValue, StandardCharsets.US_ASCII);
            hashData.append(encodedFieldName).append('=').append(encodedFieldValue).append('&');
            query.append(encodedFieldName).append('=').append(encodedFieldValue).append('&');
        }

        if (hashData.length() > 0) {
            hashData.setLength(hashData.length() - 1);
            query.setLength(query.length() - 1);
        }

        String secureHash = VNPayUtils.hmacSHA512(tokenConfig.getSecretKey(), hashData.toString());
        String queryUrl = query.toString() + "&vnp_secure_hash=" + secureHash;

        log.info("Token redirect: command={}, txnRef={}",
                params.get("vnp_command"), params.get("vnp_txn_ref"));
        String redirectUrl = baseUrl + "?" + queryUrl;
        auditLogService.logOutbound(
                VNPayAuditFlow.TOKEN,
                "TOKEN_REDIRECT_" + defaultString(params.get("vnp_command"), "unknown").toUpperCase(Locale.ROOT),
                params.get("vnp_txn_ref"),
                redirectUrl,
                "REDIRECT",
                params.toString(),
                null,
                null,
                null,
                null
        );
        return redirectUrl;
    }

    private String createSecureHash(Map<String, String> params) {
        List<String> fieldNames = new ArrayList<>(params.keySet());
        Collections.sort(fieldNames);

        StringBuilder hashData = new StringBuilder();
        for (String fieldName : fieldNames) {
            if (fieldName == null) {
                continue;
            }
            if ("vnp_SecureHash".equalsIgnoreCase(fieldName) || "vnp_secure_hash".equalsIgnoreCase(fieldName)
                    || "vnp_SecureHashType".equalsIgnoreCase(fieldName) || "vnp_secure_hash_type".equalsIgnoreCase(fieldName)) {
                continue;
            }
            String fieldValue = params.get(fieldName);
            if (fieldValue == null || fieldValue.isEmpty()) {
                continue;
            }
            String encodedValue = URLEncoder.encode(fieldValue, StandardCharsets.US_ASCII);
            hashData.append(fieldName).append('=').append(encodedValue).append('&');
        }
        if (hashData.length() > 0) {
            hashData.setLength(hashData.length() - 1);
        }
        return VNPayUtils.hmacSHA512(tokenConfig.getSecretKey(), hashData.toString());
    }

    private Map<String, String> createIpnResponse(String rspCode, String message) {
        Map<String, String> response = new HashMap<>();
        response.put("RspCode", rspCode);
        response.put("Message", message);
        return response;
    }

    private Long parseLongSafe(String value) {
        try {
            if (value == null || value.isBlank()) {
                return null;
            }
            return Long.parseLong(value);
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private String getNowGmt7() {
        Calendar cld = Calendar.getInstance(TimeZone.getTimeZone("Etc/GMT+7"));
        SimpleDateFormat formatter = new SimpleDateFormat("yyyyMMddHHmmss");
        return formatter.format(cld.getTime());
    }

    private void putIfNotBlank(Map<String, String> params, String key, String value) {
        if (value != null && !value.isBlank()) {
            params.put(key, value);
        }
    }

    private String normalizeLocale(String locale) {
        if (locale == null || locale.isBlank()) {
            return null;
        }
        String lower = locale.trim().toLowerCase(Locale.ROOT);
        return (lower.equals("vn") || lower.equals("en")) ? lower : "vn";
    }

    private String getParam(Map<String, String> params, String... keys) {
        for (String key : keys) {
            if (params.containsKey(key)) {
                return params.get(key);
            }
        }
        return null;
    }

    private String defaultString(String value, String defaultValue) {
        return value == null || value.isBlank() ? defaultValue : value;
    }
}
