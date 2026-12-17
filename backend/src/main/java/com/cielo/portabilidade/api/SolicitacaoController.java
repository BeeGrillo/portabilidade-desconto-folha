package com.cielo.portabilidade.api;

import com.cielo.portabilidade.api.dto.SolicitacaoCreateRequest;
import com.cielo.portabilidade.api.dto.SolicitacaoCreatedResponse;
import com.cielo.portabilidade.api.dto.SolicitacaoResponse;
import com.cielo.portabilidade.service.SolicitacaoCreationService;
import com.cielo.portabilidade.service.SolicitacaoQueryService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/solicitacoes")
public class SolicitacaoController {

    private final SolicitacaoQueryService solicitacaoQueryService;
    private final SolicitacaoCreationService solicitacaoCreationService;

    public SolicitacaoController(
            SolicitacaoQueryService solicitacaoQueryService,
            SolicitacaoCreationService solicitacaoCreationService
    ) {
        this.solicitacaoQueryService = solicitacaoQueryService;
        this.solicitacaoCreationService = solicitacaoCreationService;
    }

    @PostMapping
    public ResponseEntity<SolicitacaoCreatedResponse> create(
            @Valid @RequestBody SolicitacaoCreateRequest request
    ) {
        String protocolo = solicitacaoCreationService.create(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new SolicitacaoCreatedResponse(protocolo));
    }

    @GetMapping("/recentes")
    public List<SolicitacaoResponse> getSolicitacoesRecentes() {
        return solicitacaoQueryService.getSolicitacoesRecentes();
    }

    @GetMapping("/{protocolo}")
    public SolicitacaoResponse getSolicitacaoPorProtocolo(
            @PathVariable String protocolo
    ) {
        return solicitacaoQueryService.getSolicitacaoPorProtocolo(protocolo);
    }
}
