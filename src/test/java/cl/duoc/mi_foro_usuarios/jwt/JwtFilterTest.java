package cl.duoc.mi_foro_usuarios.jwt;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.io.IOException;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;

import cl.duoc.mi_foro_usuarios.Constants;
import cl.duoc.mi_foro_usuarios.service.CustomUserDetailsService;
import jakarta.servlet.ServletException;

@ExtendWith(MockitoExtension.class)
class JwtFilterTest {

    @Mock
    private JwtUtil jwtUtil;

    @Mock
    private CustomUserDetailsService userDetailsService;

    @InjectMocks
    private JwtFilter jwtFilter;

    private MockHttpServletRequest request;
    private MockHttpServletResponse response;
    private MockFilterChain filterChain;

    private static final String TOKEN = "token-prueba";
    private static final String USERNAME = "usuario";


    @BeforeEach
    void setUp() {
        request = new MockHttpServletRequest();
        response = new MockHttpServletResponse();
        filterChain = new MockFilterChain();
        SecurityContextHolder.clearContext();
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }



    @Test
    void doFilterSinTokenContinuaCadena() throws ServletException, IOException {
        jwtFilter.doFilter(request, response, filterChain);
        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verifyNoInteractions(jwtUtil, userDetailsService);
    }

    @Test
    void doFilterConHeaderIncorrectoContinuaCadena() throws ServletException, IOException {
        request.addHeader(Constants.HEADER_AUTHORIZATION_KEY, "Basic token-prueba");
        jwtFilter.doFilter(request, response, filterChain);

        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verifyNoInteractions(jwtUtil, userDetailsService);
    }

    @Test
    void doFilterConTokenValidoAutenticaUsuario() throws ServletException, IOException {
        UserDetails userDetails = User.withUsername(USERNAME).password("password").roles("USER").build();

        request.addHeader(
            Constants.HEADER_AUTHORIZATION_KEY,
            Constants.TOKEN_BEARER_PREFIX + TOKEN
        );

        when(jwtUtil.extractUsername(TOKEN)).thenReturn(USERNAME);
        when(userDetailsService.loadUserByUsername(USERNAME)).thenReturn(userDetails);
        when(jwtUtil.isValid(TOKEN, USERNAME)).thenReturn(true);
        jwtFilter.doFilter(request, response, filterChain);

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        assertNotNull(authentication);
        assertEquals(USERNAME, authentication.getName());
        assertTrue(authentication.isAuthenticated());
        assertTrue(authentication.getAuthorities().stream().anyMatch(authority -> authority.getAuthority().equals("ROLE_USER")));
        verify(userDetailsService).loadUserByUsername(USERNAME);
    }

    @Test
    void doFilterConTokenInvalidoNoAutenticaUsuario() throws ServletException, IOException {
        UserDetails userDetails = User.withUsername(USERNAME).password("password").roles("USER").build();

        request.addHeader(
            Constants.HEADER_AUTHORIZATION_KEY,
            Constants.TOKEN_BEARER_PREFIX + TOKEN
        );

        when(jwtUtil.extractUsername(TOKEN)).thenReturn(USERNAME);
        when(userDetailsService.loadUserByUsername(USERNAME)).thenReturn(userDetails);
        when(jwtUtil.isValid(TOKEN, USERNAME)).thenReturn(false);
        jwtFilter.doFilter(request, response, filterChain);
        assertNull(SecurityContextHolder.getContext().getAuthentication());
    }

    @Test
    void doFilterConUsuarioDeshabilitadoNoAutentica() throws ServletException, IOException {
        UserDetails userDetails = User.withUsername(USERNAME).password("password").roles("USER").disabled(true).build();

        request.addHeader(
            Constants.HEADER_AUTHORIZATION_KEY,
            Constants.TOKEN_BEARER_PREFIX + TOKEN
        );

        when(jwtUtil.extractUsername(TOKEN)).thenReturn(USERNAME);
        when(userDetailsService.loadUserByUsername(USERNAME)).thenReturn(userDetails);
        when(jwtUtil.isValid(TOKEN, USERNAME)).thenReturn(true);
        jwtFilter.doFilter(request, response, filterChain);
        assertNull(SecurityContextHolder.getContext().getAuthentication());
    }

    @Test
    void doFilterConErrorLimpiaContexto() throws ServletException, IOException {
        SecurityContextHolder.getContext().setAuthentication(
            new UsernamePasswordAuthenticationToken(USERNAME, null)
        );

        request.addHeader(
            Constants.HEADER_AUTHORIZATION_KEY,
            Constants.TOKEN_BEARER_PREFIX + TOKEN
        );

        when(jwtUtil.extractUsername(TOKEN)).thenThrow(new RuntimeException("Token inválido"));
        jwtFilter.doFilter(request, response, filterChain);
        assertNull(SecurityContextHolder.getContext().getAuthentication());
    }

    @Test
    void doFilterConAutenticacionExistenteNoVuelveAAutenticar() throws ServletException, IOException {
        Authentication authentication = new UsernamePasswordAuthenticationToken(USERNAME, null);

        SecurityContextHolder.getContext().setAuthentication(authentication);
        request.addHeader(
            Constants.HEADER_AUTHORIZATION_KEY,
            Constants.TOKEN_BEARER_PREFIX + TOKEN
        );

        when(jwtUtil.extractUsername(TOKEN)).thenReturn(USERNAME);
        jwtFilter.doFilter(request, response, filterChain);
        assertSame(authentication, SecurityContextHolder.getContext().getAuthentication());
        verifyNoInteractions(userDetailsService);
    }
    
}
