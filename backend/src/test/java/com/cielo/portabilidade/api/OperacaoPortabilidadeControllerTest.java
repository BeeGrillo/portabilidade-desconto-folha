package com.cielo.portabilidade.api;

import com.cielo.portabilidade.api.dto.OperacaoPortabilidadeCreateRequest;
import com.cielo.portabilidade.api.dto.OperacaoPortabilidadeStatusResponse;
import com.cielo.portabilidade.entity.StatusSolicitacaoPortabilidade;
import com.cielo.portabilidade.service.OperacaoPortabilidadeQueryService;
import com.cielo.portabilidade.service.OperacaoPortabilidadeService;
import com.cielo.portabilidade.service.ResourceNotFoundException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(OperacaoPortabilidadeController.class)
class OperacaoPortabilidadeControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private OperacaoPortabilidadeService operacaoService;

    @MockitoBean
    private OperacaoPortabilidadeQueryService queryService;

    @Test
    void acceptsPortabilityOperationAndReturnsProtocol() throws Exception {
        String protocol = "c65fcf04-8b78-4e15-8a61-801db924eab2";
        when(operacaoService.registrar(any(OperacaoPortabilidadeCreateRequest.class)))
                .thenReturn(protocol);

        mockMvc.perform(post("/api/operacoes-portabilidade")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "beneficiarioId":"48f89b17-e670-4db4-b0cc-a0e16f18cc74",
                                  "parcelas":["f4915038-4a63-4a6e-9ef7-04bd4a8f3da1"],
                                  "credorCessionario":"Credor Cessionario",
                                  "contaRecebimento":{
                                    "banco":"001",
                                    "agencia":"1234",
                                    "conta":"56789"
                                  },
                                  "assinatura":"assinatura-digital-opaca"
                                }
                                """))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.protocolo").value(protocol))
                .andExpect(jsonPath("$.status").doesNotExist());
    }

    @Test
    void rejectsOperationWithMissingRequiredFields() throws Exception {
        mockMvc.perform(post("/api/operacoes-portabilidade")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "beneficiarioId":"48f89b17-e670-4db4-b0cc-a0e16f18cc74",
                                  "parcelas":[],
                                  "credorCessionario":"",
                                  "contaRecebimento":null,
                                  "assinatura":""
                                }
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void returnsCurrentOperationStatus() throws Exception {
        when(queryService.consultarStatus("c65fcf04-8b78-4e15-8a61-801db924eab2"))
                .thenReturn(new OperacaoPortabilidadeStatusResponse(
                        StatusSolicitacaoPortabilidade.PENDENTE,
                        null
                ));

        mockMvc.perform(get(
                        "/api/operacoes-portabilidade/c65fcf04-8b78-4e15-8a61-801db924eab2"
                ))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PENDENTE"))
                .andExpect(jsonPath("$.motivoRejeicao").value(org.hamcrest.Matchers.nullValue()));
    }

    @Test
    void returnsNotFoundForUnknownOperationProtocol() throws Exception {
        when(queryService.consultarStatus("missing"))
                .thenThrow(new ResourceNotFoundException("Operacao nao encontrada."));

        mockMvc.perform(get("/api/operacoes-portabilidade/missing"))
                .andExpect(status().isNotFound());
    }
}
