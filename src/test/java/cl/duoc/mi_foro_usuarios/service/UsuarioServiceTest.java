package cl.duoc.mi_foro_usuarios.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.crypto.password.PasswordEncoder;

import cl.duoc.mi_foro_usuarios.Constants;
import cl.duoc.mi_foro_usuarios.dto.LoginRequestDTO;
import cl.duoc.mi_foro_usuarios.dto.LoginResponseDTO;
import cl.duoc.mi_foro_usuarios.dto.UsuarioRequestDTO;
import cl.duoc.mi_foro_usuarios.dto.UsuarioRequestOptionalDTO;
import cl.duoc.mi_foro_usuarios.dto.UsuarioResponseDTO;
import cl.duoc.mi_foro_usuarios.entity.TipoUsuarioEntity;
import cl.duoc.mi_foro_usuarios.entity.UsuarioEntity;
import cl.duoc.mi_foro_usuarios.jwt.JwtUtil;
import cl.duoc.mi_foro_usuarios.repository.TipoUsuarioRespository;
import cl.duoc.mi_foro_usuarios.repository.UsuarioRepository;
import jakarta.servlet.http.HttpServletRequest;

@ExtendWith(MockitoExtension.class)
class UsuarioServiceTest {

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private TipoUsuarioRespository tipoUsuarioRespository;

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private JwtUtil jwtUtil;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private HttpServletRequest httpRequest;

    @Mock
    private Authentication authentication;

    @InjectMocks
    private UsuarioService service;

    private static final Long USUARIO_ID = 1L;
    private static final Long OTRO_USUARIO_ID = 2L;
    private static final Long TIPO_ID = 1L;
    private static final String TOKEN = "token-prueba";

    private UsuarioEntity usuario;
    private TipoUsuarioEntity tipoUsuario;


    @BeforeEach
    void setUp() {
        tipoUsuario = new TipoUsuarioEntity();
        tipoUsuario.setId(TIPO_ID);

        usuario = new UsuarioEntity();
        usuario.setId(USUARIO_ID);
        usuario.setUsuario("belen");
        usuario.setPassword("password-codificada");
        usuario.setNombre("Belén");
        usuario.setCorreo("belen@test.cl");
        usuario.setFecha(LocalDateTime.now());
        usuario.setTipoUsuario(tipoUsuario);
        usuario.setActivo(1);
    }

    private void configurarToken(Long usuarioId, String rol) {
        when(httpRequest.getHeader(Constants.HEADER_AUTHORIZATION_KEY))
            .thenReturn(Constants.TOKEN_BEARER_PREFIX + TOKEN);

        when(jwtUtil.extractRole(TOKEN)).thenReturn(rol);
        when(jwtUtil.extractUserId(TOKEN)).thenReturn(usuarioId);
    }

    private UsuarioRequestDTO crearRequest() {
        UsuarioRequestDTO request = new UsuarioRequestDTO();
        request.setUsuario("nuevo");
        request.setPassword("123456");
        request.setNombre("Nuevo Usuario");
        request.setCorreo("nuevo@test.cl");
        request.setTipoUsuarioId(TIPO_ID);
        return request;
    }


    @Test
    void getUsuarios_DebeRetornarLista() {
        when(usuarioRepository.findAll()).thenReturn(List.of(usuario));
        ApiResponse<List<UsuarioResponseDTO>> respuesta = service.getUsuarios();

        assertEquals(HttpStatus.OK, respuesta.getEstado());
        assertEquals(1, respuesta.getRespuesta().size());
        assertEquals("belen", respuesta.getRespuesta().get(0).getUsuario());
    }

    @Test
    void getUsuarios_ListaVacia_DebeRetornarListaVacia() {
        when(usuarioRepository.findAll()).thenReturn(List.of());
        ApiResponse<List<UsuarioResponseDTO>> respuesta = service.getUsuarios();

        assertEquals(HttpStatus.OK, respuesta.getEstado());
        assertTrue(respuesta.getRespuesta().isEmpty());
    }



    @Test
    void getUsuarioById_Admin_DebeRetornarUsuario() {
        configurarToken(OTRO_USUARIO_ID, "ROLE_ADMIN");

        when(usuarioRepository.findById(USUARIO_ID)).thenReturn(Optional.of(usuario));
        ApiResponse<?> respuesta = service.getUsuarioById(USUARIO_ID, httpRequest);

        assertEquals(HttpStatus.OK, respuesta.getEstado());
        verify(usuarioRepository).findById(USUARIO_ID);
    }

    @Test
    void getUsuarioById_MismoUsuario_DebeRetornarUsuario() {
        configurarToken(USUARIO_ID, "ROLE_USER");
        when(usuarioRepository.findById(USUARIO_ID)).thenReturn(Optional.of(usuario));

        ApiResponse<?> respuesta = service.getUsuarioById(USUARIO_ID, httpRequest);
        assertEquals(HttpStatus.OK, respuesta.getEstado());
    }

