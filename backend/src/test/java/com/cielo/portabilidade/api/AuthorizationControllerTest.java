package com.cielo.portabilidade.api;

import com.cielo.portabilidade.api.dto.AuthorizationSearchRequest;
import com.cielo.portabilidade.service.AuthorizationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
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
    void forwardsSearchToServiceAndReturnsItsJsonResponse() throws Exception {
        byte[] response = "{\"autorizacoes\":[]}".getBytes();
        when(authorizationService.search(any(AuthorizationSearchRequest.class))).thenReturn(response);

        mockMvc.perform(post("/api/autorizacoes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"beneficiarioId":"BEN-10001","convenioId":"conv_bradesco_01"}
                                """))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(content().bytes(response));

        verify(authorizationService).search(
                new AuthorizationSearchRequest("BEN-10001", "conv_bradesco_01")
        );
    }

    @Test
    void rejectsBlankSearchFields() throws Exception {
        mockMvc.perform(post("/api/autorizacoes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"beneficiarioId":" ","convenioId":"conv_bradesco_01"}
                                """))
                .andExpect(status().isBadRequest());
    }
}
