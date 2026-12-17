package com.cielo.portabilidade.service;

import com.cielo.portabilidade.api.dto.ContaRecebimentoRequest;
import com.cielo.portabilidade.api.dto.OperacaoPortabilidadeCreateRequest;
import com.cielo.portabilidade.entity.Beneficiario;
import com.cielo.portabilidade.entity.SolicitacaoPortabilidade;
import com.cielo.portabilidade.entity.StatusSolicitacaoPortabilidade;
import com.cielo.portabilidade.repository.BeneficiarioRepository;
import com.cielo.portabilidade.repository.SolicitacaoPortabilidadeRepository;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class OperacaoPortabilidadePersistenceServiceTest {

    @Test
    void persistsOperationDetailsAndSelectedInstallments() {
        UUID beneficiarioId = UUID.fromString("48f89b17-e670-4db4-b0cc-a0e16f18cc74");
        UUID parcelaId = UUID.fromString("f4915038-4a63-4a6e-9ef7-04bd4a8f3da1");
        Beneficiario beneficiario = new Beneficiario(beneficiarioId, "Teste");
        beneficiario.setConvenioId("convenio-teste");
        OperacaoPortabilidadeCreateRequest request = new OperacaoPortabilidadeCreateRequest(
                beneficiarioId,
                List.of(parcelaId),
                "Credor Cessionario",
                new ContaRecebimentoRequest("001", "1234", "56789"),
                "assinatura-digital-opaca"
        );
        BeneficiarioRepository beneficiarioRepository = mock(BeneficiarioRepository.class);
        SolicitacaoPortabilidadeRepository solicitacaoRepository =
                mock(SolicitacaoPortabilidadeRepository.class);
        when(beneficiarioRepository.findById(beneficiarioId))
                .thenReturn(Optional.of(beneficiario));
        when(solicitacaoRepository.save(any(SolicitacaoPortabilidade.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        OperacaoPortabilidadePersistenceService service =
                new OperacaoPortabilidadePersistenceService(
                        beneficiarioRepository,
                        solicitacaoRepository
                );

        String protocol = service.registrar(request, "convenio-teste");

        var saved = org.mockito.ArgumentCaptor.forClass(SolicitacaoPortabilidade.class);
        verify(solicitacaoRepository).save(saved.capture());
        assertEquals(protocol, saved.getValue().getProtocolo());
        assertEquals(StatusSolicitacaoPortabilidade.PENDENTE, saved.getValue().getStatus());
        assertEquals("convenio-teste", saved.getValue().getConvenioId());
        assertEquals(Set.of(parcelaId), saved.getValue().getParcelaIds());
        assertEquals("Credor Cessionario",
                ReflectionTestUtils.getField(saved.getValue(), "credorCessionario"));
        assertEquals("001",
                ReflectionTestUtils.getField(saved.getValue(), "contaRecebimentoBanco"));
        assertEquals("1234",
                ReflectionTestUtils.getField(saved.getValue(), "contaRecebimentoAgencia"));
        assertEquals("56789",
                ReflectionTestUtils.getField(saved.getValue(), "contaRecebimentoConta"));
        assertEquals("assinatura-digital-opaca",
                ReflectionTestUtils.getField(saved.getValue(), "assinatura"));
    }
}
