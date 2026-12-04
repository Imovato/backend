package br.edu.unipampa.imovato.cadastral.resources;

import br.edu.unipampa.imovato.cadastral.config.security.JwtProvider;
import br.edu.unipampa.imovato.cadastral.config.security.UserDetailsImpl;
import br.edu.unipampa.imovato.cadastral.dto.JwtDTO;
import br.edu.unipampa.imovato.cadastral.dto.LoginDTO;
import jakarta.validation.Valid;
import lombok.extern.log4j.Log4j2;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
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
public class AuthResource {

    private final AuthenticationManager authenticationManager;
    private final JwtProvider jwtProvider;

    public AuthResource(AuthenticationManager authenticationManager, JwtProvider jwtProvider) {
        this.authenticationManager = authenticationManager;
        this.jwtProvider = jwtProvider;
    }



    @PostMapping()
    public ResponseEntity<JwtDTO> authenticateUser(@Valid @RequestBody LoginDTO loginDTO) {
        try {
            Authentication authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(loginDTO.email(), loginDTO.password()));

            SecurityContextHolder.getContext().setAuthentication(authentication);

            String jwt = jwtProvider.generateJwtToken(authentication);

            // Extrair o ID do usuário autenticado
			UserDetailsImpl userDetails = (UserDetailsImpl) authentication.getPrincipal();
            String userId = userDetails.getUserId();

            return ResponseEntity.ok(new JwtDTO(jwt, userId));

        } catch (BadCredentialsException e) {
            log.error("Credenciais inválidas para: {}", loginDTO.email());
            return ResponseEntity.status(401).body(null);
        } catch (Exception e) {
			log.error("Authentication failed with unexpected error: {}", e.getClass().getSimpleName(), e);
            return ResponseEntity.status(401).body(null);
        }

    }

}