    @Test
    void getUsuarioById_OtroUsuario_DebeRetornarForbidden() {
        configurarToken(OTRO_USUARIO_ID, "ROLE_USER");
        ApiResponse<?> respuesta = service.getUsuarioById(USUARIO_ID, httpRequest);

        assertEquals(HttpStatus.FORBIDDEN, respuesta.getEstado());
        verify(usuarioRepository, never()).findById(anyLong());
    }

    @Test
    void getUsuarioById_NoExiste_DebeRetornarNotFound() {
        configurarToken(USUARIO_ID, "ROLE_USER");
        when(usuarioRepository.findById(USUARIO_ID)).thenReturn(Optional.empty());

        ApiResponse<?> respuesta = service.getUsuarioById(USUARIO_ID, httpRequest);
        assertEquals(HttpStatus.NOT_FOUND, respuesta.getEstado());
    }



    @Test
    void doUsuario_DatosValidos_DebeCrearUsuario() {
        UsuarioRequestDTO request = crearRequest();

        when(usuarioRepository.existsByUsuario("nuevo")).thenReturn(false);
        when(tipoUsuarioRespository.findById(TIPO_ID)).thenReturn(Optional.of(tipoUsuario));
        when(passwordEncoder.encode("123456")).thenReturn("password-codificada");
        when(usuarioRepository.save(any(UsuarioEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ApiResponse<?> respuesta = service.doUsuario(request);
        assertEquals(HttpStatus.CREATED, respuesta.getEstado());
        verify(passwordEncoder).encode("123456");
        verify(usuarioRepository).save(any(UsuarioEntity.class));
    }

    @Test
    void doUsuario_UsuarioDuplicado_DebeRetornarBadRequest() {
        UsuarioRequestDTO request = crearRequest();

        when(usuarioRepository.existsByUsuario("nuevo")).thenReturn(true);
        when(tipoUsuarioRespository.findById(TIPO_ID)).thenReturn(Optional.of(tipoUsuario));

        ApiResponse<?> respuesta = service.doUsuario(request);
        assertEquals(HttpStatus.BAD_REQUEST, respuesta.getEstado());
        verify(usuarioRepository, never()).save(any());
    }

    @Test
    void doUsuario_TipoUsuarioNoExiste_DebeRetornarBadRequest() {
        UsuarioRequestDTO request = crearRequest();

        when(usuarioRepository.existsByUsuario("nuevo")).thenReturn(false);
        when(tipoUsuarioRespository.findById(TIPO_ID)).thenReturn(Optional.empty());

        ApiResponse<?> respuesta = service.doUsuario(request);
        assertEquals(HttpStatus.BAD_REQUEST, respuesta.getEstado());
        verify(usuarioRepository, never()).save(any());
    }

    @Test
    void doUsuario_CamposVacios_DebeRetornarBadRequest() {
        UsuarioRequestDTO request = crearRequest();
        request.setUsuario("");
        request.setPassword("");
        request.setNombre("");
        request.setCorreo("");

        when(tipoUsuarioRespository.findById(TIPO_ID)).thenReturn(Optional.of(tipoUsuario));

        ApiResponse<?> respuesta = service.doUsuario(request);
        assertEquals(HttpStatus.BAD_REQUEST, respuesta.getEstado());
        verify(usuarioRepository, never()).save(any());
    }



    @Test
    void setUsuario_Admin_DebeActualizarUsuario() {
        configurarToken(OTRO_USUARIO_ID, "ROLE_ADMIN");

        UsuarioRequestOptionalDTO request = new UsuarioRequestOptionalDTO();
        request.setNombre("Nombre actualizado");

        when(usuarioRepository.findById(USUARIO_ID)).thenReturn(Optional.of(usuario));
        when(usuarioRepository.save(any(UsuarioEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ApiResponse<?> respuesta = service.setUsuario(USUARIO_ID, request, httpRequest);
        assertEquals(HttpStatus.OK, respuesta.getEstado());
        assertEquals("Nombre actualizado", usuario.getNombre());
        verify(usuarioRepository).save(usuario);
    }

    @Test
    void setUsuario_MismoUsuario_DebeActualizarUsuario() {
        configurarToken(USUARIO_ID, "ROLE_USER");

        UsuarioRequestOptionalDTO request = new UsuarioRequestOptionalDTO();
        request.setCorreo("actualizado@test.cl");

        when(usuarioRepository.findById(USUARIO_ID)).thenReturn(Optional.of(usuario));
        when(usuarioRepository.save(any(UsuarioEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ApiResponse<?> respuesta = service.setUsuario(USUARIO_ID, request, httpRequest);
        assertEquals(HttpStatus.OK, respuesta.getEstado());
        assertEquals("actualizado@test.cl", usuario.getCorreo());
    }

    @Test
    void setUsuario_OtroUsuario_DebeRetornarForbidden() {
        configurarToken(OTRO_USUARIO_ID, "ROLE_USER");

        UsuarioRequestOptionalDTO request = new UsuarioRequestOptionalDTO();
        request.setNombre("Nombre actualizado");

        ApiResponse<?> respuesta = service.setUsuario(USUARIO_ID, request, httpRequest);
        assertEquals(HttpStatus.FORBIDDEN, respuesta.getEstado());
        verify(usuarioRepository, never()).findById(anyLong());
    }

    @Test
    void setUsuario_SinDatos_DebeRetornarConflict() {
        configurarToken(USUARIO_ID, "ROLE_USER");

        UsuarioRequestOptionalDTO request = new UsuarioRequestOptionalDTO();
        ApiResponse<?> respuesta = service.setUsuario(USUARIO_ID, request, httpRequest);
        assertEquals(HttpStatus.CONFLICT, respuesta.getEstado());
        verify(usuarioRepository, never()).findById(anyLong());
    }

    @Test
    void setUsuario_NoExiste_DebeRetornarNotFound() {
        configurarToken(USUARIO_ID, "ROLE_USER");

        UsuarioRequestOptionalDTO request = new UsuarioRequestOptionalDTO();
        request.setNombre("Nombre actualizado");

        when(usuarioRepository.findById(USUARIO_ID)).thenReturn(Optional.empty());

        ApiResponse<?> respuesta = service.setUsuario(USUARIO_ID, request, httpRequest);
        assertEquals(HttpStatus.NOT_FOUND, respuesta.getEstado());
    }

    @Test
    void setUsuario_TipoUsuarioNoExiste_DebeRetornarBadRequest() {
        configurarToken(USUARIO_ID, "ROLE_USER");

        UsuarioRequestOptionalDTO request = new UsuarioRequestOptionalDTO();
        request.setTipoUsuarioId(99L);

        when(usuarioRepository.findById(USUARIO_ID)).thenReturn(Optional.of(usuario));
        when(tipoUsuarioRespository.findById(99L)).thenReturn(Optional.empty());

        ApiResponse<?> respuesta = service.setUsuario(USUARIO_ID, request, httpRequest);
        assertEquals(HttpStatus.BAD_REQUEST, respuesta.getEstado());
        verify(usuarioRepository, never()).save(any());
    }

    @Test
    void setUsuario_ActualizarPassword_DebeCodificarPassword() {
        configurarToken(USUARIO_ID, "ROLE_USER");

        UsuarioRequestOptionalDTO request = new UsuarioRequestOptionalDTO();
        request.setPassword("nueva123");

        when(usuarioRepository.findById(USUARIO_ID)).thenReturn(Optional.of(usuario));
        when(passwordEncoder.encode("nueva123")).thenReturn("nueva-password-codificada");
        when(usuarioRepository.save(any(UsuarioEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ApiResponse<?> respuesta = service.setUsuario(USUARIO_ID, request, httpRequest);
        assertEquals(HttpStatus.OK, respuesta.getEstado());
        assertEquals("nueva-password-codificada", usuario.getPassword());
    }

    @Test
    void setUsuario_DesactivarUsuario_DebeActualizarActivo() {
        configurarToken(USUARIO_ID, "ROLE_USER");

        UsuarioRequestOptionalDTO request = new UsuarioRequestOptionalDTO();
        request.setActivo(false);

        when(usuarioRepository.findById(USUARIO_ID)).thenReturn(Optional.of(usuario));
        when(usuarioRepository.save(any(UsuarioEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ApiResponse<?> respuesta = service.setUsuario(USUARIO_ID, request, httpRequest);
        assertEquals(HttpStatus.OK, respuesta.getEstado());
        assertEquals(0, usuario.getActivo());
    }



    @Test
    void deletedUsuario_DebeEliminarUsuario() {
        when(usuarioRepository.findById(USUARIO_ID)).thenReturn(Optional.of(usuario));

        ApiResponse<?> respuesta = service.deletedUsuario(USUARIO_ID);
        assertEquals(HttpStatus.OK, respuesta.getEstado());
        verify(usuarioRepository).deleteById(USUARIO_ID);
    }

    @Test
    void deletedUsuario_NoExiste_DebeRetornarNotFound() {
        when(usuarioRepository.findById(USUARIO_ID)).thenReturn(Optional.empty());

        ApiResponse<?> respuesta = service.deletedUsuario(USUARIO_ID);
        assertEquals(HttpStatus.NOT_FOUND, respuesta.getEstado());
        verify(usuarioRepository, never()).deleteById(anyLong());
    }



    @Test
    void login_CredencialesValidas_DebeGenerarToken() {
        LoginRequestDTO request = new LoginRequestDTO();
        request.setUsuario("belen");
        request.setPassword("123456");

        User userDetails = new User(
            "belen",
            "password-codificada",
            List.of(() -> "ROLE_USER")
        );

        when(authenticationManager.authenticate(any(
            UsernamePasswordAuthenticationToken.class
        ))).thenReturn(authentication);
        when(authentication.getPrincipal()).thenReturn(userDetails);
        when(usuarioRepository.findByUsuario("belen")).thenReturn(Optional.of(usuario));
        when(jwtUtil.generateToken(USUARIO_ID, "belen", "ROLE_USER")).thenReturn("jwt-generado");

        LoginResponseDTO respuesta = service.login(request);
        assertNotNull(respuesta);
        verify(authenticationManager).authenticate(any(UsernamePasswordAuthenticationToken.class));
        verify(jwtUtil).generateToken(USUARIO_ID, "belen", "ROLE_USER");
    }
    
}
