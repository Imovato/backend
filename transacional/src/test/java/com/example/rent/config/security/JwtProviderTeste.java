package com.example.rent.config.security;

import com.example.rent.entities.User;
import com.example.rent.enums.UserStats;
import com.example.rent.enums.UserType;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class JwtProviderTeste {

    private static final String SEGREDO = "segredo-local-de-desenvolvimento-com-mais-de-32-caracteres-imovato";
    private static final String OUTRO_SEGREDO = "outro-segredo-de-teste-com-mais-de-32-caracteres-diferente";
    private static final int QUATRO_HORAS_EM_MS = 14400000;
    private static final String ID_USUARIO = "usr-1";
    private static final String PROPRIEDADE_TOKEN_REAL = "token.cadastral";

    private JwtProvider jwtProvider;

    @BeforeEach
    void prepararProvider() {
        jwtProvider = new JwtProvider();
        ReflectionTestUtils.setField(jwtProvider, "jwtSecret", SEGREDO);
        ReflectionTestUtils.setField(jwtProvider, "jwtExpirationMs", QUATRO_HORAS_EM_MS);
    }

    @Test
    void deveGerarTokenComSubjectRolesEExpiracaoDeQuatroHoras() {
        Claims corpo = ler(jwtProvider.generateJwtToken(autenticacao(UserType.ROLE_GUEST)));
        assertThat(corpo.getSubject()).isEqualTo(ID_USUARIO);
        assertThat(corpo.get("roles", String.class)).isEqualTo("ROLE_GUEST");
        assertThat(corpo.getExpiration().getTime() - corpo.getIssuedAt().getTime()).isEqualTo(QUATRO_HORAS_EM_MS);
    }

    @Test
    void deveAssinarTokenComHs512() {
        String token = jwtProvider.generateJwtToken(autenticacao(UserType.ROLE_HOST));
        assertThat(Jwts.parser().setSigningKey(SEGREDO).parseClaimsJws(token).getHeader().getAlgorithm()).isEqualTo("HS512");
    }

    @Test
    void deveValidarETokenGeradoPeloProprioProvider() {
        String token = jwtProvider.generateJwtToken(autenticacao(UserType.ROLE_ADMINISTRATOR));
        assertThat(jwtProvider.validateToken(token)).isTrue();
        assertThat(jwtProvider.getSubjectFromToken(token)).isEqualTo(ID_USUARIO);
        assertThat(jwtProvider.getClaimNameJwt(token, "roles")).isEqualTo("ROLE_ADMINISTRATOR");
    }

    @Test
    void deveAceitarTokenNoFormatoEmitidoPeloCadastral() {
        String token = tokenNoFormatoDoCadastral(SEGREDO, System.currentTimeMillis() + QUATRO_HORAS_EM_MS);
        assertThat(jwtProvider.validateToken(token)).isTrue();
        assertThat(jwtProvider.getSubjectFromToken(token)).isEqualTo(ID_USUARIO);
        assertThat(jwtProvider.getClaimNameJwt(token, "roles")).isEqualTo("ROLE_GUEST");
    }

    @Test
    void deveAceitarTokenRealDoCadastralQuandoInformadoPorPropriedade() {
        String tokenReal = System.getProperty(PROPRIEDADE_TOKEN_REAL);
        assumeTrue(tokenReal != null && !tokenReal.isBlank());
        assertThat(jwtProvider.validateToken(tokenReal)).isTrue();
    }

    @Test
    void deveRejeitarTokenExpirado() {
        String token = tokenNoFormatoDoCadastral(SEGREDO, System.currentTimeMillis() - 1000);
        assertThat(jwtProvider.validateToken(token)).isFalse();
    }

    @Test
    void deveRejeitarTokenComAssinaturaInvalida() {
        String token = tokenNoFormatoDoCadastral(OUTRO_SEGREDO, System.currentTimeMillis() + QUATRO_HORAS_EM_MS);
        assertThat(jwtProvider.validateToken(token)).isFalse();
    }

    @Test
    void deveFalharNaSubidaQuandoOSegredoForCurtoOuVazio() {
        assertThatThrownBy(() -> segredoValidado("abc")).isInstanceOf(IllegalStateException.class).hasMessageContaining("JWT_SECRET");
        assertThatThrownBy(() -> segredoValidado("")).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> segredoValidado(null)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void deveAceitarSegredoComAoMenos32Caracteres() {
        assertThatCode(() -> segredoValidado("x".repeat(32))).doesNotThrowAnyException();
        assertThatCode(() -> segredoValidado(SEGREDO)).doesNotThrowAnyException();
    }

    @Test
    void deveRejeitarTokenMalformadoOuVazio() {
        assertThat(jwtProvider.validateToken("isto-nao-e-um-jwt")).isFalse();
        assertThat(jwtProvider.validateToken("")).isFalse();
    }

    private void segredoValidado(String segredo) {
        ReflectionTestUtils.setField(jwtProvider, "jwtSecret", segredo);
        jwtProvider.validarSegredo();
    }

    private Claims ler(String token) {
        return Jwts.parser().setSigningKey(SEGREDO).parseClaimsJws(token).getBody();
    }

    private String tokenNoFormatoDoCadastral(String segredo, long expiracaoEmMs) {
        return Jwts.builder()
                .setSubject(ID_USUARIO)
                .claim("roles", "ROLE_GUEST")
                .setIssuedAt(new Date())
                .setExpiration(new Date(expiracaoEmMs))
                .signWith(SignatureAlgorithm.HS512, segredo)
                .compact();
    }

    private Authentication autenticacao(UserType tipo) {
        User usuario = User.builder().id(ID_USUARIO).email("ana@x.test").userType(tipo).stats(UserStats.AVAILABLE).build();
        UserDatailsImpl detalhes = UserDatailsImpl.build(usuario);
        return new UsernamePasswordAuthenticationToken(detalhes, null, detalhes.getAuthorities());
    }
}
