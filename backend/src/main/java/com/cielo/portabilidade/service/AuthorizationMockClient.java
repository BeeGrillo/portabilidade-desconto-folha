package com.cielo.portabilidade.service;

import com.cielo.portabilidade.security.HmacMessageSigner;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.io.IOException;
import java.time.Instant;
import java.util.UUID;

@Component
public class AuthorizationMockClient {

    private final RestClient restClient;
    private final ObjectMapper objectMapper;
    private final HmacMessageSigner signer;

    public AuthorizationMockClient(
            RestClient.Builder restClientBuilder,
            ObjectMapper objectMapper,
            HmacMessageSigner signer,
            @Value("${AUTORIZACOES_MOCK_BASE_URL:http://localhost:3001}") String mockBaseUrl
    ) {
        this.restClient = restClientBuilder.baseUrl(mockBaseUrl).build();
        this.objectMapper = objectMapper;
        this.signer = signer;
    }

    public SignedJsonResponse postSignedJson(String path, Object request, int expectedStatus) {
        byte[] requestBody;
        try {
            requestBody = objectMapper.writeValueAsBytes(request);
        } catch (IOException exception) {
            throw new IllegalStateException(
                    "Nao foi possivel serializar a mensagem para o sistema de autorizacoes.",
                    exception
            );
        }

        String timestamp = Long.toString(Instant.now().getEpochSecond());
        String messageId = UUID.randomUUID().toString();
        String signature = signer.signRequest(path, timestamp, messageId, requestBody);

        ResponseEntity<byte[]> upstreamResponse;
        try {
            upstreamResponse = restClient.post()
                    .uri(path)
                    .contentType(MediaType.APPLICATION_JSON)
                    .header("X-Message-Timestamp", timestamp)
                    .header("X-Message-Id", messageId)
                    .header("X-Message-Signature", signature)
                    .body(requestBody)
                    .retrieve()
                    .toEntity(byte[].class);
        } catch (RestClientException exception) {
            throw new AuthorizationServiceException(
                    "Nao foi possivel obter uma resposta valida do sistema de autorizacoes.",
                    exception
            );
        }

        byte[] responseBody = upstreamResponse.getBody();
        HttpHeaders responseHeaders = upstreamResponse.getHeaders();
        String responseTimestamp = responseHeaders.getFirst("X-Message-Timestamp");
        String responseMessageId = responseHeaders.getFirst("X-Message-Id");
        String responseSignature = responseHeaders.getFirst("X-Message-Signature");

        if (
                upstreamResponse.getStatusCode().value() != expectedStatus
                || responseBody == null
                || !timestamp.equals(responseTimestamp)
                || !messageId.equals(responseMessageId)
                || !signer.verifyResponse(
                        upstreamResponse.getStatusCode().value(),
                        path,
                        responseTimestamp,
                        messageId,
                        responseBody,
                        responseSignature
                )
        ) {
            throw new AuthorizationServiceException(
                    "A resposta do sistema de autorizacoes nao passou na verificacao de integridade."
            );
        }

        MediaType responseContentType = responseHeaders.getContentType();
        if (
                responseContentType == null
                || !MediaType.APPLICATION_JSON.isCompatibleWith(responseContentType)
        ) {
            throw new AuthorizationServiceException(
                    "O sistema de autorizacoes retornou um formato de resposta invalido."
            );
        }

        try {
            JsonNode payload = objectMapper.readTree(responseBody);
            if (payload == null || !payload.isObject()) {
                throw new AuthorizationServiceException(
                        "A resposta do sistema de autorizacoes nao possui o formato esperado."
                );
            }
            return new SignedJsonResponse(responseBody, payload);
        } catch (IOException exception) {
            throw new AuthorizationServiceException(
                    "O sistema de autorizacoes retornou JSON invalido.",
                    exception
            );
        }
    }

    public record SignedJsonResponse(byte[] body, JsonNode payload) {
    }
}
