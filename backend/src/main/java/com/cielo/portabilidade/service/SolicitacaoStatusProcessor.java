package com.cielo.portabilidade.service;

import com.cielo.portabilidade.api.dto.AgendaParcelaResponse;
import com.cielo.portabilidade.api.dto.SolicitacaoStatusLookupRequest;
import com.cielo.portabilidade.entity.StatusSolicitacaoPortabilidade;
import com.cielo.portabilidade.repository.SolicitacaoPortabilidadeRepository;
import com.cielo.portabilidade.repository.SolicitacaoStatusSnapshot;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class SolicitacaoStatusProcessor {

    private static final String STATUS_PATH = "/solicitacoes/status";
    private static final Set<String> MOTIVOS_REJEICAO = Set.of(
            "Pendências com o convênio atual",
            "Pendência de documentos"
    );

    private final SolicitacaoPortabilidadeRepository solicitacaoRepository;
    private final AuthorizationMockClient mockClient;
    private final AgendaService agendaService;
    private final SolicitacaoStatusPersistenceService persistenceService;

    public SolicitacaoStatusProcessor(
            SolicitacaoPortabilidadeRepository solicitacaoRepository,
            AuthorizationMockClient mockClient,
            AgendaService agendaService,
            SolicitacaoStatusPersistenceService persistenceService
    ) {
        this.solicitacaoRepository = solicitacaoRepository;
        this.mockClient = mockClient;
        this.agendaService = agendaService;
        this.persistenceService = persistenceService;
    }

    public void processar(UUID solicitacaoId) {
        SolicitacaoStatusSnapshot snapshot = solicitacaoRepository
                .findPendingStatusSnapshotById(
                        solicitacaoId,
                        StatusSolicitacaoPortabilidade.PENDENTE
                )
                .orElse(null);
        if (snapshot == null) {
            return;
        }

        JsonNode payload = mockClient.postSignedJson(
                STATUS_PATH,
                new SolicitacaoStatusLookupRequest(
                        snapshot.solicitacaoId(),
                        snapshot.dataSolicitacao()
                ),
                200
        ).payload();

        StatusSolicitacaoPortabilidade status = parseStatus(payload, solicitacaoId);
        String motivoRejeicao = parseMotivo(payload, status);
        if (status == StatusSolicitacaoPortabilidade.PENDENTE) {
            return;
        }

        List<AgendaParcelaResponse> agenda = List.of();
        if (status == StatusSolicitacaoPortabilidade.CONFIRMADA) {
            agenda = agendaService.getAgenda(
                        snapshot.beneficiarioId().toString(),
                        snapshot.convenioId()
                );
            List<UUID> selectedParcelaIds =
                    solicitacaoRepository.findSelectedParcelaIdsBySolicitacaoId(solicitacaoId);
            if (!selectedParcelaIds.isEmpty()) {
                Set<UUID> agendaParcelaIds = agenda.stream()
                        .map(AgendaParcelaResponse::parcelaId)
                        .collect(Collectors.toSet());
                if (!agendaParcelaIds.containsAll(selectedParcelaIds)) {
                    throw new AuthorizationServiceException(
                            "A agenda retornada nao contem todas as parcelas da operacao."
                    );
                }
                Set<UUID> selectedIds = Set.copyOf(selectedParcelaIds);
                agenda = agenda.stream()
                        .filter(parcela -> selectedIds.contains(parcela.parcelaId()))
                        .toList();
            }
        }
        persistenceService.aplicarResultado(
                solicitacaoId,
                status,
                motivoRejeicao,
                agenda
        );
    }

    private StatusSolicitacaoPortabilidade parseStatus(JsonNode payload, UUID expectedId) {
        try {
            UUID returnedId = UUID.fromString(requiredText(payload, "solicitacaoId"));
            if (!expectedId.equals(returnedId)) {
                throw new IllegalArgumentException("solicitacaoId divergente");
            }
            return StatusSolicitacaoPortabilidade.valueOf(requiredText(payload, "status"));
        } catch (IllegalArgumentException exception) {
            throw invalidResponse(exception);
        }
    }

    private String parseMotivo(JsonNode payload, StatusSolicitacaoPortabilidade status) {
        JsonNode motivoNode = payload.get("motivoRejeicao");
        if (status != StatusSolicitacaoPortabilidade.REJEITADA) {
            if (motivoNode != null && !motivoNode.isNull()) {
                throw invalidResponse(new IllegalArgumentException("motivo inesperado"));
            }
            return null;
        }
        if (motivoNode == null || !motivoNode.isTextual()) {
            throw invalidResponse(new IllegalArgumentException("motivo ausente"));
        }

        String motivo = motivoNode.textValue();
        if (!MOTIVOS_REJEICAO.contains(motivo)) {
            throw invalidResponse(new IllegalArgumentException("motivo invalido"));
        }
        return motivo;
    }

    private String requiredText(JsonNode node, String fieldName) {
        JsonNode value = node.get(fieldName);
        if (value == null || !value.isTextual() || value.textValue().isBlank()) {
            throw new IllegalArgumentException(fieldName + " ausente ou invalido");
        }
        return value.textValue();
    }

    private AuthorizationServiceException invalidResponse(Exception cause) {
        return new AuthorizationServiceException(
                "O sistema de autorizacoes retornou o status de solicitacao em formato invalido.",
                cause
        );
    }
}
