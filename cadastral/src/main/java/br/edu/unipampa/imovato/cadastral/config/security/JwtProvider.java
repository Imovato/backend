package br.edu.unipampa.imovato.cadastral.config.security;

import io.jsonwebtoken.*;
import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

import java.util.Date;
import java.util.stream.Collectors;

@Log4j2
@Component
public class JwtProvider {

    @Value( "${ead.auth.jwtSecret}")
    private String jwtSecret;

    @Value( "${ead.auth.jwtExpirationMs}")
    private int jwtExpirationMs;

    public String generateJwtToken(Authentication authentication) {
		UserDetailsImpl userPrincipal = (UserDetailsImpl) authentication.getPrincipal();

        final String roles = userPrincipal.getAuthorities().stream().map(role -> {
            return role.getAuthority();
        }).collect(Collectors.joining());

        return Jwts.builder()
                .setSubject(userPrincipal.getUserId())
                .claim("roles", roles)
                .setIssuedAt(new Date())
                .setExpiration(new Date((new Date()).getTime() + jwtExpirationMs))
                .signWith(io.jsonwebtoken.SignatureAlgorithm.HS512, jwtSecret)
                .compact();
    }

    public String getSubjectFromToken(String token) {
        return Jwts.parser()
                .setSigningKey(jwtSecret)
                .parseClaimsJws(token)
                .getBody()
                .getSubject();
    }

    public boolean validateToken(String authToken) {
        try {
            Jwts.parser().setSigningKey(jwtSecret).parseClaimsJws(authToken);
            return true;

        } catch (SignatureException e) {
			log.debug("JWT validation failed: invalid signature");
        } catch (MalformedJwtException e) {
			log.debug("JWT validation failed: malformed token");
        } catch (ExpiredJwtException e) {
			log.debug("JWT validation failed: expired token");
        } catch (UnsupportedJwtException e) {
			log.debug("JWT validation failed: unsupported token");
        } catch (IllegalArgumentException e) {
			log.debug("JWT validation failed: empty claims");
        }
        return false;
    }
}
