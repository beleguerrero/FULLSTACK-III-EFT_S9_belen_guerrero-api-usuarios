package cl.duoc.mi_foro_usuarios.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import cl.duoc.mi_foro_usuarios.entity.TipoUsuarioEntity;
import cl.duoc.mi_foro_usuarios.entity.UsuarioEntity;
import cl.duoc.mi_foro_usuarios.repository.UsuarioRepository;

@ExtendWith(MockitoExtension.class)
class CustomUserDetailsServiceTest {
    
    @Mock
    private UsuarioRepository usuarioRepository;

    @InjectMocks
    private CustomUserDetailsService service;

    private UsuarioEntity usuario;
    private TipoUsuarioEntity tipoUsuario;

    @BeforeEach
    void setUp() {
        tipoUsuario = new TipoUsuarioEntity();
        tipoUsuario.setNombre("USER");
        tipoUsuario.setActivo(1);

        usuario = new UsuarioEntity();
        usuario.setUsuario("belen");
        usuario.setPassword("password-codificada");
        usuario.setActivo(1);
        usuario.setTipoUsuario(tipoUsuario);
    }


    @Test
    void loadUserByUsername_UsuarioActivo_DebeRetornarUserDetails() {
        when(usuarioRepository.findByUsuario("belen")).thenReturn(Optional.of(usuario));

        UserDetails respuesta = service.loadUserByUsername("belen");

        assertNotNull(respuesta);
        assertEquals("belen", respuesta.getUsername());
        assertEquals("password-codificada", respuesta.getPassword());
        assertTrue(respuesta.isEnabled());
        assertTrue(respuesta.getAuthorities().stream().anyMatch(authority -> authority.getAuthority().equals("ROLE_USER")));
        verify(usuarioRepository).findByUsuario("belen");
    }



    @Test
    void loadUserByUsername_UsuarioNoExiste_DebeLanzarExcepcion() {
        when(usuarioRepository.findByUsuario("desconocido")).thenReturn(Optional.empty());

        UsernameNotFoundException excepcion = assertThrows(
            UsernameNotFoundException.class,
            () -> service.loadUserByUsername("desconocido")
        );

        assertEquals("Usuario no encontrado", excepcion.getMessage());
    }



    @Test
    void loadUserByUsername_UsuarioDesactivado_DebeRetornarDeshabilitado() {
        usuario.setActivo(0);
        when(usuarioRepository.findByUsuario("belen")).thenReturn(Optional.of(usuario));

        UserDetails respuesta = service.loadUserByUsername("belen");
        assertFalse(respuesta.isEnabled());
    }



    @Test
    void loadUserByUsername_TipoUsuarioDesactivado_DebeRetornarDeshabilitado() {
        tipoUsuario.setActivo(0);
        when(usuarioRepository.findByUsuario("belen")).thenReturn(Optional.of(usuario));

        UserDetails respuesta = service.loadUserByUsername("belen");
        assertFalse(respuesta.isEnabled());
    }

}
