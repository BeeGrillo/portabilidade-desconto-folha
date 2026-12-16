package com.cielo.portabilidade.api;

import com.cielo.portabilidade.api.dto.AuthorizationCreatedResponse;
import com.cielo.portabilidade.api.dto.AuthorizationSearchRequest;
import com.cielo.portabilidade.api.dto.PortabilityAuthorizationRequest;
import com.cielo.portabilidade.service.AuthorizationService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/autorizacoes")
public class AuthorizationController {

    private final AuthorizationService authorizationService;

    public AuthorizationController(AuthorizationService authorizationService) {
        this.authorizationService = authorizationService;
    }

    @GetMapping
    public ResponseEntity<byte[]> search(
            @RequestParam @NotBlank String beneficiarioId,
            @RequestParam @NotBlank String convenioId
    ) {
        byte[] response = authorizationService.search(
                new AuthorizationSearchRequest(beneficiarioId, convenioId)
        );
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_JSON)
                .body(response);
    }

    @PostMapping
    public ResponseEntity<AuthorizationCreatedResponse> createPortabilityAuthorization(
            @Valid @RequestBody PortabilityAuthorizationRequest request
    ) {
        UUID authorizationId = authorizationService.createPortabilityAuthorization(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new AuthorizationCreatedResponse(authorizationId));
    }
}
