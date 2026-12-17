package com.cielo.portabilidade.api;

import com.cielo.portabilidade.api.dto.OperacaoPortabilidadeCreateRequest;
import com.cielo.portabilidade.api.dto.OperacaoPortabilidadeCreatedResponse;
import com.cielo.portabilidade.api.dto.OperacaoPortabilidadeStatusResponse;
import com.cielo.portabilidade.service.OperacaoPortabilidadeQueryService;
import com.cielo.portabilidade.service.OperacaoPortabilidadeService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/operacoes-portabilidade")
public class OperacaoPortabilidadeController {

    private final OperacaoPortabilidadeService operacaoService;
    private final OperacaoPortabilidadeQueryService queryService;

    public OperacaoPortabilidadeController(
            OperacaoPortabilidadeService operacaoService,
            OperacaoPortabilidadeQueryService queryService
    ) {
        this.operacaoService = operacaoService;
        this.queryService = queryService;
    }

    @PostMapping
    public ResponseEntity<OperacaoPortabilidadeCreatedResponse> registrar(
            @Valid @RequestBody OperacaoPortabilidadeCreateRequest request
    ) {
        String protocolo = operacaoService.registrar(request);
        return ResponseEntity.accepted()
                .body(new OperacaoPortabilidadeCreatedResponse(protocolo));
    }

    @GetMapping("/{protocolo}")
    public OperacaoPortabilidadeStatusResponse consultarStatus(
            @PathVariable String protocolo
    ) {
        return queryService.consultarStatus(protocolo);
    }
}
