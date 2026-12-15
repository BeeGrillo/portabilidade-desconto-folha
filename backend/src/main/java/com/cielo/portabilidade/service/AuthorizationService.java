package com.cielo.portabilidade.service;

import com.cielo.portabilidade.api.dto.AuthorizationSearchRequest;
import com.cielo.portabilidade.security.HmacMessageSigner;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.io.IOException;
import java.time.Instant;
import java.util.UUID;

@Service
public class AuthorizationService {

    private static final String MOCK_PATH = "/autorizacoes";

    private final RestClient restClient;
    private final ObjectMapper objectMapper;
    private final HmacMessageSigner signer;

    public AuthorizationService(
            RestClient.Builder restClientBuilder,
            ObjectMapper objectMapper,
            HmacMessageSigner signer,
            @Value("${AUTORIZACOES_MOCK_BASE_URL:http://localhost:3001}") String mockBaseUrl
    ) {
        this.restClient = restClientBuilder.baseUrl(mockBaseUrl).build();
        this.objectMapper = objectMapper;
        this.signer = signer;
    }

    public byte[] search(AuthorizationSearchRequest request) {
        byte[] requestBody;
        try {
            requestBody = objectMapper.writeValueAsBytes(request);
        } catch (IOException exception) {
            throw new IllegalStateException("Nao foi possivel serializar a consulta de autorizacoes.", exception);
        }

        String timestamp = Long.toString(Instant.now().getEpochSecond());
        String messageId = UUID.randomUUID().toString();
        String signature = signer.signRequest(timestamp, messageId, requestBody);

        ResponseEntity<byte[]> upstreamResponse;
        try {
            upstreamResponse = restClient.post()
                    .uri(MOCK_PATH)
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
                upstreamResponse.getStatusCode().value() != 200
                || responseBody == null
                || !timestamp.equals(responseTimestamp)
                || !messageId.equals(responseMessageId)
                || !signer.verifyResponse(
                        upstreamResponse.getStatusCode().value(),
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
        if (responseContentType == null || !MediaType.APPLICATION_JSON.isCompatibleWith(responseContentType)) {
            throw new AuthorizationServiceException(
                    "O sistema de autorizacoes retornou um formato de resposta invalido."
            );
        }

        try {
            JsonNode payload = objectMapper.readTree(responseBody);
            if (payload == null || !payload.path("autorizacoes").isArray()) {
                throw new AuthorizationServiceException(
                        "A resposta do sistema de autorizacoes nao possui o formato esperado."
                );
            }
        } catch (IOException exception) {
            throw new AuthorizationServiceException(
                    "O sistema de autorizacoes retornou JSON invalido.",
                    exception
            );
        }

        return responseBody;
    }
}
