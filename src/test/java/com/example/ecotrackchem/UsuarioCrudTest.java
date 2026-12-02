package com.example.ecotrackchem;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

class UsuarioCrudTest extends ApiTestBase {

    private String token;
    private String adminId;

    @BeforeEach
    void iniciarSesion() throws Exception {
        token = loginAdmin();
        adminId = extraer(mvc.perform(get("/api/v1/usuarios/me").header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andReturn().getResponse().getContentAsString(), "id");
    }

    private ResultActions enviar(String metodo, String url, String json) throws Exception {
        var builder = switch (metodo) {
            case "POST" -> post(url);
            case "PUT" -> put(url);
            default -> throw new IllegalArgumentException(metodo);
        };
        return mvc.perform(builder.header(HttpHeaders.AUTHORIZATION, bearer(token))
                .contentType(MediaType.APPLICATION_JSON)
                .content(json));
    }

    private String usuarioJson(String nombres, String correo, String clave, String rol) {
        String valorClave = clave == null ? "null" : "\"" + clave + "\"";
        return """
                {"nombres":"%s","apellidos":"Prueba","correo":"%s","clave":%s,"rol":"%s"}
                """.formatted(nombres, correo, valorClave, rol);
    }

    private String crearUsuario(String correo, String rol) throws Exception {
        return extraer(enviar("POST", "/api/v1/usuarios", usuarioJson("Carla", correo, "clave123", rol))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString(), "id");
    }

    private String correoUnico() {
        return "usuario" + siguiente() + "@ecotrackchem.com";
    }

    @Test
    @DisplayName("CP24 - El administrador registra un usuario con rol y este puede iniciar sesion")
    void crearUsuarioConRol() throws Exception {
        String correo = correoUnico();
        enviar("POST", "/api/v1/usuarios", usuarioJson("Carla", correo, "clave123", "AUDITOR_AMBIENTAL"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.correo").value(correo))
                .andExpect(jsonPath("$.rol").value("AUDITOR_AMBIENTAL"))
                .andExpect(jsonPath("$.clave").doesNotExist());
        login(correo, "clave123");
    }

    @Test
    @DisplayName("CP25 - Registrar usuario sin clave o con datos invalidos responde 400")
    void crearUsuarioInvalido() throws Exception {
        enviar("POST", "/api/v1/usuarios", usuarioJson("Carla", correoUnico(), null, "OPERADOR_LABORATORIO"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error", containsString("clave es obligatoria")));
        enviar("POST", "/api/v1/usuarios", usuarioJson("", "no-es-correo", "abc", "OPERADOR_LABORATORIO"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.nombres").exists())
                .andExpect(jsonPath("$.details.correo").exists())
                .andExpect(jsonPath("$.details.clave").exists());
    }

    @Test
    @DisplayName("CP26 - No se permite registrar dos usuarios con el mismo correo (409)")
    void correoDuplicado() throws Exception {
        enviar("POST", "/api/v1/usuarios", usuarioJson("Otro", "admin@ecotrackchem.com", "clave123", "OPERADOR_LABORATORIO"))
                .andExpect(status().isConflict());
    }

    @Test
    @DisplayName("CP27 - El listado paginado de usuarios filtra por rol y texto")
    void usuariosPaginados() throws Exception {
        String nombre = "Auditora" + siguiente();
        enviar("POST", "/api/v1/usuarios", usuarioJson(nombre, correoUnico(), "clave123", "AUDITOR_AMBIENTAL"))
                .andExpect(status().isCreated());

        mvc.perform(get("/api/v1/usuarios/paginado")
                .param("buscar", nombre)
                .param("rol", "AUDITOR_AMBIENTAL")
                .param("tamanio", "5")
                .header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElementos").value(1))
                .andExpect(jsonPath("$.contenido[*].rol", everyItem(is("AUDITOR_AMBIENTAL"))));
    }

    @Test
    @DisplayName("CP28 - Actualizar sin clave conserva la clave actual y cambia el rol")
    void actualizarSinClave() throws Exception {
        String correo = correoUnico();
        String id = crearUsuario(correo, "OPERADOR_LABORATORIO");

        enviar("PUT", "/api/v1/usuarios/" + id, usuarioJson("Carla Editada", correo, null, "AUDITOR_AMBIENTAL"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombres").value("Carla Editada"))
                .andExpect(jsonPath("$.rol").value("AUDITOR_AMBIENTAL"));
        login(correo, "clave123");
    }

    @Test
    @DisplayName("CP29 - El administrador no puede eliminarse ni quitarse su propio rol (409)")
    void reglasSobreCuentaPropia() throws Exception {
        mvc.perform(delete("/api/v1/usuarios/" + adminId).header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isConflict());
        enviar("PUT", "/api/v1/usuarios/" + adminId,
                usuarioJson("Admin", "admin@ecotrackchem.com", null, "OPERADOR_LABORATORIO"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error", containsString("administrador")));
    }

    @Test
    @DisplayName("CP30 - No se elimina un usuario con lotes; sin lotes responde 204")
    void eliminarUsuario() throws Exception {
        String conLotes = crearUsuario(correoUnico(), "OPERADOR_LABORATORIO");
        String insumoId = extraer(enviar("POST", "/api/v1/insumos", """
                {"codigoCas":"%s","nombre":"Insumo usuario %d","nivelPureza":97,"nivelPeligrosidad":"CORROSIVO","stockDisponible":50}
                """.formatted(codigoCasUnico(), siguiente()))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString(), "id");
        enviar("POST", "/api/v1/lotes", """
                {"codigoLote":"LOT-US-%d","fechaFabricacion":"%s","volumenProducido":100,"estado":"EN_PROCESO","usuarioId":%s,"insumoId":%s}
                """.formatted(siguiente(), LocalDate.now(), conLotes, insumoId))
                .andExpect(status().isCreated());

        mvc.perform(delete("/api/v1/usuarios/" + conLotes).header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error", containsString("lote")));

        String sinLotes = crearUsuario(correoUnico(), "AUDITOR_AMBIENTAL");
        mvc.perform(delete("/api/v1/usuarios/" + sinLotes).header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/usuarios/" + sinLotes).header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("CP31 - Un operador no puede registrar ni eliminar usuarios (403)")
    void operadorSinPermisos() throws Exception {
        String operador = crearOperador();
        mvc.perform(post("/api/v1/usuarios")
                .header(HttpHeaders.AUTHORIZATION, bearer(operador))
                .contentType(MediaType.APPLICATION_JSON)
                .content(usuarioJson("Intruso", correoUnico(), "clave123", "ADMINISTRADOR")))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/api/v1/usuarios/" + adminId).header(HttpHeaders.AUTHORIZATION, bearer(operador)))
                .andExpect(status().isForbidden());
    }
}
