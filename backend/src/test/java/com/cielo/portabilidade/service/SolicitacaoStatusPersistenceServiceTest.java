package com.cielo.portabilidade.service;

import com.cielo.portabilidade.api.dto.AgendaParcelaResponse;
import com.cielo.portabilidade.entity.Beneficiario;
import com.cielo.portabilidade.entity.Contrato;
import com.cielo.portabilidade.entity.Parcela;
import com.cielo.portabilidade.entity.SolicitacaoPortabilidade;
import com.cielo.portabilidade.entity.StatusParcela;
import com.cielo.portabilidade.entity.StatusSolicitacaoPortabilidade;
import com.cielo.portabilidade.repository.ContratoRepository;
import com.cielo.portabilidade.repository.ParcelaRepository;
import com.cielo.portabilidade.repository.SolicitacaoPortabilidadeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.StreamSupport;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.mock;

class SolicitacaoStatusPersistenceServiceTest {

    private static final UUID SOLICITACAO_ID =
            UUID.fromString("7b6fc28e-313a-45d7-b67a-38f5bfc9df04");
    private static final UUID BENEFICIARIO_ID =
            UUID.fromString("48f89b17-e670-4db4-b0cc-a0e16f18cc74");
    private static final String CONVENIO_ID = "conv_bradesco_01";

    private final SolicitacaoPortabilidadeRepository solicitacaoRepository =
            mock(SolicitacaoPortabilidadeRepository.class);
    private final ContratoRepository contratoRepository = mock(ContratoRepository.class);
    private final ParcelaRepository parcelaRepository = mock(ParcelaRepository.class);
    private final SolicitacaoPortabilidade solicitacao = new SolicitacaoPortabilidade(
            "PRT-123",
            new Beneficiario(BENEFICIARIO_ID, "Teste"),
            CONVENIO_ID,
            StatusSolicitacaoPortabilidade.PENDENTE
    );
    private final SolicitacaoStatusPersistenceService persistenceService =
            new SolicitacaoStatusPersistenceService(
                    solicitacaoRepository,
                    contratoRepository,
                    parcelaRepository
            );

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(solicitacao, "id", SOLICITACAO_ID);
        when(solicitacaoRepository.findByIdForUpdate(SOLICITACAO_ID))
                .thenReturn(Optional.of(solicitacao));
        when(contratoRepository.saveAndFlush(any(Contrato.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void createsContractAndPersistsScheduleForStillPendingSolicitation() {
        List<AgendaParcelaResponse> agenda = List.of(
                new AgendaParcelaResponse(
                        UUID.fromString("f4915038-4a63-4a6e-9ef7-04bd4a8f3da1"),
                        CONVENIO_ID,
                        new BigDecimal("125.50"),
                        LocalDate.parse("2027-01-10"),
                        StatusParcela.ABERTA
                ),
                new AgendaParcelaResponse(
                        UUID.fromString("95ce91c7-b34d-46c8-9f4b-5ed1bab2c12f"),
                        CONVENIO_ID,
                        new BigDecimal("125.50"),
                        LocalDate.parse("2027-02-10"),
                        StatusParcela.LIQUIDADA
                )
        );

        persistenceService.aplicarResultado(
                SOLICITACAO_ID,
                StatusSolicitacaoPortabilidade.CONFIRMADA,
                null,
                agenda
        );

        assertEquals(StatusSolicitacaoPortabilidade.CONFIRMADA, solicitacao.getStatus());
        assertEquals(CONVENIO_ID, solicitacao.getContrato().getConvenioId());
        verify(solicitacaoRepository).findByIdForUpdate(SOLICITACAO_ID);
        verify(parcelaRepository).saveAll(argThat(
                parcelas -> StreamSupport.stream(parcelas.spliterator(), false).count() == 2
        ));
    }

    @Test
    void doesNotPersistStaleResultWhenSolicitationIsNoLongerPending() {
        solicitacao.setStatus(StatusSolicitacaoPortabilidade.REJEITADA);

        persistenceService.aplicarResultado(
                SOLICITACAO_ID,
                StatusSolicitacaoPortabilidade.CONFIRMADA,
                null,
                List.of()
        );

        assertEquals(StatusSolicitacaoPortabilidade.REJEITADA, solicitacao.getStatus());
        verify(contratoRepository, never()).saveAndFlush(any());
        verify(parcelaRepository, never()).saveAll(any());
    }

    @Test
    void recordsRejectionWithoutCreatingContract() {
        persistenceService.aplicarResultado(
                SOLICITACAO_ID,
                StatusSolicitacaoPortabilidade.REJEITADA,
                "Pendência de documentos",
                List.of()
        );

        assertEquals(StatusSolicitacaoPortabilidade.REJEITADA, solicitacao.getStatus());
        assertEquals("Pendência de documentos", solicitacao.getMotivoRejeicao());
        verify(contratoRepository, never()).saveAndFlush(any());
        verify(parcelaRepository, never()).saveAll(any());
    }
}
