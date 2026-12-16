package com.cielo.portabilidade.api;

import com.cielo.portabilidade.api.dto.AgendaParcelaResponse;
import com.cielo.portabilidade.entity.StatusParcela;
import com.cielo.portabilidade.service.AgendaService;
import com.cielo.portabilidade.service.ResourceNotFoundException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AgendaController.class)
class AgendaControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AgendaService agendaService;

    @Test
    void returnsInstallmentAgendaForBeneficiary() throws Exception {
        UUID beneficiaryId = UUID.fromString("7b6fc28e-313a-45d7-b67a-38f5bfc9df04");
        when(agendaService.getAgenda(beneficiaryId)).thenReturn(List.of(
                new AgendaParcelaResponse(
                        UUID.fromString("f4915038-4a63-4a6e-9ef7-04bd4a8f3da1"),
                        "conv_bradesco_01",
                        new BigDecimal("248.90"),
                        LocalDate.parse("2027-01-10"),
                        StatusParcela.ABERTA
                )
        ));

        mockMvc.perform(get("/api/beneficiarios/{beneficiarioId}/agenda", beneficiaryId))
                .andExpect(status().isOk())
                .andExpect(content().json("""
                        [{
                          "parcelaId":"f4915038-4a63-4a6e-9ef7-04bd4a8f3da1",
                          "convenioId":"conv_bradesco_01",
                          "valor":248.90,
                          "dataDesconto":"2027-01-10",
                          "status":"ABERTA"
                        }]
                        """));
    }

    @Test
    void returnsNotFoundWhenBeneficiaryHasNoContract() throws Exception {
        UUID beneficiaryId = UUID.randomUUID();
        when(agendaService.getAgenda(beneficiaryId))
                .thenThrow(new ResourceNotFoundException("Nenhum contrato encontrado."));

        mockMvc.perform(get("/api/beneficiarios/{beneficiarioId}/agenda", beneficiaryId))
                .andExpect(status().isNotFound());
    }
}
