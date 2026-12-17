package com.cielo.portabilidade.service;

import com.cielo.portabilidade.api.dto.AuthorizationSearchRequest;
import com.cielo.portabilidade.api.dto.SolicitacaoCreateRequest;
import org.springframework.stereotype.Service;

@Service
public class SolicitacaoCreationService {

    private final AuthorizationService authorizationService;
    private final SolicitacaoCreationPersistenceService persistenceService;

    public SolicitacaoCreationService(
            AuthorizationService authorizationService,
            SolicitacaoCreationPersistenceService persistenceService
    ) {
        this.authorizationService = authorizationService;
        this.persistenceService = persistenceService;
    }

    public String create(SolicitacaoCreateRequest request) {
        authorizationService.search(new AuthorizationSearchRequest(
                request.beneficiarioId().toString(),
                request.convenioId().toString()
        ));
        return persistenceService.create(request);
    }
}
