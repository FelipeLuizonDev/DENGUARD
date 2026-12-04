package com.denguard.auth.controller;

import com.denguard.auth.dto.RegisterRequest;
import com.denguard.auth.dto.RegisterResponse;
import com.denguard.auth.service.RegistrationService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Cadastro público de cidadão (RF01). Sem cabeçalho Location: não há rota de consulta de usuário nesta fase.
 */
@RestController
public class RegistrationController {

    private final RegistrationService registrationService;

    public RegistrationController(RegistrationService registrationService) {
        this.registrationService = registrationService;
    }

    @PostMapping("/api/auth/register")
    @ResponseStatus(HttpStatus.CREATED)
    public RegisterResponse register(@RequestBody RegisterRequest request) {
        return registrationService.register(request);
    }
}
