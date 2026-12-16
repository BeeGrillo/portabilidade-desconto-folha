package com.cielo.portabilidade.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.HexFormat;
import java.util.regex.Pattern;

@Component
public class HmacMessageSigner {

    private static final String PATH = "/autorizacoes";
    private static final long TIMESTAMP_TOLERANCE_SECONDS = 300;
    private static final Pattern SIGNATURE_PATTERN = Pattern.compile("^sha256=([a-f0-9]{64})$");
    private final byte[] secret;

    public HmacMessageSigner(@Value("${AUTORIZACOES_HMAC_SECRET}") String secret) {
        byte[] secretBytes = secret.getBytes(StandardCharsets.UTF_8);
        if (secretBytes.length < 32) {
            throw new IllegalArgumentException(
                    "AUTORIZACOES_HMAC_SECRET deve conter pelo menos 32 bytes."
            );
        }
        this.secret = secretBytes;
    }

    public String signRequest(String timestamp, String messageId, byte[] body) {
        return signRequest(PATH, timestamp, messageId, body);
    }

    public String signRequest(String path, String timestamp, String messageId, byte[] body) {
        String prefix = "request\nPOST\n" + path + "\n" + timestamp + "\n" + messageId + "\n";
        return "sha256=" + HexFormat.of().formatHex(calculateSignature(prefix, body));
    }

    public boolean verifyResponse(
            int statusCode,
            String timestamp,
            String messageId,
            byte[] body,
            String signature
    ) {
        return verifyResponse(statusCode, PATH, timestamp, messageId, body, signature);
    }

    public boolean verifyResponse(
            int statusCode,
            String path,
            String timestamp,
            String messageId,
            byte[] body,
            String signature
    ) {
        if (!isFreshTimestamp(timestamp) || messageId == null || signature == null) {
            return false;
        }

        var matcher = SIGNATURE_PATTERN.matcher(signature);
        if (!matcher.matches()) {
            return false;
        }

        String prefix = "response\n" + statusCode + "\n" + path + "\n"
                + timestamp + "\n" + messageId + "\n";
        byte[] expected = calculateSignature(prefix, body);
        byte[] received = HexFormat.of().parseHex(matcher.group(1));
        return MessageDigest.isEqual(expected, received);
    }

    private boolean isFreshTimestamp(String timestamp) {
        if (timestamp == null || !timestamp.matches("\\d+")) {
            return false;
        }

        try {
            long issuedAt = Long.parseLong(timestamp);
            long now = Instant.now().getEpochSecond();
            return issuedAt >= now - TIMESTAMP_TOLERANCE_SECONDS
                    && issuedAt <= now + TIMESTAMP_TOLERANCE_SECONDS;
        } catch (NumberFormatException exception) {
            return false;
        }
    }

    private byte[] calculateSignature(String canonicalPrefix, byte[] body) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret, "HmacSHA256"));
            mac.update(canonicalPrefix.getBytes(StandardCharsets.UTF_8));
            return mac.doFinal(body);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("HMAC-SHA256 nao esta disponivel.", exception);
        } catch (java.security.InvalidKeyException exception) {
            throw new IllegalStateException("A chave HMAC configurada nao e valida.", exception);
        }
    }
}
