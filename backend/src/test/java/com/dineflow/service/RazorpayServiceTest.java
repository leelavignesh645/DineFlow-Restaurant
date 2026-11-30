package com.dineflow.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;
import static org.junit.jupiter.api.Assertions.*;

class RazorpayServiceTest {

    private static RazorpayService svc(String key, String secret, String webhook, boolean allowLive) {
        return new RazorpayService(new ObjectMapper(), key, secret, webhook, allowLive);
    }

    private static String hmac(String secret, String data) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        return HexFormat.of().formatHex(mac.doFinal(data.getBytes(StandardCharsets.UTF_8)));
    }

    @Test
    void knownHmacVectorIsAccepted() {
        // Well-known HMAC-SHA256 test vector
        String sig = "f7bc83f430538424b13298e6aa6fb143ef4d59a14946175997479dbc2d1a3cd8";
        assertTrue(RazorpayService.verifySignature("The quick brown fox jumps over the lazy dog", sig, "key"));
    }

    @Test
    void wrongSignatureIsRejected() {
        assertFalse(RazorpayService.verifySignature("payload", "deadbeef", "key"));
    }

    @Test
    void blankSecretIsRejected() {
        assertFalse(RazorpayService.verifySignature("payload", "anything", ""));
    }

    @Test
    void paymentSignatureMustMatchOrderAndPaymentIds() throws Exception {
        RazorpayService s = svc("rzp_test_key", "topsecret", "whsec", false);
        String good = hmac("topsecret", "order_1|pay_1");
        assertTrue(s.verifyPayment("order_1", "pay_1", good));
        assertFalse(s.verifyPayment("order_1", "pay_2", good)); // tampered payment id
        assertFalse(s.verifyPayment("order_2", "pay_1", good)); // tampered order id
    }

    @Test
    void webhookUsesItsOwnSecret() throws Exception {
        RazorpayService s = svc("rzp_test_k", "s", "whsec", false);
        String body = "{\"event\":\"payment.captured\"}";
        assertTrue(s.verifyWebhook(body, hmac("whsec", body)));
        assertFalse(s.verifyWebhook(body, hmac("s", body)));
    }

    @Test
    void testKeysAreAcceptedWhenBothKeysPresent() {
        assertTrue(svc("rzp_test_abc", "secret", "", false).configured());
        assertFalse(svc("", "secret", "", false).configured());
        assertFalse(svc("rzp_test_abc", "", "", false).configured());
    }

    @Test
    void liveKeysAreRefusedUnlessExplicitlyAllowed() {
        assertFalse(svc("rzp_live_abc", "secret", "", false).configured());
        assertTrue(svc("rzp_live_abc", "secret", "", true).configured());
    }
}
