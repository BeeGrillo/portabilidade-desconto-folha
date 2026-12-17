package com.cielo.portabilidade.service;

import com.cielo.portabilidade.api.dto.SolicitacaoCreateRequest;
import com.cielo.portabilidade.entity.Beneficiario;
import com.cielo.portabilidade.entity.SolicitacaoPortabilidade;
import com.cielo.portabilidade.entity.StatusSolicitacaoPortabilidade;
import com.cielo.portabilidade.repository.BeneficiarioRepository;
import com.cielo.portabilidade.repository.SolicitacaoPortabilidadeRepository;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SolicitacaoCreationPersistenceServiceTest {

    @Test
    void createsPendingSolicitationWithUuidProtocol() {
        UUID beneficiarioId = UUID.fromString("48f89b17-e670-4db4-b0cc-a0e16f18cc74");
        UUID convenioId = UUID.fromString("aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa");
        Beneficiario beneficiario = new Beneficiario(beneficiarioId, "Teste");
        BeneficiarioRepository beneficiarioRepository = mock(BeneficiarioRepository.class);
        SolicitacaoPortabilidadeRepository solicitacaoRepository =
                mock(SolicitacaoPortabilidadeRepository.class);
        when(beneficiarioRepository.findById(beneficiarioId))
                .thenReturn(Optional.of(beneficiario));
        when(solicitacaoRepository.save(any(SolicitacaoPortabilidade.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        SolicitacaoCreationPersistenceService service =
                new SolicitacaoCreationPersistenceService(
                        beneficiarioRepository,
                        solicitacaoRepository
                );

        String protocol = service.create(new SolicitacaoCreateRequest(beneficiarioId, convenioId));

        assertDoesNotThrow(() -> UUID.fromString(protocol));
        var saved = org.mockito.ArgumentCaptor.forClass(SolicitacaoPortabilidade.class);
        verify(solicitacaoRepository).save(saved.capture());
        assertEquals(protocol, saved.getValue().getProtocolo());
        assertEquals(StatusSolicitacaoPortabilidade.PENDENTE, saved.getValue().getStatus());
        assertEquals(beneficiario, saved.getValue().getBeneficiario());
        assertEquals(convenioId.toString(), saved.getValue().getConvenioId());
    }
}
