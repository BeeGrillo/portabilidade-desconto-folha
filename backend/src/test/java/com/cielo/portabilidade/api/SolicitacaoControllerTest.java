package com.cielo.portabilidade.api;

import com.cielo.portabilidade.api.dto.SolicitacaoCreateRequest;
import com.cielo.portabilidade.api.dto.SolicitacaoResponse;
import com.cielo.portabilidade.entity.StatusSolicitacaoPortabilidade;
import com.cielo.portabilidade.service.SolicitacaoCreationService;
import com.cielo.portabilidade.service.SolicitacaoQueryService;
import com.cielo.portabilidade.service.ResourceNotFoundException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(SolicitacaoController.class)
class SolicitacaoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private SolicitacaoQueryService solicitacaoQueryService;

    @MockitoBean
    private SolicitacaoCreationService solicitacaoCreationService;

    @Test
    void createsSolicitationAndReturnsOnlyItsProtocol() throws Exception {
        UUID beneficiarioId = UUID.fromString("48f89b17-e670-4db4-b0cc-a0e16f18cc74");
        UUID convenioId = UUID.fromString("aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa");
        String protocolo = "c65fcf04-8b78-4e15-8a61-801db924eab2";
        when(solicitacaoCreationService.create(any(SolicitacaoCreateRequest.class)))
                .thenReturn(protocolo);

        mockMvc.perform(post("/api/solicitacoes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"beneficiarioId":"%s","convenioId":"%s"}
                                """.formatted(beneficiarioId, convenioId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.protocolo").value(protocolo))
                .andExpect(jsonPath("$.solicitacaoId").doesNotExist())
                .andExpect(jsonPath("$.status").doesNotExist());

        verify(solicitacaoCreationService).create(
                new SolicitacaoCreateRequest(beneficiarioId, convenioId)
        );
    }

    @Test
    void rejectsSolicitationRequestWithInvalidAgreementId() throws Exception {
        mockMvc.perform(post("/api/solicitacoes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"beneficiarioId":"48f89b17-e670-4db4-b0cc-a0e16f18cc74",
                                 "convenioId":"not-a-uuid"}
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void returnsRecentSolicitationsWithBackendFieldTypes() throws Exception {
        when(solicitacaoQueryService.getSolicitacoesRecentes()).thenReturn(List.of(
                new SolicitacaoResponse(
                        "PRT-123",
                        UUID.fromString("48f89b17-e670-4db4-b0cc-a0e16f18cc74"),
                        "Teste",
                        UUID.fromString("aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa"),
                        Instant.parse("2026-12-10T12:00:00Z"),
                        Instant.parse("2026-12-15T12:00:00Z"),
                        StatusSolicitacaoPortabilidade.CONFIRMADA,
                        null
                )
        ));

        mockMvc.perform(get("/api/solicitacoes/recentes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].protocolo").value("PRT-123"))
                .andExpect(jsonPath("$[0].beneficiarioId")
                        .value("48f89b17-e670-4db4-b0cc-a0e16f18cc74"))
                .andExpect(jsonPath("$[0].nomeBeneficiario").value("Teste"))
                .andExpect(jsonPath("$[0].convenioId")
                        .value("aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa"))
                .andExpect(jsonPath("$[0].dataSolicitacao").value("2026-12-10T12:00:00Z"))
                .andExpect(jsonPath("$[0].dataAtualizacao").value("2026-12-15T12:00:00Z"))
                .andExpect(jsonPath("$[0].status").value("CONFIRMADA"));
    }

    @Test
    void returnsEmptyListWhenThereAreNoSolicitations() throws Exception {
        when(solicitacaoQueryService.getSolicitacoesRecentes()).thenReturn(List.of());

        mockMvc.perform(get("/api/solicitacoes/recentes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void looksUpSolicitationByProtocol() throws Exception {
        when(solicitacaoQueryService.getSolicitacaoPorProtocolo("PRT-123"))
                .thenReturn(new SolicitacaoResponse(
                        "PRT-123",
                        UUID.fromString("48f89b17-e670-4db4-b0cc-a0e16f18cc74"),
                        "Teste",
                        UUID.fromString("aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa"),
                        Instant.parse("2026-12-10T12:00:00Z"),
                        Instant.parse("2026-12-15T12:00:00Z"),
                        StatusSolicitacaoPortabilidade.REJEITADA,
                        "Pendência de documentos"
                ));

        mockMvc.perform(get("/api/solicitacoes/PRT-123"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.protocolo").value("PRT-123"))
                .andExpect(jsonPath("$.beneficiarioId")
                        .value("48f89b17-e670-4db4-b0cc-a0e16f18cc74"))
                .andExpect(jsonPath("$.nomeBeneficiario").value("Teste"))
                .andExpect(jsonPath("$.convenioId")
                        .value("aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa"))
                .andExpect(jsonPath("$.status").value("REJEITADA"))
                .andExpect(jsonPath("$.motivoRejeicao").value("Pendência de documentos"));
    }

    @Test
    void returnsNotFoundWhenProtocolDoesNotExist() throws Exception {
        when(solicitacaoQueryService.getSolicitacaoPorProtocolo("missing"))
                .thenThrow(new ResourceNotFoundException("Solicitacao nao encontrada."));

        mockMvc.perform(get("/api/solicitacoes/missing"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.erro").value("Solicitacao nao encontrada."));
    }
}
