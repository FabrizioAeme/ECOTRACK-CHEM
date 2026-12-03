package com.example.ecotrackchem.repository;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.example.ecotrackchem.model.Usuario;
import com.example.ecotrackchem.util.RolUsuario;

public interface UsuarioRepository extends JpaRepository<Usuario, Integer> {

    Optional<Usuario> findByCorreo(String correo);

    boolean existsByCorreoAndIdNot(String correo, Integer id);

    long countByRol(RolUsuario rol);

    @Query("""
            SELECT u FROM Usuario u
            WHERE (:rol IS NULL OR u.rol = :rol)
              AND (:buscar = ''
                   OR LOWER(CONCAT(u.nombres, ' ', u.apellidos)) LIKE CONCAT('%', :buscar, '%')
                   OR LOWER(u.correo) LIKE CONCAT('%', :buscar, '%'))
            """)
    Page<Usuario> buscar(@Param("buscar") String buscar, @Param("rol") RolUsuario rol, Pageable pageable);
}
