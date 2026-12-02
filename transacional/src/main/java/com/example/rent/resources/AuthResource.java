package com.example.rent.resources;

import com.example.rent.config.security.JwtProvider;
import com.example.rent.config.security.UserDatailsImpl;
import com.example.rent.dto.JwtDto;
import com.example.rent.dto.LoginDto;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Log4j2
@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthResource {

    private static final String FALHA_AUTENTICACAO = "Falha na autenticação para o email {}: {}";

    private final AuthenticationManager authenticationManager;

    private final JwtProvider jwtProvider;

    @PostMapping
    @Operation(summary = "Autentica um usuário por email e senha")
    public ResponseEntity<JwtDto> authenticateUser(@Valid @RequestBody LoginDto login) {
        try {
            Authentication autenticacao = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(login.email(), login.password()));
            SecurityContextHolder.getContext().setAuthentication(autenticacao);
            String token = jwtProvider.generateJwtToken(autenticacao);
            UserDatailsImpl usuario = (UserDatailsImpl) autenticacao.getPrincipal();
            return ResponseEntity.ok(new JwtDto(token, usuario.getUserId()));
        } catch (Exception excecao) {
            log.warn(FALHA_AUTENTICACAO, login.email(), excecao.getClass().getSimpleName());
            return ResponseEntity.status(401).build();
        }
    }
}
