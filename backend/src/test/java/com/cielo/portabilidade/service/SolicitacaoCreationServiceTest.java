package com.cielo.portabilidade.service;

import com.cielo.portabilidade.api.dto.AuthorizationSearchRequest;
import com.cielo.portabilidade.api.dto.SolicitacaoCreateRequest;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SolicitacaoCreationServiceTest {

    private static final UUID BENEFICIARIO_ID =
            UUID.fromString("48f89b17-e670-4db4-b0cc-a0e16f18cc74");
    private static final UUID CONVENIO_ID =
            UUID.fromString("aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa");
    private static final SolicitacaoCreateRequest REQUEST =
            new SolicitacaoCreateRequest(BENEFICIARIO_ID, CONVENIO_ID);

    private final AuthorizationService authorizationService = mock(AuthorizationService.class);
    private final SolicitacaoCreationPersistenceService persistenceService =
            mock(SolicitacaoCreationPersistenceService.class);
    private final SolicitacaoCreationService service = new SolicitacaoCreationService(
            authorizationService,
            persistenceService
    );

    @Test
    void checksAuthorizationBeforeCreatingSolicitation() {
        String protocol = "c65fcf04-8b78-4e15-8a61-801db924eab2";
        when(persistenceService.create(REQUEST)).thenReturn(protocol);

        assertEquals(protocol, service.create(REQUEST));

        verify(authorizationService).search(new AuthorizationSearchRequest(
                BENEFICIARIO_ID.toString(),
                CONVENIO_ID.toString()
        ));
        verify(persistenceService).create(REQUEST);
    }

    @Test
    void doesNotCreateSolicitationWhenAuthorizationDoesNotExist() {
        when(authorizationService.search(new AuthorizationSearchRequest(
                BENEFICIARIO_ID.toString(),
                CONVENIO_ID.toString()
        ))).thenThrow(new ResourceNotFoundException("Nenhuma autorizacao encontrada."));

        assertThrows(ResourceNotFoundException.class, () -> service.create(REQUEST));

        verify(persistenceService, never()).create(REQUEST);
    }
}
