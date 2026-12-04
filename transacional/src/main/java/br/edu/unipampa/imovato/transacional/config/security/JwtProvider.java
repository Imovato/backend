package br.edu.unipampa.imovato.transacional.config.security;

import io.jsonwebtoken.*;
import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Log4j2
@Component
public class JwtProvider {

    @Value( "${ead.auth.jwtSecret}")
    private String jwtSecret;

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
