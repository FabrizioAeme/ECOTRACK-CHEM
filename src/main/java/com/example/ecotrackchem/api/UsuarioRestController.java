package com.example.ecotrackchem.api;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.example.ecotrackchem.dto.PaginaResponse;
import com.example.ecotrackchem.dto.UsuarioRequest;
import com.example.ecotrackchem.dto.UsuarioResponse;
import com.example.ecotrackchem.service.UsuarioService;
import com.example.ecotrackchem.util.RolUsuario;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("api/v1/usuarios")
@RequiredArgsConstructor
@Tag(name = "Usuarios", description = "Gestion de cuentas y roles. Todo excepto /me requiere rol ADMINISTRADOR")
public class UsuarioRestController {

    private final UsuarioService service;

    @Operation(summary = "Perfil del usuario autenticado", description = "Disponible para cualquier rol")
    @ApiResponse(responseCode = "200", description = "Datos del usuario del token")
    @ApiResponse(responseCode = "401", description = "Token ausente, invalido o expirado")
    @GetMapping("/me")
    public ResponseEntity<UsuarioResponse> perfil() {
        return ResponseEntity.ok(service.getPerfil());
    }

    @Operation(summary = "Listar usuarios", description = "Solo ADMINISTRADOR. Lista completa usada en los combos")
    @ApiResponse(responseCode = "200", description = "Listado de usuarios")
    @ApiResponse(responseCode = "403", description = "El usuario no es administrador")
    @GetMapping
    public ResponseEntity<List<UsuarioResponse>> listar() {
        return ResponseEntity.ok(service.getAllUsuarios());
    }

    @Operation(summary = "Listar usuarios paginados", description = "Solo ADMINISTRADOR. Campos de orden permitidos: id, nombres, apellidos, correo, rol")
    @ApiResponse(responseCode = "200", description = "Pagina solicitada")
    @ApiResponse(responseCode = "400", description = "Parametros de paginacion invalidos")
    @ApiResponse(responseCode = "403", description = "El usuario no es administrador")
    @GetMapping("/paginado")
    public ResponseEntity<PaginaResponse<UsuarioResponse>> listarPaginado(
            @Parameter(description = "Texto a buscar en nombre, apellido o correo") @RequestParam(defaultValue = "") String buscar,
            @Parameter(description = "Filtra por rol") @RequestParam(required = false) RolUsuario rol,
            @Parameter(description = "Numero de pagina, empieza en 0") @RequestParam(defaultValue = "0") int pagina,
            @Parameter(description = "Registros por pagina (1 a 50)") @RequestParam(defaultValue = "10") int tamanio,
            @Parameter(description = "Campo por el que se ordena") @RequestParam(defaultValue = "nombres") String ordenarPor,
            @Parameter(description = "asc o desc") @RequestParam(defaultValue = "asc") String direccion) {
        return ResponseEntity.ok(service.getPagina(buscar, rol, pagina, tamanio, ordenarPor, direccion));
    }

    @Operation(summary = "Ver detalle de un usuario", description = "Solo ADMINISTRADOR")
    @ApiResponse(responseCode = "200", description = "Usuario encontrado")
    @ApiResponse(responseCode = "403", description = "El usuario no es administrador")
    @ApiResponse(responseCode = "404", description = "No existe un usuario con ese id")
    @GetMapping("/{id}")
    public ResponseEntity<UsuarioResponse> verDetalle(@PathVariable Integer id) {
        return ResponseEntity.ok(service.getUsuarioById(id));
    }

    @Operation(summary = "Registrar un usuario", description = "Solo ADMINISTRADOR. Permite asignar cualquier rol; la clave es obligatoria")
    @ApiResponse(responseCode = "201", description = "Usuario creado")
    @ApiResponse(responseCode = "400", description = "Datos invalidos")
    @ApiResponse(responseCode = "403", description = "El usuario no es administrador")
    @ApiResponse(responseCode = "409", description = "El correo ya esta registrado")
    @PostMapping
    public ResponseEntity<UsuarioResponse> crear(@Valid @RequestBody UsuarioRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(request));
    }

    @Operation(summary = "Actualizar un usuario", description = "Solo ADMINISTRADOR. Si la clave se envia vacia se conserva la actual")
    @ApiResponse(responseCode = "200", description = "Usuario actualizado")
    @ApiResponse(responseCode = "400", description = "Datos invalidos")
    @ApiResponse(responseCode = "403", description = "El usuario no es administrador")
    @ApiResponse(responseCode = "404", description = "No existe un usuario con ese id")
    @ApiResponse(responseCode = "409", description = "Correo repetido o se quedaria sin administradores")
    @PutMapping("/{id}")
    public ResponseEntity<UsuarioResponse> actualizar(@PathVariable Integer id, @Valid @RequestBody UsuarioRequest request) {
        return ResponseEntity.ok(service.update(id, request));
    }

    @Operation(summary = "Eliminar un usuario", description = "Solo ADMINISTRADOR. No se puede eliminar la cuenta propia ni un usuario con lotes")
    @ApiResponse(responseCode = "204", description = "Usuario eliminado")
    @ApiResponse(responseCode = "403", description = "El usuario no es administrador")
    @ApiResponse(responseCode = "404", description = "No existe un usuario con ese id")
    @ApiResponse(responseCode = "409", description = "Tiene lotes asociados o es la cuenta propia")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Integer id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
