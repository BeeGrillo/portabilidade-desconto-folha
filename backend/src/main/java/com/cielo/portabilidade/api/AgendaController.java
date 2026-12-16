package com.cielo.portabilidade.api;

import com.cielo.portabilidade.api.dto.AgendaParcelaResponse;
import com.cielo.portabilidade.service.AgendaService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/beneficiarios")
public class AgendaController {

    private final AgendaService agendaService;

    public AgendaController(AgendaService agendaService) {
        this.agendaService = agendaService;
    }

    @GetMapping("/{beneficiarioId}/agenda")
    public List<AgendaParcelaResponse> getAgenda(@PathVariable UUID beneficiarioId) {
        return agendaService.getAgenda(beneficiarioId);
    }
}
