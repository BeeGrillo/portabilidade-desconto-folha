package com.cielo.portabilidade.service;

import com.cielo.portabilidade.api.dto.AgendaParcelaResponse;
import com.cielo.portabilidade.api.dto.SolicitacaoStatusLookupRequest;
import com.cielo.portabilidade.entity.Beneficiario;
import com.cielo.portabilidade.entity.Contrato;
import com.cielo.portabilidade.entity.SolicitacaoPortabilidade;
import com.cielo.portabilidade.entity.StatusParcela;
import com.cielo.portabilidade.entity.StatusSolicitacaoPortabilidade;
import com.cielo.portabilidade.repository.ContratoRepository;
import com.cielo.portabilidade.repository.ParcelaRepository;
import com.cielo.portabilidade.repository.SolicitacaoPortabilidadeRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.StreamSupport;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SolicitacaoStatusProcessorTest {

    private static final UUID SOLICITACAO_ID =
            UUID.fromString("7b6fc28e-313a-45d7-b67a-38f5bfc9df04");
    private static final UUID BENEFICIARIO_ID =
            UUID.fromString("48f89b17-e670-4db4-b0cc-a0e16f18cc74");

    private final SolicitacaoPortabilidadeRepository solicitacaoRepository =
            mock(SolicitacaoPortabilidadeRepository.class);
    private final ContratoRepository contratoRepository = mock(ContratoRepository.class);
    private final ParcelaRepository parcelaRepository = mock(ParcelaRepository.class);
    private final AuthorizationMockClient mockClient = mock(AuthorizationMockClient.class);
    private final AgendaService agendaService = mock(AgendaService.class);
    private final SolicitacaoPortabilidade solicitacao = new SolicitacaoPortabilidade(
            "PRT-123",
            new Beneficiario(BENEFICIARIO_ID, "Teste"),
            "conv_bradesco_01",
            StatusSolicitacaoPortabilidade.PENDENTE
    );
    private final SolicitacaoStatusProcessor processor = new SolicitacaoStatusProcessor(
            solicitacaoRepository,
            contratoRepository,
            parcelaRepository,
            mockClient,
            agendaService
    );

    @BeforeEach
    void setUp() throws Exception {
        ReflectionTestUtils.setField(solicitacao, "id", SOLICITACAO_ID);
        ReflectionTestUtils.setField(solicitacao, "dataSolicitacao", Instant.now());
        when(solicitacaoRepository.findById(SOLICITACAO_ID))
                .thenReturn(Optional.of(solicitacao));
    }

    @Test
    void keepsPendingSolicitationUnchanged() throws Exception {
        mockStatus("""
                {"solicitacaoId":"%s","status":"PENDENTE","motivoRejeicao":null}
                """.formatted(SOLICITACAO_ID));

        processor.processar(SOLICITACAO_ID);

        assertEquals(StatusSolicitacaoPortabilidade.PENDENTE, solicitacao.getStatus());
        verify(contratoRepository, never()).saveAndFlush(any());
        verify(parcelaRepository, never()).saveAll(any());
    }

    @Test
    void createsContractAndPersistsScheduleWhenConfirmed() throws Exception {
        mockStatus("""
                {"solicitacaoId":"%s","status":"CONFIRMADA"}
                """.formatted(SOLICITACAO_ID));
        when(contratoRepository.saveAndFlush(any(Contrato.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(agendaService.getAgenda(BENEFICIARIO_ID.toString(), "conv_bradesco_01"))
                .thenReturn(List.of(
                        new AgendaParcelaResponse(
                                UUID.randomUUID(),
                                "conv_bradesco_01",
                                new BigDecimal("125.50"),
                                LocalDate.parse("2027-01-10"),
                                StatusParcela.ABERTA
                        ),
                        new AgendaParcelaResponse(
                                UUID.randomUUID(),
                                "conv_bradesco_01",
                                new BigDecimal("125.50"),
                                LocalDate.parse("2027-02-10"),
                                StatusParcela.LIQUIDADA
                        )
                ));

        processor.processar(SOLICITACAO_ID);

        assertEquals(StatusSolicitacaoPortabilidade.CONFIRMADA, solicitacao.getStatus());
        assertEquals("conv_bradesco_01", solicitacao.getContrato().getConvenioId());
        verify(parcelaRepository).saveAll(argThat(
                parcelas -> StreamSupport.stream(parcelas.spliterator(), false).count() == 2
        ));
    }

    @Test
    void storesRejectionReasonWithoutCreatingContract() throws Exception {
        mockStatus("""
                {"solicitacaoId":"%s","status":"REJEITADA",
                 "motivoRejeicao":"Pendência de documentos"}
                """.formatted(SOLICITACAO_ID));

        processor.processar(SOLICITACAO_ID);

        assertEquals(StatusSolicitacaoPortabilidade.REJEITADA, solicitacao.getStatus());
        assertEquals("Pendência de documentos", solicitacao.getMotivoRejeicao());
        verify(contratoRepository, never()).saveAndFlush(any());
        verify(parcelaRepository, never()).saveAll(any());
    }

    private void mockStatus(String json) throws Exception {
        when(mockClient.postSignedJson(
                eq("/solicitacoes/status"),
                any(SolicitacaoStatusLookupRequest.class),
                eq(200)
        )).thenReturn(new AuthorizationMockClient.SignedJsonResponse(
                json.getBytes(java.nio.charset.StandardCharsets.UTF_8),
                new ObjectMapper().readTree(json)
        ));
    }
}
