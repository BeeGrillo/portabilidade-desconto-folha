package com.cielo.portabilidade.service;

import com.cielo.portabilidade.api.dto.SolicitacaoResponse;
import com.cielo.portabilidade.entity.SolicitacaoPortabilidade;
import com.cielo.portabilidade.repository.SolicitacaoPortabilidadeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class SolicitacaoQueryService {

    private final SolicitacaoPortabilidadeRepository solicitacaoRepository;

    public SolicitacaoQueryService(SolicitacaoPortabilidadeRepository solicitacaoRepository) {
        this.solicitacaoRepository = solicitacaoRepository;
    }

    @Transactional(readOnly = true)
    public List<SolicitacaoResponse> getSolicitacoesRecentes() {
        return solicitacaoRepository.findTop5ByOrderByDataAtualizacaoDescIdAsc().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public SolicitacaoResponse getSolicitacaoPorProtocolo(String protocolo) {
        SolicitacaoPortabilidade solicitacao = solicitacaoRepository.findByProtocolo(protocolo)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Solicitacao nao encontrada para o protocolo informado."
                ));
        return toResponse(solicitacao);
    }

    private SolicitacaoResponse toResponse(SolicitacaoPortabilidade solicitacao) {
        return new SolicitacaoResponse(
                solicitacao.getProtocolo(),
                solicitacao.getBeneficiario().getId(),
                solicitacao.getBeneficiario().getNomeBeneficiario(),
                UUID.fromString(solicitacao.getConvenioId()),
                solicitacao.getDataSolicitacao(),
                solicitacao.getDataAtualizacao(),
                solicitacao.getStatus(),
                solicitacao.getMotivoRejeicao()
        );
    }
}
