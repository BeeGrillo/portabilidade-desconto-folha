package com.cielo.portabilidade.service;

import com.cielo.portabilidade.api.dto.AgendaParcelaResponse;
import com.cielo.portabilidade.entity.Beneficiario;
import com.cielo.portabilidade.entity.StatusParcela;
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
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;

class AgendaServiceTest {

    private static final String SECRET = "a-local-test-secret-with-at-least-32-bytes";

    @Test
    void fetchesAndValidatesInstallmentsForBeneficiaryAgreement() {
        UUID beneficiaryId = UUID.fromString("7b6fc28e-313a-45d7-b67a-38f5bfc9df04");
        String baseUrl = "http://mock-autorizacoes.test";
        String responseBody = """
                {"parcelas":[
                  {
                    "parcelaId":"f4915038-4a63-4a6e-9ef7-04bd4a8f3da1",
                    "convenioId":"conv_bradesco_01",
                    "valor":248.90,
                    "dataDesconto":"2027-01-10",
                    "status":"ABERTA"
                  },
                  {
                    "parcelaId":"95ce91c7-b34d-46c8-9f4b-5ed1bab2c12f",
                    "convenioId":"conv_bradesco_01",
                    "valor":248.90,
                    "dataDesconto":"2027-02-10",
                    "status":"LIQUIDADA"
                  },
                  {
                    "parcelaId":"a222f277-a6ca-49a6-b783-a753a9b458a8",
                    "convenioId":"conv_bradesco_01",
                    "valor":248.90,
                    "dataDesconto":"2027-03-10",
                    "status":"ATRASADA"
                  }
                ]}
                """;
        byte[] responseBytes = responseBody.getBytes(StandardCharsets.UTF_8);
        RestClient.Builder restClientBuilder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(restClientBuilder).build();
        Beneficiario beneficiary = new Beneficiario(beneficiaryId, "Teste");
        beneficiary.setConvenioId("conv_bradesco_01");
        beneficiary.setAutorizacaoId(UUID.randomUUID());
        BeneficiarioRepository repository = mock(BeneficiarioRepository.class);
        when(repository.findById(beneficiaryId)).thenReturn(Optional.of(beneficiary));
        AuthorizationService authorizationService = mock(AuthorizationService.class);

        server.expect(requestTo(baseUrl + "/agenda"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().json("""
                        {"beneficiarioId":"%s","convenioId":"conv_bradesco_01"}
                        """.formatted(beneficiaryId)))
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
                            signResponse(200, "/agenda", timestamp, messageId, responseBytes)
                    );
                    return response;
                });

        AgendaService service = new AgendaService(
                new AuthorizationMockClient(
                        restClientBuilder,
                        new ObjectMapper(),
                        new HmacMessageSigner(SECRET),
                        baseUrl
                ),
                repository,
                authorizationService
        );

        List<AgendaParcelaResponse> result = service.getAgenda(beneficiaryId);

        assertEquals(3, result.size());
        assertEquals(
                LocalDate.parse("2027-01-10"),
                result.getFirst().dataDesconto()
        );
        assertEquals(StatusParcela.ABERTA, result.getFirst().status());
        assertEquals(StatusParcela.LIQUIDADA, result.get(1).status());
        assertEquals(StatusParcela.ATRASADA, result.getLast().status());
        server.verify();
    }

    @Test
    void rejectsBeneficiaryWithoutAnAssociatedAgreement() {
        UUID beneficiaryId = UUID.randomUUID();
        BeneficiarioRepository repository = mock(BeneficiarioRepository.class);
        when(repository.findById(beneficiaryId))
                .thenReturn(Optional.of(new Beneficiario(beneficiaryId, "Teste")));
        AgendaService service = new AgendaService(
                new AuthorizationMockClient(
                        RestClient.builder(),
                        new ObjectMapper(),
                        new HmacMessageSigner(SECRET),
                        "http://mock-autorizacoes.test"
                ),
                repository,
                mock(AuthorizationService.class)
        );

        assertThrows(ResourceConflictException.class, () -> service.getAgenda(beneficiaryId));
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
