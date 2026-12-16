package com.cielo.portabilidade.api;

import com.cielo.portabilidade.api.dto.AuthorizationSearchRequest;
import com.cielo.portabilidade.api.dto.PortabilityAuthorizationRequest;
import com.cielo.portabilidade.service.AuthorizationService;
import com.cielo.portabilidade.service.ResourceNotFoundException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AuthorizationController.class)
class AuthorizationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuthorizationService authorizationService;

    @Test
    void searchesWithQueryParametersAndReturnsAuthorizationData() throws Exception {
        byte[] response = """
                {"autorizacoes":[{"codigoAutorizacao":"AUT-2026-0081"}]}
                """.getBytes();
        when(authorizationService.search(any(AuthorizationSearchRequest.class))).thenReturn(response);

        mockMvc.perform(get("/api/autorizacoes")
                        .param("beneficiarioId", "BEN-10001")
                        .param("convenioId", "conv_bradesco_01"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(content().bytes(response));

        verify(authorizationService).search(
                new AuthorizationSearchRequest("BEN-10001", "conv_bradesco_01")
        );
    }

    @Test
    void returnsNotFoundWhenAuthorizationDoesNotExist() throws Exception {
        when(authorizationService.search(any(AuthorizationSearchRequest.class)))
                .thenThrow(new ResourceNotFoundException("Nenhuma autorizacao encontrada."));

        mockMvc.perform(get("/api/autorizacoes")
                        .param("beneficiarioId", "BEN-00000")
                        .param("convenioId", "conv_bradesco_01"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON));
    }

    @Test
    void rejectsBlankSearchParameters() throws Exception {
        mockMvc.perform(get("/api/autorizacoes")
                        .param("beneficiarioId", " ")
                        .param("convenioId", "conv_bradesco_01"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createsPortabilityAuthorizationAndReturnsItsId() throws Exception {
        UUID beneficiarioId = UUID.randomUUID();
        UUID autorizacaoId = UUID.randomUUID();
        when(authorizationService.createPortabilityAuthorization(
                any(PortabilityAuthorizationRequest.class)
        )).thenReturn(autorizacaoId);

        mockMvc.perform(post("/api/autorizacoes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"beneficiarioId":"%s","convenioId":"conv_bradesco_01"}
                                """.formatted(beneficiarioId)))
                .andExpect(status().isCreated())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(content().json("""
                        {"autorizacaoId":"%s"}
                        """.formatted(autorizacaoId)));

        verify(authorizationService).createPortabilityAuthorization(
                new PortabilityAuthorizationRequest(beneficiarioId, "conv_bradesco_01")
        );
    }

    @Test
    void rejectsInvalidCreateRequest() throws Exception {
        mockMvc.perform(post("/api/autorizacoes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"beneficiarioId":"not-a-uuid","convenioId":" "}
                                """))
                .andExpect(status().isBadRequest());
    }
}
