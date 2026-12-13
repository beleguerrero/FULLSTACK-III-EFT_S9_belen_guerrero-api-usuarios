package cl.duoc.mi_foro_usuarios.jwt;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;


class JwtUtilTest {

    private JwtUtil jwtUtil;

    private static final String SECRET = Base64.getEncoder().encodeToString(
        "clave-secreta-de-prueba-con-longitud-suficiente-123456"
        .getBytes(StandardCharsets.UTF_8)
    );

    private static final String ISSUER = "mi-foro-test";
    private static final String AUDIENCE = "mi-foro-client";

    private static final Long USER_ID = 1L;
    private static final String USERNAME = "usuario";
    private static final String ROLE = "ROLE_USER";

    @BeforeEach
    void setUp() {
        jwtUtil = new JwtUtil();

        ReflectionTestUtils.setField(jwtUtil, "secret", SECRET);
        ReflectionTestUtils.setField(jwtUtil, "expiration", 3600000L);
        ReflectionTestUtils.setField(jwtUtil, "issuer", ISSUER);
        ReflectionTestUtils.setField(jwtUtil, "audience", AUDIENCE);
    }


    @Test
    void generateTokenExitoso() {
        String token = jwtUtil.generateToken(USER_ID, USERNAME, ROLE);
        assertNotNull(token);
        assertFalse(token.isBlank());
    }

    @Test
    void extractUsernameExitoso() {
        String token = jwtUtil.generateToken(USER_ID, USERNAME, ROLE);
        assertEquals(USERNAME, jwtUtil.extractUsername(token));
    }

    @Test
    void extractUserIdExitoso() {
        String token = jwtUtil.generateToken(USER_ID, USERNAME, ROLE);
        assertEquals(USER_ID, jwtUtil.extractUserId(token));
    }

    @Test
    void extractRoleExitoso() {
        String token = jwtUtil.generateToken(USER_ID, USERNAME, ROLE);
        assertEquals(ROLE, jwtUtil.extractRole(token));
    }

    @Test
    void isValidConTokenValido() {
        String token = jwtUtil.generateToken(USER_ID, USERNAME, ROLE);
        assertTrue(jwtUtil.isValid(token, USERNAME));
    }

    @Test
    void isValidConUsuarioDiferente() {
        String token = jwtUtil.generateToken(USER_ID, USERNAME, ROLE);
        assertFalse(jwtUtil.isValid(token, "otroUsuario"));
    }

    @Test
    void isValidConTokenInvalido() {
        assertFalse(jwtUtil.isValid("token-invalido", USERNAME));
    }
}
