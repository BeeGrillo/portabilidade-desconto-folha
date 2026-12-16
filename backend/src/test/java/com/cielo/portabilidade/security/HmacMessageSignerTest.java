package com.cielo.portabilidade.security;

import org.junit.jupiter.api.Test;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.HexFormat;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HmacMessageSignerTest {

    private static final String SECRET = "a-local-test-secret-with-at-least-32-bytes";
    private static final String PATH = "/autorizacoes";
    private final HmacMessageSigner signer = new HmacMessageSigner(SECRET);

    @Test
    void signsRequestUsingTheSharedCanonicalFormat() throws Exception {
        String timestamp = Long.toString(Instant.now().getEpochSecond());
        String messageId = UUID.randomUUID().toString();
        byte[] body = "{\"beneficiarioId\":\"BEN-10001\"}".getBytes(StandardCharsets.UTF_8);
        String canonical = "request\nPOST\n" + PATH + "\n" + timestamp + "\n" + messageId + "\n";

        assertEquals(sign(SECRET, canonical, body), signer.signRequest(timestamp, messageId, body));
    }

    @Test
    void signsAndVerifiesMessagesForAnotherMockEndpointPath() throws Exception {
        String path = "/portabilidades";
        String timestamp = Long.toString(Instant.now().getEpochSecond());
        String messageId = UUID.randomUUID().toString();
        byte[] body = "{\"beneficiarioId\":\"00000000-0000-0000-0000-000000000001\"}"
                .getBytes(StandardCharsets.UTF_8);
        String requestCanonical = "request\nPOST\n" + path + "\n"
                + timestamp + "\n" + messageId + "\n";
        byte[] responseBody = "{\"autorizacaoId\":\"00000000-0000-0000-0000-000000000002\"}"
                .getBytes(StandardCharsets.UTF_8);
        String responseCanonical = "response\n201\n" + path + "\n"
                + timestamp + "\n" + messageId + "\n";
        String responseSignature = sign(SECRET, responseCanonical, responseBody);

        assertEquals(
                sign(SECRET, requestCanonical, body),
                signer.signRequest(path, timestamp, messageId, body)
        );
        assertTrue(signer.verifyResponse(
                201,
                path,
                timestamp,
                messageId,
                responseBody,
                responseSignature
        ));
    }

    @Test
    void verifiesAuthenticFreshResponseAndRejectsTamperingOrExpiredTimestamp() throws Exception {
        String timestamp = Long.toString(Instant.now().getEpochSecond());
        String messageId = UUID.randomUUID().toString();
        byte[] responseBody = "{\"autorizacoes\":[]}".getBytes(StandardCharsets.UTF_8);
        String canonical = "response\n200\n" + PATH + "\n" + timestamp + "\n" + messageId + "\n";
        String signature = sign(SECRET, canonical, responseBody);

        assertTrue(signer.verifyResponse(200, timestamp, messageId, responseBody, signature));
        assertFalse(signer.verifyResponse(
                200,
                timestamp,
                messageId,
                "{\"autorizacoes\":[{}]}".getBytes(StandardCharsets.UTF_8),
                signature
        ));

        String expiredTimestamp = Long.toString(Instant.now().getEpochSecond() - 301);
        String expiredCanonical = "response\n200\n" + PATH + "\n"
                + expiredTimestamp + "\n" + messageId + "\n";
        assertFalse(signer.verifyResponse(
                200,
                expiredTimestamp,
                messageId,
                responseBody,
                sign(SECRET, expiredCanonical, responseBody)
        ));
    }

    private static String sign(String secret, String canonical, byte[] body) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        mac.update(canonical.getBytes(StandardCharsets.UTF_8));
        return "sha256=" + HexFormat.of().formatHex(mac.doFinal(body));
    }
}
