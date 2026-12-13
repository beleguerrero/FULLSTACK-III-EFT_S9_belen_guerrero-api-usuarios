package cl.duoc.mi_foro_usuarios.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import cl.duoc.mi_foro_usuarios.dto.UsuarioRequestDTO;
import cl.duoc.mi_foro_usuarios.dto.UsuarioRequestOptionalDTO;
import cl.duoc.mi_foro_usuarios.dto.UsuarioResponseDTO;
import cl.duoc.mi_foro_usuarios.service.ApiResponse;
import cl.duoc.mi_foro_usuarios.service.UsuarioService;
import jakarta.servlet.http.HttpServletRequest;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;

@ExtendWith(MockitoExtension.class)
class UsuarioControllerTest {

    private MockMvc mockMvc;

    @Mock
    private UsuarioService service;

    @InjectMocks
    private UsuarioController controller;

    private static final Long USUARIO_ID = 1L;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

    @Test
    void getUsuarios_DebeRetornarOk() throws Exception {
        doReturn(new ApiResponse<List<UsuarioResponseDTO>>(
            HttpStatus.OK,
            List.of()
        )).when(service).getUsuarios();

        mockMvc.perform(get("/api/mi-foro/usuarios")).andExpect(status().isOk()).andExpect(content().json("[]"));
    }



    @Test
    void getUsuario_DebeRetornarOk() throws Exception {
        doReturn(new ApiResponse<>(
            HttpStatus.OK,
            "Usuario encontrado"
        )).when(service).getUsuarioById(
            eq(USUARIO_ID),
            any(HttpServletRequest.class)
        );

        mockMvc.perform(get("/api/mi-foro/usuarios/{id}", USUARIO_ID)).andExpect(status().isOk()).andExpect(content().string("Usuario encontrado"));
    }

    @Test
    void getUsuario_NoExiste_DebeRetornarNotFound() throws Exception {
        doReturn(new ApiResponse<>(
            HttpStatus.NOT_FOUND,
            List.of("Usuario no encontrado")
        )).when(service).getUsuarioById(
            eq(USUARIO_ID),
            any(HttpServletRequest.class)
        );

        mockMvc.perform(get("/api/mi-foro/usuarios/{id}", USUARIO_ID)).andExpect(status().isNotFound()).andExpect(content().json("[\"Usuario no encontrado\"]"));
    }



    @Test
    void doUsuario_DebeRetornarCreated() throws Exception {
        doReturn(new ApiResponse<>(
            HttpStatus.CREATED,
            "Usuario creado correctamente"
        )).when(service).doUsuario(any(UsuarioRequestDTO.class));

        mockMvc.perform(post("/api/mi-foro/usuarios")
            .contentType("application/json")
            .content("""
                {
                    "usuario": "nuevo",
                    "password": "123456",
                    "nombre": "Nuevo Usuario",
                    "correo": "nuevo@test.cl",
                    "tipoUsuarioId": 1
                }
                """))
        .andExpect(status().isCreated())
        .andExpect(content().string("Usuario creado correctamente"));
    }

    @Test
    void doUsuario_DatosInvalidos_DebeRetornarBadRequest() throws Exception {
        doReturn(new ApiResponse<>(
            HttpStatus.BAD_REQUEST,
            List.of("El usuario ya está registrado")
        )).when(service).doUsuario(any(UsuarioRequestDTO.class));

        mockMvc.perform(post("/api/mi-foro/usuarios")
            .contentType("application/json")
            .content("""
                {
                    "usuario": "nuevo",
                    "password": "123456",
                    "nombre": "Nuevo Usuario",
                    "correo": "nuevo@test.cl",
                    "tipoUsuarioId": 1
                }
                """))
        .andExpect(status().isBadRequest())
        .andExpect(content().json("[\"El usuario ya está registrado\"]"));
    }



    @Test
    void setUsuario_DebeRetornarOk() throws Exception {
        doReturn(new ApiResponse<>(
            HttpStatus.OK,
            "Usuario actualizado correctamente"
        )).when(service).setUsuario(
            eq(USUARIO_ID),
            any(UsuarioRequestOptionalDTO.class),
            any(HttpServletRequest.class)
        );

        mockMvc.perform(put("/api/mi-foro/usuarios/{id}", USUARIO_ID)
            .contentType("application/json")
            .content("""
                {
                    "nombre": "Nombre actualizado"
                }
                """))
        .andExpect(status().isOk())
        .andExpect(content().string("Usuario actualizado correctamente"));
    }

    @Test
    void setUsuario_NoExiste_DebeRetornarNotFound() throws Exception {
        doReturn(new ApiResponse<>(
            HttpStatus.NOT_FOUND,
            List.of("Usuario no encontrado")
        )).when(service).setUsuario(
            eq(USUARIO_ID),
            any(UsuarioRequestOptionalDTO.class),
            any(HttpServletRequest.class)
        );

        mockMvc.perform(put("/api/mi-foro/usuarios/{id}", USUARIO_ID)
            .contentType("application/json")
            .content("""
                {
                    "nombre": "Nombre actualizado"
                }
                """))
        .andExpect(status().isNotFound())
        .andExpect(content().json("[\"Usuario no encontrado\"]"));
    }

    @Test
    void setUsuario_SinPermisos_DebeRetornarForbidden() throws Exception {
        doReturn(new ApiResponse<>(
            HttpStatus.FORBIDDEN,
            List.of("No tienes permiso para modificar este usuario")
        )).when(service).setUsuario(
            eq(USUARIO_ID),
            any(UsuarioRequestOptionalDTO.class),
            any(HttpServletRequest.class)
        );

        mockMvc.perform(put("/api/mi-foro/usuarios/{id}", USUARIO_ID)
            .contentType("application/json")
            .content("""
                {
                    "nombre": "Nombre actualizado"
                }
                """))
        .andExpect(status().isForbidden())
        .andExpect(content().json(
            "[\"No tienes permiso para modificar este usuario\"]"
        ));
    }



    @Test
    void deleteUsuario_DebeRetornarOk() throws Exception {
        doReturn(new ApiResponse<>(
            HttpStatus.OK,
            List.of("Usuario eliminado")
        )).when(service).deletedUsuario(USUARIO_ID);

        mockMvc.perform(delete("/api/mi-foro/usuarios/{id}", USUARIO_ID)).andExpect(status().isOk()).andExpect(content().json("[\"Usuario eliminado\"]"));
    }

    @Test
    void deleteUsuario_NoExiste_DebeRetornarNotFound() throws Exception {
        doReturn(new ApiResponse<>(
            HttpStatus.NOT_FOUND,
            List.of("Usuario no encontrado")
        )).when(service).deletedUsuario(USUARIO_ID);

        mockMvc.perform(delete("/api/mi-foro/usuarios/{id}", USUARIO_ID)).andExpect(status().isNotFound()).andExpect(content().json("[\"Usuario no encontrado\"]"));
    }

}
