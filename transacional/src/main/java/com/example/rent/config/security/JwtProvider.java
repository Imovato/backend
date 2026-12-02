package com.example.rent.config.security;

import io.jsonwebtoken.*;
import jakarta.annotation.PostConstruct;
import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Component;

import java.util.Date;
import java.util.stream.Collectors;

@Log4j2
@Component
public class JwtProvider {

    static final int TAMANHO_MINIMO_DO_SEGREDO = 32;
    static final String MENSAGEM_SEGREDO_INVALIDO = "JWT_SECRET inválido: informe um segredo com ao menos 32 caracteres";

    @Value( "${ead.auth.jwtSecret}")
    private String jwtSecret;

    @Value("${ead.auth.jwtExpirationMs:14400000}")
    private int jwtExpirationMs;

    @PostConstruct
    void validarSegredo() {
        if (jwtSecret == null || jwtSecret.length() < TAMANHO_MINIMO_DO_SEGREDO) {
            throw new IllegalStateException(MENSAGEM_SEGREDO_INVALIDO);
        }
    }

    public String generateJwtToken(Authentication authentication) {
        UserDatailsImpl usuario = (UserDatailsImpl) authentication.getPrincipal();
        String papeis = usuario.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .collect(Collectors.joining(","));
        Date agora = new Date();
        return Jwts.builder()
                .setSubject(usuario.getUserId())
                .claim("roles", papeis)
                .setIssuedAt(agora)
                .setExpiration(new Date(agora.getTime() + jwtExpirationMs))
                .signWith(SignatureAlgorithm.HS512, jwtSecret)
                .compact();
    }

    public String getSubjectFromToken(String token) {
        return Jwts.parser()
                .setSigningKey(jwtSecret)
                .parseClaimsJws(token)
                .getBody()
                .getSubject();
    }

    public String getClaimNameJwt(String token, String claimName) {
        return Jwts.parser().setSigningKey(jwtSecret).parseClaimsJws(token).getBody().get(claimName, String.class);
    }

    public boolean validateToken(String authToken) {
        try {
            Jwts.parser().setSigningKey(jwtSecret).parseClaimsJws(authToken);
            return true;

        } catch (SignatureException e) {
            log.error("Invalid JWT signature: {}", e.getMessage());
        } catch (MalformedJwtException e) {
            log.error("Invalid JWT token: {}", e.getMessage());
        } catch (ExpiredJwtException e) {
            log.error("JWT token is expired: {}", e.getMessage());
        } catch (UnsupportedJwtException e) {
            log.error("JWT token is unsupported: {}", e.getMessage());
        } catch (IllegalArgumentException e) {
            log.error("JWT claims string is empty: {}", e.getMessage());
        }
        return false;
    }
}
