package com.dineflow.service;

import com.dineflow.exception.ApiException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.Base64;
import java.util.HexFormat;

@Service
@Slf4j
public class RazorpayService {
    private final ObjectMapper mapper;
    private final String keyId;
    private final String keySecret;
    private final String webhookSecret;
    private final boolean allowLive;
    private final HttpClient http = HttpClient.newHttpClient();

    public RazorpayService(ObjectMapper mapper,
                           @Value("${app.razorpay.key-id:}") String keyId,
                           @Value("${app.razorpay.key-secret:}") String keySecret,
                           @Value("${app.razorpay.webhook-secret:}") String webhookSecret,
                           @Value("${app.razorpay.allow-live:false}") boolean allowLive) {
        this.mapper = mapper;
        this.keyId = keyId;
        this.keySecret = keySecret;
        this.webhookSecret = webhookSecret;
        this.allowLive = allowLive;
        if (keyId != null && keyId.startsWith("rzp_live_") && !allowLive) {
            log.error("Razorpay LIVE key detected but RAZORPAY_ALLOW_LIVE is not true: online payments are DISABLED. Use rzp_test_ keys.");
        }
    }

    /** True only when both keys are present AND (the key is a test key, or live mode was explicitly allowed). */
    public boolean configured() {
        boolean hasKeys = keyId != null && !keyId.isBlank() && keySecret != null && !keySecret.isBlank();
        return hasKeys && (keyId.startsWith("rzp_test_") || allowLive);
    }

    public String keyId() { return keyId; }

    /** Creates an order at Razorpay and returns its id (e.g. order_Abc123). Amount is in paise. */
    public String createOrder(long amountPaise, String receipt) {
        try {
            ObjectNode body = mapper.createObjectNode();
            body.put("amount", amountPaise);
            body.put("currency", "INR");
            body.put("receipt", receipt);
            String basic = Base64.getEncoder().encodeToString((keyId + ":" + keySecret).getBytes(StandardCharsets.UTF_8));
            HttpRequest req = HttpRequest.newBuilder(URI.create("https://api.razorpay.com/v1/orders"))
                    .timeout(Duration.ofSeconds(20))
                    .header("Content-Type", "application/json")
                    .header("Authorization", "Basic " + basic)
                    .POST(HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(body))).build();
            HttpResponse<String> res = http.send(req, HttpResponse.BodyHandlers.ofString());
            if (res.statusCode() != 200) {
                log.warn("Razorpay order creation failed: {} {}", res.statusCode(), res.body());
                throw new ApiException(HttpStatus.BAD_GATEWAY, "Payment gateway error. Please try again.");
            }
            return mapper.readTree(res.body()).path("id").asText();
        } catch (ApiException e) {
            throw e;
        } catch (Exception e) {
            if (e instanceof InterruptedException) Thread.currentThread().interrupt();
            log.warn("Razorpay call failed", e);
            throw new ApiException(HttpStatus.BAD_GATEWAY, "Could not reach the payment gateway. Please try again.");
        }
    }

    /** Checks the signature Razorpay Checkout returns after a successful payment. */
    public boolean verifyPayment(String razorpayOrderId, String razorpayPaymentId, String signature) {
        return verifySignature(razorpayOrderId + "|" + razorpayPaymentId, signature, keySecret);
    }

    public boolean verifyWebhook(String rawBody, String signature) {
        return verifySignature(rawBody, signature, webhookSecret);
    }

    /** HMAC-SHA256 of payload with secret, compared (in constant time) to the hex signature. */
    public static boolean verifySignature(String payload, String signature, String secret) {
        if (secret == null || secret.isBlank() || signature == null || payload == null) return false;
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            String expected = HexFormat.of().formatHex(mac.doFinal(payload.getBytes(StandardCharsets.UTF_8)));
            return MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8),
                    signature.trim().toLowerCase().getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) {
            return false;
        }
    }
}
