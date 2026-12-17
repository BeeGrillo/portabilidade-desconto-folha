package com.cielo.portabilidade.service;

import com.cielo.portabilidade.api.dto.OperacaoPortabilidadeStatusResponse;
import com.cielo.portabilidade.entity.SolicitacaoPortabilidade;
import com.cielo.portabilidade.repository.SolicitacaoPortabilidadeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OperacaoPortabilidadeQueryService {

    private final SolicitacaoPortabilidadeRepository solicitacaoRepository;

    public OperacaoPortabilidadeQueryService(
            SolicitacaoPortabilidadeRepository solicitacaoRepository
    ) {
        this.solicitacaoRepository = solicitacaoRepository;
    }

    @Transactional(readOnly = true)
    public OperacaoPortabilidadeStatusResponse consultarStatus(String protocolo) {
        SolicitacaoPortabilidade operacao = solicitacaoRepository.findByProtocolo(protocolo)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Operacao de portabilidade nao encontrada."
                ));
        return new OperacaoPortabilidadeStatusResponse(
                operacao.getStatus(),
                operacao.getMotivoRejeicao()
        );
    }
}
