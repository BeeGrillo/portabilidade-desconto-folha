package com.cielo.portabilidade.service;

import com.cielo.portabilidade.api.dto.OperacaoPortabilidadeCreateRequest;
import com.cielo.portabilidade.entity.Beneficiario;
import com.cielo.portabilidade.entity.SolicitacaoPortabilidade;
import com.cielo.portabilidade.entity.StatusSolicitacaoPortabilidade;
import com.cielo.portabilidade.repository.BeneficiarioRepository;
import com.cielo.portabilidade.repository.SolicitacaoPortabilidadeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class OperacaoPortabilidadePersistenceService {

    private final BeneficiarioRepository beneficiarioRepository;
    private final SolicitacaoPortabilidadeRepository solicitacaoRepository;

    public OperacaoPortabilidadePersistenceService(
            BeneficiarioRepository beneficiarioRepository,
            SolicitacaoPortabilidadeRepository solicitacaoRepository
    ) {
        this.beneficiarioRepository = beneficiarioRepository;
        this.solicitacaoRepository = solicitacaoRepository;
    }

    @Transactional
    public String registrar(
            OperacaoPortabilidadeCreateRequest request,
            String convenioId
    ) {
        Beneficiario beneficiario = beneficiarioRepository.findById(request.beneficiarioId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Beneficiario nao encontrado."
                ));
        if (!convenioId.equals(beneficiario.getConvenioId())) {
            throw new ResourceConflictException(
                    "O convenio associado ao beneficiario foi alterado."
            );
        }

        String protocolo = UUID.randomUUID().toString();
        SolicitacaoPortabilidade operacao = new SolicitacaoPortabilidade(
                protocolo,
                beneficiario,
                convenioId,
                StatusSolicitacaoPortabilidade.PENDENTE,
                request.credorCessionario(),
                request.contaRecebimento().banco(),
                request.contaRecebimento().agencia(),
                request.contaRecebimento().conta(),
                request.assinatura(),
                java.util.Set.copyOf(request.parcelas())
        );
        return solicitacaoRepository.save(operacao).getProtocolo();
    }
}
