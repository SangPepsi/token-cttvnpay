package com.vnpay.springboot.token.controller;

import com.vnpay.springboot.Config.VNPayIpnSecurityConfig;
import com.vnpay.springboot.Config.VNPayTokenConfig;
import com.vnpay.springboot.Util.VNPayUtils;
import com.vnpay.springboot.audit.entity.VNPayAuditFlow;
import com.vnpay.springboot.audit.service.VNPayAuditLogService;
import com.vnpay.springboot.token.dto.TokenCreateRequest;
import com.vnpay.springboot.token.dto.TokenPayCreateRequest;
import com.vnpay.springboot.token.dto.TokenPayRequest;
import com.vnpay.springboot.token.dto.TokenRemoveRequest;
import com.vnpay.springboot.token.dto.TokenReturnResult;
import com.vnpay.springboot.token.service.VNPayTokenService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.Enumeration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/vnpay/token")
public class VNPayTokenController {

    private final VNPayTokenService tokenService;
    private final VNPayTokenConfig tokenConfig;
    private final VNPayIpnSecurityConfig ipnSecurityConfig;
    private final VNPayAuditLogService auditLogService;

    public VNPayTokenController(
            VNPayTokenService tokenService,
            VNPayTokenConfig tokenConfig,
            VNPayIpnSecurityConfig ipnSecurityConfig,
            VNPayAuditLogService auditLogService) {
        this.tokenService = tokenService;
        this.tokenConfig = tokenConfig;
        this.ipnSecurityConfig = ipnSecurityConfig;
        this.auditLogService = auditLogService;
    }

    @GetMapping("/create")
    public String showTokenCreate(Model model) {
        model.addAttribute("defaultReturnUrl", tokenConfig.getReturnUrl());
        model.addAttribute("defaultCancelUrl", tokenConfig.getCancelUrl());
        return "vnpay_token_create";
    }

