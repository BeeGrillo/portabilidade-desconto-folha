package com.cielo.portabilidade.service;

import com.cielo.portabilidade.api.dto.AuthorizationSearchRequest;
import com.cielo.portabilidade.api.dto.PortabilityAuthorizationRequest;
import com.cielo.portabilidade.entity.Beneficiario;
import com.cielo.portabilidade.repository.BeneficiarioRepository;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.UUID;

@Service
public class AuthorizationService {

    private static final String SEARCH_PATH = "/autorizacoes";
    private static final String PORTABILITY_PATH = "/portabilidades";

    private final AuthorizationMockClient mockClient;
    private final BeneficiarioRepository beneficiarioRepository;

    public AuthorizationService(
            AuthorizationMockClient mockClient,
            BeneficiarioRepository beneficiarioRepository
    ) {
        this.mockClient = mockClient;
        this.beneficiarioRepository = beneficiarioRepository;
    }

    public byte[] search(AuthorizationSearchRequest request) {
        AuthorizationMockClient.SignedJsonResponse response = mockClient.postSignedJson(
                SEARCH_PATH,
                request,
                200
        );

        JsonNode authorizations = response.payload().path("autorizacoes");
        if (!authorizations.isArray()) {
            throw new AuthorizationServiceException(
                    "A resposta do sistema de autorizacoes nao possui o formato esperado."
            );
        }
        if (authorizations.isEmpty()) {
            throw new ResourceNotFoundException("Nenhuma autorizacao encontrada.");
        }

        return response.body();
    }

    public UUID createPortabilityAuthorization(PortabilityAuthorizationRequest request) {
        Beneficiario beneficiario = beneficiarioRepository.findById(request.beneficiarioId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Beneficiario nao encontrado."
                ));
        if (
                beneficiario.getConvenioId() != null
                && !beneficiario.getConvenioId().equals(request.convenioId())
        ) {
            throw new ResourceConflictException(
                    "O beneficiario ja possui outro convenio associado."
            );
        }

        AuthorizationMockClient.SignedJsonResponse response = mockClient.postSignedJson(
                PORTABILITY_PATH,
                request,
                201
        );

        JsonNode authorizationIdNode = response.payload().get("autorizacaoId");
        if (authorizationIdNode == null || !authorizationIdNode.isTextual()) {
            throw new AuthorizationServiceException(
                    "O sistema de autorizacoes retornou um identificador invalido."
            );
        }

        UUID authorizationId;
        try {
            authorizationId = UUID.fromString(authorizationIdNode.textValue());
        } catch (IllegalArgumentException exception) {
            throw new AuthorizationServiceException(
                    "O sistema de autorizacoes retornou um identificador invalido.",
                    exception
            );
        }

        beneficiario.setConvenioId(request.convenioId());
        beneficiario.setAutorizacaoId(authorizationId);
        beneficiario.setDataAutorizacao(Instant.now());
        beneficiarioRepository.save(beneficiario);
        return authorizationId;
    }
}
