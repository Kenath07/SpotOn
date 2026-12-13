package com.SpotOn.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import java.security.MessageDigest;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

@Service
public class PayHereService {

    @Value("${payhere.merchant.id}")
    private String merchantId;

    @Value("${payhere.merchant.secret}")
    private String merchantSecret;

    @Value("${payhere.api.sandbox}")
    private boolean isSandbox;

    private static final String SANDBOX_GATEWAY = "https://sandbox.payhere.lk/pay/checkout";
    private static final String LIVE_GATEWAY = "https://www.payhere.lk/pay/checkout";

    /**
     * Generate MD5 hash for PayHere security
     */
    public String generateHash(String input) throws Exception {
        MessageDigest md = MessageDigest.getInstance("MD5");
        byte[] messageDigest = md.digest(input.getBytes());
        StringBuilder sb = new StringBuilder();
        for (byte b : messageDigest) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString().toUpperCase();
    }

    private String buildMerchantSecretHash() throws Exception {
        return generateHash(merchantSecret);
    }

    private String buildPaymentHash(String orderId, String amount, String currency) throws Exception {
        String secretHash = buildMerchantSecretHash();
        String hashInput = merchantId + orderId + amount + currency + secretHash;
        return generateHash(hashInput);
    }

    /**
     * Create payment request parameters for PayHere checkout
     */
    public Map<String, Object> createPaymentRequest(
            String orderId,
            Double amount,
            String itemsDescription,
            String customerFirstName,
            String customerLastName,
            String customerEmail,
            String customerPhone,
            String returnUrl,
            String cancelUrl,
            String notifyUrl) throws Exception {

        Map<String, Object> paymentRequest = new HashMap<>();
        
        // Required fields
        paymentRequest.put("merchant_id", merchantId);
        paymentRequest.put("return_url", returnUrl);
        paymentRequest.put("cancel_url", cancelUrl);
        paymentRequest.put("notify_url", notifyUrl);
        
        // Order details
        paymentRequest.put("order_id", orderId);
        paymentRequest.put("items", itemsDescription);
        // PayHere needs a dot as the decimal separator, so do not use the default locale.
        String formattedAmount = String.format(Locale.US, "%.2f", amount);
        String currency = "LKR";
        paymentRequest.put("amount", formattedAmount);
        paymentRequest.put("currency", currency);
        
        // Customer details
        paymentRequest.put("first_name", customerFirstName);
        paymentRequest.put("last_name", customerLastName);
        paymentRequest.put("email", customerEmail);
        paymentRequest.put("phone", customerPhone);
        
        // Address (required by PayHere)
        paymentRequest.put("address", "Parking");
        paymentRequest.put("city", "Online");
        paymentRequest.put("country", "Sri Lanka");

        // Generate hash for security (MERCHANT_ID + ORDER_ID + AMOUNT + CURRENCY + MD5(MERCHANT_SECRET))
        paymentRequest.put("hash", buildPaymentHash(orderId, formattedAmount, currency));

        return paymentRequest;
    }

    /**
     * Get PayHere payment gateway URL
     */
    public String getPaymentGatewayUrl() {
        return isSandbox ? SANDBOX_GATEWAY : LIVE_GATEWAY;
    }

    /**
     * Verify payment hash from PayHere webhook response
     */
    public boolean verifyPaymentHash(String orderId, String amount, String currency, String hash) throws Exception {
        String calculatedHash = buildPaymentHash(orderId, amount, currency);
        return calculatedHash.equalsIgnoreCase(hash);
    }

    public boolean verifyWebhookHash(String orderId, String amount, String currency, String status, String hash) throws Exception {
        String secretHash = buildMerchantSecretHash();
        String hashInput = merchantId + orderId + amount + currency + status + secretHash;
        String calculatedHash = generateHash(hashInput);
        return calculatedHash.equalsIgnoreCase(hash);
    }

    /**
     * Get merchant details
     */
    public String getMerchantId() {
        return merchantId;
    }

    /**
     * Check if sandbox mode is enabled
     */
    public boolean isSandboxMode() {
        return isSandbox;
    }
}
