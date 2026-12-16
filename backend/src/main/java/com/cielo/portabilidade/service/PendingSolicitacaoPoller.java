package com.cielo.portabilidade.service;

import com.cielo.portabilidade.entity.StatusSolicitacaoPortabilidade;
import com.cielo.portabilidade.repository.SolicitacaoPortabilidadeRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class PendingSolicitacaoPoller {

    private static final Logger LOGGER = LoggerFactory.getLogger(PendingSolicitacaoPoller.class);

    private final SolicitacaoPortabilidadeRepository solicitacaoRepository;
    private final SolicitacaoStatusProcessor statusProcessor;

    public PendingSolicitacaoPoller(
            SolicitacaoPortabilidadeRepository solicitacaoRepository,
            SolicitacaoStatusProcessor statusProcessor
    ) {
        this.solicitacaoRepository = solicitacaoRepository;
        this.statusProcessor = statusProcessor;
    }

    @Scheduled(fixedRateString = "${portabilidade.solicitacoes.intervalo-consulta-ms:60000}")
    public void consultarPendentes() {
        for (UUID solicitacaoId : solicitacaoRepository.findIdsByStatusOrderByDataSolicitacao(
                StatusSolicitacaoPortabilidade.PENDENTE
        )) {
            try {
                statusProcessor.processar(solicitacaoId);
            } catch (AuthorizationServiceException exception) {
                LOGGER.error(
                        "Falha ao consultar o status da solicitacao {}. Sera tentada novamente.",
                        solicitacaoId,
                        exception
                );
            }
        }
    }
}
