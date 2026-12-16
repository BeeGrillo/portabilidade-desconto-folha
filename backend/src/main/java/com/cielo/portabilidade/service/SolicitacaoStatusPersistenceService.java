package com.cielo.portabilidade.service;

import com.cielo.portabilidade.api.dto.AgendaParcelaResponse;
import com.cielo.portabilidade.entity.Contrato;
import com.cielo.portabilidade.entity.Parcela;
import com.cielo.portabilidade.entity.SolicitacaoPortabilidade;
import com.cielo.portabilidade.entity.StatusSolicitacaoPortabilidade;
import com.cielo.portabilidade.repository.ContratoRepository;
import com.cielo.portabilidade.repository.ParcelaRepository;
import com.cielo.portabilidade.repository.SolicitacaoPortabilidadeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class SolicitacaoStatusPersistenceService {

    private final SolicitacaoPortabilidadeRepository solicitacaoRepository;
    private final ContratoRepository contratoRepository;
    private final ParcelaRepository parcelaRepository;

    public SolicitacaoStatusPersistenceService(
            SolicitacaoPortabilidadeRepository solicitacaoRepository,
            ContratoRepository contratoRepository,
            ParcelaRepository parcelaRepository
    ) {
        this.solicitacaoRepository = solicitacaoRepository;
        this.contratoRepository = contratoRepository;
        this.parcelaRepository = parcelaRepository;
    }

    @Transactional
    public void aplicarResultado(
            UUID solicitacaoId,
            StatusSolicitacaoPortabilidade status,
            String motivoRejeicao,
            List<AgendaParcelaResponse> agenda
    ) {
        SolicitacaoPortabilidade solicitacao = solicitacaoRepository
                .findByIdForUpdate(solicitacaoId)
                .orElse(null);
        if (
                solicitacao == null
                || solicitacao.getStatus() != StatusSolicitacaoPortabilidade.PENDENTE
        ) {
            return;
        }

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
}
