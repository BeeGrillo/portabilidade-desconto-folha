package com.cielo.portabilidade.service;

import com.cielo.portabilidade.api.dto.AgendaParcelaResponse;
import com.cielo.portabilidade.api.dto.OperacaoPortabilidadeCreateRequest;
import com.cielo.portabilidade.entity.Beneficiario;
import com.cielo.portabilidade.repository.BeneficiarioRepository;
import org.springframework.stereotype.Service;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class OperacaoPortabilidadeService {

    private final BeneficiarioRepository beneficiarioRepository;
    private final AgendaService agendaService;
    private final OperacaoPortabilidadePersistenceService persistenceService;

    public OperacaoPortabilidadeService(
            BeneficiarioRepository beneficiarioRepository,
            AgendaService agendaService,
            OperacaoPortabilidadePersistenceService persistenceService
    ) {
        this.beneficiarioRepository = beneficiarioRepository;
        this.agendaService = agendaService;
        this.persistenceService = persistenceService;
    }

    public String registrar(OperacaoPortabilidadeCreateRequest request) {
        if (new HashSet<>(request.parcelas()).size() != request.parcelas().size()) {
            throw new InvalidOperationRequestException(
                    "A lista de parcelas nao pode conter identificadores repetidos."
            );
        }

        Beneficiario beneficiario = beneficiarioRepository.findById(request.beneficiarioId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Beneficiario nao encontrado."
                ));
        String convenioId = beneficiario.getConvenioId();
        if (convenioId == null || convenioId.isBlank()) {
            throw new ResourceConflictException(
                    "O beneficiario nao possui convenio associado."
            );
        }

        List<AgendaParcelaResponse> agenda = agendaService.getAgenda(request.beneficiarioId());
        Set<UUID> parcelasDisponiveis = agenda.stream()
                .map(AgendaParcelaResponse::parcelaId)
                .collect(Collectors.toSet());
        if (!parcelasDisponiveis.containsAll(request.parcelas())) {
            throw new InvalidOperationRequestException(
                    "Uma ou mais parcelas nao pertencem a agenda do beneficiario."
            );
        }

        return persistenceService.registrar(request, convenioId);
    }
}
