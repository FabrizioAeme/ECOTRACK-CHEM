package com.example.ecotrackchem.service;

import java.util.List;
import java.util.Set;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.ecotrackchem.dto.PaginaResponse;
import com.example.ecotrackchem.dto.UsuarioRequest;
import com.example.ecotrackchem.dto.UsuarioResponse;
import com.example.ecotrackchem.exception.BusinessRuleException;
import com.example.ecotrackchem.exception.InvalidRequestException;
import com.example.ecotrackchem.exception.ResourceNotFoundException;
import com.example.ecotrackchem.mapper.UsuarioMapper;
import com.example.ecotrackchem.model.Usuario;
import com.example.ecotrackchem.repository.LoteRepository;
import com.example.ecotrackchem.repository.UsuarioRepository;
import com.example.ecotrackchem.util.PaginacionUtil;
import com.example.ecotrackchem.util.RolUsuario;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class UsuarioService implements UserDetailsService {

    public static final Set<String> CAMPOS_ORDEN = Set.of("id", "nombres", "apellidos", "correo", "rol");

    private final UsuarioRepository repository;
    private final LoteRepository loteRepository;
    private final UsuarioMapper mapper;
    private final PasswordEncoder passwordEncoder;

    @Override
    public UserDetails loadUserByUsername(String correo) throws UsernameNotFoundException {
        return repository.findByCorreo(correo.trim().toLowerCase())
                .orElseThrow(() -> new UsernameNotFoundException("Usuario no encontrado: " + correo));
    }

    @Transactional(readOnly = true)
    public List<UsuarioResponse> getAllUsuarios() {
        return repository.findAll(Sort.by("nombres", "apellidos")).stream()
                .map(mapper::toDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public PaginaResponse<UsuarioResponse> getPagina(String buscar, RolUsuario rol, int pagina, int tamanio,
            String ordenarPor, String direccion) {
        Pageable pageable = PaginacionUtil.crear(pagina, tamanio, ordenarPor, direccion, CAMPOS_ORDEN);
        return PaginaResponse.desde(
                repository.buscar(PaginacionUtil.normalizarBusqueda(buscar), rol, pageable),
                mapper::toDto);
    }

    @Transactional(readOnly = true)
    public UsuarioResponse getUsuarioById(Integer id) {
        return mapper.toDto(buscar(id));
    }

    @Transactional
    public UsuarioResponse create(UsuarioRequest request) {
        String correo = normalizarCorreo(request.correo());
        if (repository.findByCorreo(correo).isPresent()) {
            throw new BusinessRuleException("Ya existe un usuario registrado con el correo " + correo);
        }
        if (request.clave() == null || request.clave().isBlank()) {
            throw new InvalidRequestException("La clave es obligatoria para registrar un usuario");
        }
        Usuario usuario = Usuario.builder()
                .nombres(request.nombres().trim())
                .apellidos(request.apellidos().trim())
                .correo(correo)
                .clave(passwordEncoder.encode(request.clave()))
                .rol(request.rol())
                .build();
        return mapper.toDto(repository.save(usuario));
    }

    @Transactional
    public UsuarioResponse update(Integer id, UsuarioRequest request) {
        Usuario usuario = buscar(id);
        String correo = normalizarCorreo(request.correo());
        if (repository.existsByCorreoAndIdNot(correo, id)) {
            throw new BusinessRuleException("Ya existe otro usuario registrado con el correo " + correo);
        }
        boolean pierdeAdministrador = usuario.getRol() == RolUsuario.ADMINISTRADOR
                && request.rol() != RolUsuario.ADMINISTRADOR;
        if (pierdeAdministrador && esUsuarioActual(usuario)) {
            throw new BusinessRuleException("No puedes quitarte el rol de administrador a ti mismo");
        }
        if (pierdeAdministrador && repository.countByRol(RolUsuario.ADMINISTRADOR) <= 1) {
            throw new BusinessRuleException("El sistema debe conservar al menos un administrador");
        }

        usuario.setNombres(request.nombres().trim());
        usuario.setApellidos(request.apellidos().trim());
        usuario.setCorreo(correo);
        usuario.setRol(request.rol());
        if (request.clave() != null && !request.clave().isBlank()) {
            usuario.setClave(passwordEncoder.encode(request.clave()));
        }
        return mapper.toDto(repository.save(usuario));
    }

    @Transactional
    public void delete(Integer id) {
        Usuario usuario = buscar(id);
        if (esUsuarioActual(usuario)) {
            throw new BusinessRuleException("No puedes eliminar tu propia cuenta");
        }
        if (usuario.getRol() == RolUsuario.ADMINISTRADOR && repository.countByRol(RolUsuario.ADMINISTRADOR) <= 1) {
            throw new BusinessRuleException("El sistema debe conservar al menos un administrador");
        }
        long lotes = loteRepository.countByUsuarioId(id);
        if (lotes > 0) {
            throw new BusinessRuleException("No se puede eliminar a " + usuario.getNombres() + " "
                    + usuario.getApellidos() + " porque autorizo " + lotes + " lote(s) de produccion");
        }
        repository.delete(usuario);
    }

    public UsuarioResponse getPerfil() {
        return mapper.toDto(getUsuarioActual());
    }

    public Usuario getUsuarioActual() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof Usuario usuario)) {
            throw new AuthenticationCredentialsNotFoundException("No hay un usuario autenticado");
        }
        return usuario;
    }

    public boolean tieneRol(RolUsuario... roles) {
        RolUsuario actual = getUsuarioActual().getRol();
        for (RolUsuario rol : roles) {
            if (rol == actual) {
                return true;
            }
        }
        return false;
    }

    private boolean esUsuarioActual(Usuario usuario) {
        return getUsuarioActual().getId().equals(usuario.getId());
    }

    private String normalizarCorreo(String correo) {
        return correo.trim().toLowerCase();
    }

    private Usuario buscar(Integer id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado con id " + id));
    }
}
