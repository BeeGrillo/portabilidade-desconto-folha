package com.cielo.portabilidade.service;

import com.cielo.portabilidade.api.dto.AgendaParcelaResponse;
import com.cielo.portabilidade.api.dto.SolicitacaoStatusLookupRequest;
import com.cielo.portabilidade.entity.Contrato;
import com.cielo.portabilidade.entity.Parcela;
import com.cielo.portabilidade.entity.SolicitacaoPortabilidade;
import com.cielo.portabilidade.entity.StatusSolicitacaoPortabilidade;
import com.cielo.portabilidade.repository.ContratoRepository;
import com.cielo.portabilidade.repository.ParcelaRepository;
import com.cielo.portabilidade.repository.SolicitacaoPortabilidadeRepository;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class SolicitacaoStatusProcessor {

    private static final String STATUS_PATH = "/solicitacoes/status";
    private static final Set<String> MOTIVOS_REJEICAO = Set.of(
            "Pendências com o convênio atual",
            "Pendência de documentos"
    );

    private final SolicitacaoPortabilidadeRepository solicitacaoRepository;
    private final ContratoRepository contratoRepository;
    private final ParcelaRepository parcelaRepository;
    private final AuthorizationMockClient mockClient;
    private final AgendaService agendaService;

    public SolicitacaoStatusProcessor(
            SolicitacaoPortabilidadeRepository solicitacaoRepository,
            ContratoRepository contratoRepository,
            ParcelaRepository parcelaRepository,
            AuthorizationMockClient mockClient,
            AgendaService agendaService
    ) {
        this.solicitacaoRepository = solicitacaoRepository;
        this.contratoRepository = contratoRepository;
        this.parcelaRepository = parcelaRepository;
        this.mockClient = mockClient;
        this.agendaService = agendaService;
    }

    @Transactional
    public void processar(UUID solicitacaoId) {
        SolicitacaoPortabilidade solicitacao = solicitacaoRepository.findById(solicitacaoId)
                .orElse(null);
        if (
                solicitacao == null
                || solicitacao.getStatus() != StatusSolicitacaoPortabilidade.PENDENTE
        ) {
            return;
        }

        JsonNode payload = mockClient.postSignedJson(
                STATUS_PATH,
                new SolicitacaoStatusLookupRequest(
                        solicitacao.getId(),
                        solicitacao.getDataSolicitacao()
                ),
                200
        ).payload();

        StatusSolicitacaoPortabilidade status = parseStatus(payload, solicitacaoId);
        String motivoRejeicao = parseMotivo(payload, status);
        if (status == StatusSolicitacaoPortabilidade.PENDENTE) {
            return;
        }

        if (status == StatusSolicitacaoPortabilidade.REJEITADA) {
            solicitacao.setMotivoRejeicao(motivoRejeicao);
            solicitacao.setStatus(status);
            return;
        }

        Contrato contrato = contratoRepository.saveAndFlush(new Contrato(
                solicitacao.getConvenioId(),
                solicitacao.getBeneficiario(),
                null
        ));
        List<AgendaParcelaResponse> agenda = agendaService.getAgenda(
                solicitacao.getBeneficiario().getId().toString(),
                solicitacao.getConvenioId()
        );
        List<Parcela> parcelas = agenda.stream()
                .map(parcela -> new Parcela(
                        contrato,
                        parcela.parcelaId(),
                        parcela.valor(),
                        parcela.dataDesconto(),
                        parcela.status()
                ))
                .toList();
        parcelaRepository.saveAll(parcelas);
        solicitacao.setContrato(contrato);
        solicitacao.setMotivoRejeicao(null);
        solicitacao.setStatus(status);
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
