package com.cielo.portabilidade.service;

import com.cielo.portabilidade.api.dto.SolicitacaoCreateRequest;
import com.cielo.portabilidade.entity.Beneficiario;
import com.cielo.portabilidade.entity.SolicitacaoPortabilidade;
import com.cielo.portabilidade.entity.StatusSolicitacaoPortabilidade;
import com.cielo.portabilidade.repository.BeneficiarioRepository;
import com.cielo.portabilidade.repository.SolicitacaoPortabilidadeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class SolicitacaoCreationPersistenceService {

    private final BeneficiarioRepository beneficiarioRepository;
    private final SolicitacaoPortabilidadeRepository solicitacaoRepository;

    public SolicitacaoCreationPersistenceService(
            BeneficiarioRepository beneficiarioRepository,
            SolicitacaoPortabilidadeRepository solicitacaoRepository
    ) {
        this.beneficiarioRepository = beneficiarioRepository;
        this.solicitacaoRepository = solicitacaoRepository;
    }

    @Transactional
    public String create(SolicitacaoCreateRequest request) {
        Beneficiario beneficiario = beneficiarioRepository.findById(request.beneficiarioId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Beneficiario nao encontrado."
                ));
        String protocolo = UUID.randomUUID().toString();
        SolicitacaoPortabilidade solicitacao = new SolicitacaoPortabilidade(
                protocolo,
                beneficiario,
                request.convenioId().toString(),
                StatusSolicitacaoPortabilidade.PENDENTE
        );
        return solicitacaoRepository.save(solicitacao).getProtocolo();
    }
}