    @PostMapping("/create")
    public String createToken(
            @Valid TokenCreateRequest request,
            BindingResult bindingResult,
            HttpServletRequest httpRequest,
            Model model) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("error", "Vui lòng kiểm tra lại thông tin tạo token.");
            return "vnpay_token_create";
        }
        String clientIp = VNPayUtils.getIpAddress(httpRequest);
        try {
            String redirectUrl = tokenService.buildTokenCreateUrl(request, clientIp);
            return "redirect:" + redirectUrl;
        } catch (IllegalArgumentException ex) {
            model.addAttribute("defaultReturnUrl", tokenConfig.getReturnUrl());
            model.addAttribute("defaultCancelUrl", tokenConfig.getCancelUrl());
            model.addAttribute("error", ex.getMessage());
            return "vnpay_token_create";
        }
    }

    @GetMapping("/pay-create")
    public String showPayCreate(Model model) {
        model.addAttribute("defaultReturnUrl", tokenConfig.getReturnUrl());
        model.addAttribute("defaultCancelUrl", tokenConfig.getCancelUrl());
        return "vnpay_token_pay_create";
    }

    @PostMapping("/pay-create")
    public String payAndCreate(
            @Valid TokenPayCreateRequest request,
            BindingResult bindingResult,
            HttpServletRequest httpRequest,
            Model model) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("error", "Vui lòng kiểm tra lại thông tin thanh toán + lưu token.");
            return "vnpay_token_pay_create";
        }
        String clientIp = VNPayUtils.getIpAddress(httpRequest);
        try {
            String redirectUrl = tokenService.buildPayAndCreateUrl(request, clientIp);
            return "redirect:" + redirectUrl;
        } catch (IllegalArgumentException ex) {
            model.addAttribute("defaultReturnUrl", tokenConfig.getReturnUrl());
            model.addAttribute("defaultCancelUrl", tokenConfig.getCancelUrl());
            model.addAttribute("error", ex.getMessage());
            return "vnpay_token_pay_create";
        }
    }

    @GetMapping("/pay")
    public String showTokenPay(Model model) {
        model.addAttribute("defaultReturnUrl", tokenConfig.getReturnUrl());
        model.addAttribute("defaultCancelUrl", tokenConfig.getCancelUrl());
        return "vnpay_token_pay";
    }

    @PostMapping("/pay")
    public String tokenPay(
            @Valid TokenPayRequest request,
            BindingResult bindingResult,
            HttpServletRequest httpRequest,
            Model model) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("error", "Vui lòng kiểm tra lại thông tin thanh toán token.");
            return "vnpay_token_pay";
        }
        String clientIp = VNPayUtils.getIpAddress(httpRequest);
        try {
            String redirectUrl = tokenService.buildTokenPayUrl(request, clientIp);
            return "redirect:" + redirectUrl;
        } catch (IllegalArgumentException ex) {
            model.addAttribute("defaultReturnUrl", tokenConfig.getReturnUrl());
            model.addAttribute("defaultCancelUrl", tokenConfig.getCancelUrl());
            model.addAttribute("error", ex.getMessage());
            return "vnpay_token_pay";
        }
    }

    @GetMapping("/remove")
    public String showRemove(Model model) {
        model.addAttribute("defaultReturnUrl", tokenConfig.getReturnUrl());
        model.addAttribute("defaultCancelUrl", tokenConfig.getCancelUrl());
        return "vnpay_token_remove";
    }

    @PostMapping("/remove")
    public String removeToken(
            @Valid TokenRemoveRequest request,
            BindingResult bindingResult,
            HttpServletRequest httpRequest,
            Model model) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("error", "Vui lòng kiểm tra lại thông tin xóa token.");
            return "vnpay_token_remove";
        }
        String clientIp = VNPayUtils.getIpAddress(httpRequest);
        try {
            String redirectUrl = tokenService.buildTokenRemoveUrl(request, clientIp);
            return "redirect:" + redirectUrl;
        } catch (IllegalArgumentException ex) {
            model.addAttribute("defaultReturnUrl", tokenConfig.getReturnUrl());
            model.addAttribute("defaultCancelUrl", tokenConfig.getCancelUrl());
            model.addAttribute("error", ex.getMessage());
            return "vnpay_token_remove";
        }
    }

    @GetMapping("/return")
    public String handleReturn(HttpServletRequest request, Model model) {
        Map<String, String> params = collectParams(request);
        auditLogService.logInbound(
                VNPayAuditFlow.TOKEN,
                "TOKEN_RETURN",
                getCorrId(params),
                VNPayUtils.getFullRequestUrl(request),
                request.getMethod(),
                VNPayUtils.getIpAddress(request),
                getUserAgent(request),
                params
        );
        TokenReturnResult result = tokenService.processReturn(params);
        model.addAttribute("result", result);
        return "vnpay_token_return";
    }

    @RequestMapping(value = "/ipn", method = {RequestMethod.GET, RequestMethod.POST})
    @ResponseBody
    public Map<String, String> handleIpn(HttpServletRequest request) {
        Map<String, String> params = collectParams(request);
        String corrId = getCorrId(params);
        String remoteIp = VNPayUtils.getIpAddress(request);
        String fullUrl = VNPayUtils.getFullRequestUrl(request);
        auditLogService.logInbound(
                VNPayAuditFlow.TOKEN,
                "TOKEN_IPN",
                corrId,
                fullUrl,
                request.getMethod(),
                remoteIp,
                getUserAgent(request),
                params
        );

        Map<String, String> response;
        if (!isIpAllowed(remoteIp)) {
            response = new HashMap<>();
            response.put("RspCode", "99");
            response.put("Message", "Invalid IP");
        } else {
            response = tokenService.processIpn(params);
        }

        auditLogService.logOutbound(
                VNPayAuditFlow.TOKEN,
                "TOKEN_IPN_RESPONSE",
                corrId,
                fullUrl,
                request.getMethod(),
                "remoteIp=" + remoteIp + ", whitelistEnforced=" + ipnSecurityConfig.isEnforceWhitelist() + ", params=" + params,
                200,
                response.toString(),
                null,
                null
        );
        return response;
    }

    private boolean isIpAllowed(String remoteIp) {
        if (!ipnSecurityConfig.isEnforceWhitelist()) {
            return true;
        }
        List<String> whitelist = ipnSecurityConfig.getWhitelist();
        if (whitelist == null || whitelist.isEmpty()) {
            return false;
        }
        String normalizedIp = remoteIp == null ? "" : remoteIp.trim();
        return whitelist.stream()
                .map(v -> v == null ? "" : v.trim())
                .filter(v -> !v.isEmpty())
                .collect(Collectors.toSet())
                .contains(normalizedIp);
    }

    private String getCorrId(Map<String, String> params) {
        if (params == null) {
            return null;
        }
        String v = params.get("vnp_txn_ref");
        return (v == null || v.isBlank()) ? params.get("vnp_TxnRef") : v;
    }

    private String getUserAgent(HttpServletRequest request) {
        String userAgent = request.getHeader("User-Agent");
        return userAgent == null ? "Unknown" : userAgent;
    }

    private Map<String, String> collectParams(HttpServletRequest request) {
        Map<String, String> params = new HashMap<>();
        Enumeration<String> names = request.getParameterNames();
        while (names.hasMoreElements()) {
            String name = names.nextElement();
            params.put(name, request.getParameter(name));
        }
        return params;
    }
}
