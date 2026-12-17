package com.cielo.portabilidade.service;

import com.cielo.portabilidade.api.dto.AuthorizationSearchRequest;
import com.cielo.portabilidade.api.dto.PortabilityAuthorizationRequest;
import com.cielo.portabilidade.entity.Beneficiario;
import com.cielo.portabilidade.repository.BeneficiarioRepository;
import com.cielo.portabilidade.security.HmacMessageSigner;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.http.client.MockClientHttpResponse;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;

class AuthorizationServiceTest {

    private static final String SECRET = "a-local-test-secret-with-at-least-32-bytes";

    @Test
    void reportsNotFoundWhenExternalSearchReturnsNoAuthorizations() {
        String baseUrl = "http://mock-autorizacoes.test";
        byte[] responseBytes = "{\"autorizacoes\":[]}".getBytes(StandardCharsets.UTF_8);
        RestClient.Builder restClientBuilder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(restClientBuilder).build();
        BeneficiarioRepository repository = mock(BeneficiarioRepository.class);

        server.expect(requestTo(baseUrl + "/autorizacoes"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(request -> {
                    String timestamp = request.getHeaders().getFirst("X-Message-Timestamp");
                    String messageId = request.getHeaders().getFirst("X-Message-Id");
                    MockClientHttpResponse response = new MockClientHttpResponse(
                            responseBytes,
                            HttpStatus.OK
                    );
                    response.getHeaders().setContentType(MediaType.APPLICATION_JSON);
                    response.getHeaders().set("X-Message-Timestamp", timestamp);
                    response.getHeaders().set("X-Message-Id", messageId);
                    response.getHeaders().set(
                            "X-Message-Signature",
                            signResponse(200, "/autorizacoes", timestamp, messageId, responseBytes)
                    );
                    return response;
                });

        AuthorizationMockClient mockClient = new AuthorizationMockClient(
                restClientBuilder,
                new ObjectMapper(),
                new HmacMessageSigner(SECRET),
                baseUrl
        );
        AuthorizationService service = new AuthorizationService(mockClient, repository);

        assertThrows(
                ResourceNotFoundException.class,
                () -> service.search(new AuthorizationSearchRequest("BEN-00000", "conv_bradesco_01"))
        );
        server.verify();
    }

    @Test
    void createsExternalAuthorizationAndStoresItsIdOnBeneficiary() {
        UUID beneficiaryId = UUID.fromString("7b6fc28e-313a-45d7-b67a-38f5bfc9df04");
        UUID authorizationId = UUID.fromString("48f89b17-e670-4db4-b0cc-a0e16f18cc74");
        String baseUrl = "http://mock-autorizacoes.test";
        String responseBody = "{\"autorizacaoId\":\"" + authorizationId + "\"}";
        byte[] responseBytes = responseBody.getBytes(StandardCharsets.UTF_8);
        RestClient.Builder restClientBuilder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(restClientBuilder).build();
        BeneficiarioRepository repository = mock(BeneficiarioRepository.class);
        Beneficiario beneficiary = new Beneficiario(beneficiaryId, "Teste");
        when(repository.findById(beneficiaryId)).thenReturn(Optional.of(beneficiary));

        server.expect(requestTo(baseUrl + "/portabilidades"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().json("""
                        {"beneficiarioId":"%s","convenioId":"conv_bradesco_01"}
                        """.formatted(beneficiaryId)))
                .andRespond(request -> {
                    String timestamp = request.getHeaders().getFirst("X-Message-Timestamp");
                    String messageId = request.getHeaders().getFirst("X-Message-Id");
                    String signature = signResponse(
                            201,
                            "/portabilidades",
                            timestamp,
                            messageId,
                            responseBytes
                    );
                    MockClientHttpResponse response = new MockClientHttpResponse(
                            responseBytes,
                            HttpStatus.CREATED
                    );
                    response.getHeaders().setContentType(MediaType.APPLICATION_JSON);
                    response.getHeaders().set("X-Message-Timestamp", timestamp);
                    response.getHeaders().set("X-Message-Id", messageId);
                    response.getHeaders().set("X-Message-Signature", signature);
                    return response;
                });

        AuthorizationMockClient mockClient = new AuthorizationMockClient(
                restClientBuilder,
                new ObjectMapper(),
                new HmacMessageSigner(SECRET),
                baseUrl
        );
        AuthorizationService service = new AuthorizationService(mockClient, repository);

        UUID result = service.createPortabilityAuthorization(
                new PortabilityAuthorizationRequest(beneficiaryId, "conv_bradesco_01")
        );

        assertEquals(authorizationId, result);
        assertEquals("conv_bradesco_01", beneficiary.getConvenioId());
        assertEquals(authorizationId, beneficiary.getAutorizacaoId());
        assertNotNull(beneficiary.getDataAutorizacao());
        verify(repository).save(beneficiary);
        server.verify();
    }

    private static String signResponse(
            int statusCode,
            String path,
            String timestamp,
            String messageId,
            byte[] body
    ) {
        try {
            javax.crypto.Mac mac = javax.crypto.Mac.getInstance("HmacSHA256");
            mac.init(new javax.crypto.spec.SecretKeySpec(
                    SECRET.getBytes(StandardCharsets.UTF_8),
                    "HmacSHA256"
            ));
            mac.update(
                    ("response\n" + statusCode + "\n" + path + "\n"
                            + timestamp + "\n" + messageId + "\n")
                            .getBytes(StandardCharsets.UTF_8)
            );
            return "sha256=" + java.util.HexFormat.of().formatHex(mac.doFinal(body));
        } catch (Exception exception) {
            throw new IllegalStateException(exception);
        }
    }
}
