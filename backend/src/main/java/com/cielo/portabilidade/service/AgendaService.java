package com.cielo.portabilidade.service;

import com.cielo.portabilidade.api.dto.AgendaLookupRequest;
import com.cielo.portabilidade.api.dto.AgendaParcelaResponse;
import com.cielo.portabilidade.api.dto.AuthorizationSearchRequest;
import com.cielo.portabilidade.entity.Beneficiario;
import com.cielo.portabilidade.entity.StatusParcela;
import com.cielo.portabilidade.repository.BeneficiarioRepository;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class AgendaService {

    private static final String AGENDA_PATH = "/agenda";

    private final AuthorizationMockClient mockClient;
    private final BeneficiarioRepository beneficiarioRepository;
    private final AuthorizationService authorizationService;

    public AgendaService(
            AuthorizationMockClient mockClient,
            BeneficiarioRepository beneficiarioRepository,
            AuthorizationService authorizationService
    ) {
        this.mockClient = mockClient;
        this.beneficiarioRepository = beneficiarioRepository;
        this.authorizationService = authorizationService;
    }

    public List<AgendaParcelaResponse> getAgenda(UUID beneficiarioId) {
        Beneficiario beneficiario = beneficiarioRepository.findById(beneficiarioId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Beneficiario nao encontrado."
                ));
        String convenioId = beneficiario.getConvenioId();
        if (convenioId == null || convenioId.isBlank()) {
            throw new ResourceConflictException(
                    "O beneficiario nao possui convenio associado."
            );
        }
        if (beneficiario.getAutorizacaoId() == null) {
            authorizationService.search(new AuthorizationSearchRequest(
                    beneficiarioId.toString(),
                    convenioId
            ));
        }

        return getAgenda(beneficiarioId.toString(), convenioId);
    }

    public List<AgendaParcelaResponse> getAgenda(String beneficiarioId, String convenioId) {
        AuthorizationMockClient.SignedJsonResponse response = mockClient.postSignedJson(
                AGENDA_PATH,
                new AgendaLookupRequest(beneficiarioId, convenioId),
                200
        );

        JsonNode installments = response.payload().path("parcelas");
        if (!installments.isArray() || installments.isEmpty()) {
            throw new AuthorizationServiceException(
                    "O sistema de autorizacoes retornou uma agenda vazia ou invalida."
            );
        }

        List<AgendaParcelaResponse> result = parseInstallments(installments, convenioId);
        if (result.stream().noneMatch(parcela -> parcela.status() == StatusParcela.ABERTA)) {
            throw new AuthorizationServiceException(
                    "A agenda retornada nao possui parcelas abertas."
            );
        }
        return result;
    }

    private List<AgendaParcelaResponse> parseInstallments(JsonNode installments, String convenioId) {
        List<AgendaParcelaResponse> result = new ArrayList<>(installments.size());
        for (JsonNode installment : installments) {
            try {
                UUID parcelaId = UUID.fromString(requiredText(installment, "parcelaId"));
                String returnedConvenioId = requiredText(installment, "convenioId");
                JsonNode valueNode = installment.get("valor");
                if (valueNode == null || !valueNode.isNumber()) {
                    throw new IllegalArgumentException("valor invalido");
                }
                BigDecimal value = valueNode.decimalValue();
                if (value.signum() < 0) {
                    throw new IllegalArgumentException("valor negativo");
                }
                LocalDate discountDate = LocalDate.parse(requiredText(installment, "dataDesconto"));
                StatusParcela status = StatusParcela.valueOf(requiredText(installment, "status"));
                if (!convenioId.equals(returnedConvenioId)) {
                    throw new IllegalArgumentException("convenio divergente");
                }

                result.add(new AgendaParcelaResponse(
                        parcelaId,
                        returnedConvenioId,
                        value,
                        discountDate,
                        status
                ));
            } catch (IllegalArgumentException | DateTimeParseException exception) {
                throw new AuthorizationServiceException(
                        "O sistema de autorizacoes retornou uma parcela invalida.",
                        exception
                );
            }
        }
        return List.copyOf(result);
    }

    private String requiredText(JsonNode node, String fieldName) {
        JsonNode value = node.get(fieldName);
        if (value == null || !value.isTextual() || value.textValue().isBlank()) {
            throw new IllegalArgumentException(fieldName + " ausente ou invalido");
        }
        return value.textValue();
    }
}
