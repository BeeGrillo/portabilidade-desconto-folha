package com.cielo.portabilidade.service;

import com.cielo.portabilidade.api.dto.ContaRecebimentoRequest;
import com.cielo.portabilidade.api.dto.AgendaParcelaResponse;
import com.cielo.portabilidade.api.dto.OperacaoPortabilidadeCreateRequest;
import com.cielo.portabilidade.entity.Beneficiario;
import com.cielo.portabilidade.entity.StatusParcela;
import com.cielo.portabilidade.repository.BeneficiarioRepository;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class OperacaoPortabilidadeServiceTest {

    private static final UUID BENEFICIARIO_ID =
            UUID.fromString("48f89b17-e670-4db4-b0cc-a0e16f18cc74");
    private static final UUID PARCELA_ID =
            UUID.fromString("f4915038-4a63-4a6e-9ef7-04bd4a8f3da1");

    private final BeneficiarioRepository beneficiarioRepository =
            mock(BeneficiarioRepository.class);
    private final AgendaService agendaService = mock(AgendaService.class);
    private final OperacaoPortabilidadePersistenceService persistenceService =
            mock(OperacaoPortabilidadePersistenceService.class);
    private final OperacaoPortabilidadeService service = new OperacaoPortabilidadeService(
            beneficiarioRepository,
            agendaService,
            persistenceService
    );

    @Test
    void validatesAuthorizationAgendaBeforePersistingOperation() {
        OperacaoPortabilidadeCreateRequest request = request(List.of(PARCELA_ID));
        Beneficiario beneficiario = beneficiary();
        when(beneficiarioRepository.findById(BENEFICIARIO_ID))
                .thenReturn(Optional.of(beneficiario));
        when(agendaService.getAgenda(BENEFICIARIO_ID)).thenReturn(List.of(
                new AgendaParcelaResponse(
                        PARCELA_ID,
                        "convenio-teste",
                        new BigDecimal("100.00"),
                        LocalDate.parse("2027-01-10"),
                        StatusParcela.ABERTA
                )
        ));
        when(persistenceService.registrar(request, "convenio-teste")).thenReturn("protocol");

        assertEquals("protocol", service.registrar(request));

        verify(agendaService).getAgenda(BENEFICIARIO_ID);
        verify(persistenceService).registrar(request, "convenio-teste");
    }

    @Test
    void rejectsParcelNotPresentInBeneficiaryAgenda() {
        OperacaoPortabilidadeCreateRequest request = request(List.of(PARCELA_ID));
        when(beneficiarioRepository.findById(BENEFICIARIO_ID))
                .thenReturn(Optional.of(beneficiary()));
        when(agendaService.getAgenda(BENEFICIARIO_ID)).thenReturn(List.of());

        assertThrows(InvalidOperationRequestException.class, () -> service.registrar(request));

        verify(persistenceService, never()).registrar(request, "convenio-teste");
    }

    @Test
    void rejectsDuplicateParcelIdentifiers() {
        OperacaoPortabilidadeCreateRequest request = request(List.of(PARCELA_ID, PARCELA_ID));

        assertThrows(InvalidOperationRequestException.class, () -> service.registrar(request));

        verify(beneficiarioRepository, never()).findById(BENEFICIARIO_ID);
        verify(agendaService, never()).getAgenda(BENEFICIARIO_ID);
    }

    private static Beneficiario beneficiary() {
        Beneficiario beneficiary = new Beneficiario(BENEFICIARIO_ID, "Teste");
        beneficiary.setConvenioId("convenio-teste");
        return beneficiary;
    }

    private static OperacaoPortabilidadeCreateRequest request(List<UUID> parcelas) {
        return new OperacaoPortabilidadeCreateRequest(
                BENEFICIARIO_ID,
                parcelas,
                "Credor Cessionario",
                new ContaRecebimentoRequest("001", "1234", "56789"),
                "assinatura-digital-opaca"
        );
    }
}
