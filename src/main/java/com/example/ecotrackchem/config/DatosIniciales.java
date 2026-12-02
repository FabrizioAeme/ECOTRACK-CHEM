package com.example.ecotrackchem.config;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.example.ecotrackchem.model.InsumoQuimico;
import com.example.ecotrackchem.model.Lote;
import com.example.ecotrackchem.model.ResiduoIndustrial;
import com.example.ecotrackchem.model.Usuario;
import com.example.ecotrackchem.repository.InsumoQuimicoRepository;
import com.example.ecotrackchem.repository.LoteRepository;
import com.example.ecotrackchem.repository.ResiduoIndustrialRepository;
import com.example.ecotrackchem.repository.UsuarioRepository;
import com.example.ecotrackchem.util.DisposicionFinal;
import com.example.ecotrackchem.util.EstadoLote;
import com.example.ecotrackchem.util.NivelPeligrosidad;
import com.example.ecotrackchem.util.RolUsuario;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class DatosIniciales implements CommandLineRunner {

    private final UsuarioRepository usuarioRepository;
    private final InsumoQuimicoRepository insumoRepository;
    private final LoteRepository loteRepository;
    private final ResiduoIndustrialRepository residuoRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${application.datos-demo:false}")
    private boolean datosDemo;

    @Override
    @Transactional
    public void run(String... args) {
        Usuario admin = crearUsuario("Admin", "EcoTrackChem", "admin@ecotrackchem.com", "password123",
                RolUsuario.ADMINISTRADOR);
        crearInsumo("7732-18-5", "Agua desionizada", "99.90", NivelPeligrosidad.NEUTRO, "500.00");

        if (!datosDemo || loteRepository.count() > 0) {
            return;
        }

        Usuario operador = crearUsuario("Ana", "Torres", "operador@ecotrackchem.com", "operador123",
                RolUsuario.OPERADOR_LABORATORIO);
        crearUsuario("Luis", "Quispe", "auditor@ecotrackchem.com", "auditor123", RolUsuario.AUDITOR_AMBIENTAL);

        InsumoQuimico acetona = crearInsumo("67-64-1", "Acetona industrial", "99.50", NivelPeligrosidad.INFLAMABLE, "250.00");
        InsumoQuimico sulfurico = crearInsumo("7664-93-9", "Ácido sulfúrico", "98.00", NivelPeligrosidad.CORROSIVO, "120.00");
        crearInsumo("1310-73-2", "Hidróxido de sodio", "97.50", NivelPeligrosidad.CORROSIVO, "80.00");
        InsumoQuimico metanol = crearInsumo("67-56-1", "Metanol", "99.80", NivelPeligrosidad.TOXICO, "60.00");
        InsumoQuimico etanol = crearInsumo("64-17-5", "Etanol", "96.00", NivelPeligrosidad.INFLAMABLE, "300.00");
        crearInsumo("7647-01-0", "Ácido clorhídrico", "37.00", NivelPeligrosidad.CORROSIVO, "90.00");
        crearInsumo("108-88-3", "Tolueno", "99.50", NivelPeligrosidad.INFLAMABLE, "45.00");
        crearInsumo("7722-84-1", "Peróxido de hidrógeno", "50.00", NivelPeligrosidad.CORROSIVO, "70.00");
        crearInsumo("67-63-0", "Alcohol isopropílico", "99.70", NivelPeligrosidad.INFLAMABLE, "150.00");
        crearInsumo("7647-14-5", "Cloruro de sodio", "99.00", NivelPeligrosidad.NEUTRO, "400.00");
        crearInsumo("50-00-0", "Formaldehído", "37.00", NivelPeligrosidad.TOXICO, "25.00");
        crearInsumo("56-81-5", "Glicerina", "99.50", NivelPeligrosidad.NEUTRO, "200.00");

        Lote lote1 = crearLote("LOT-2026-001", 40, "800.00", EstadoLote.AUDITADO, operador, acetona);
        Lote lote2 = crearLote("LOT-2026-002", 25, "650.00", EstadoLote.FINALIZADO, operador, sulfurico);
        crearLote("LOT-2026-003", 12, "500.00", EstadoLote.EN_PROCESO, admin, etanol);
        Lote lote4 = crearLote("LOT-2026-004", 5, "950.00", EstadoLote.EN_PROCESO, operador, metanol);

        crearResiduo("Solvente gastado", "120.00", DisposicionFinal.RECICLADO_REUSO, false, lote1);
        crearResiduo("Ácido diluido", "40.00", DisposicionFinal.NEUTRALIZADO, false, lote2);
        crearResiduo("Lodos con metanol", "30.00", DisposicionFinal.RECOGIDA_ESPECIAL, true, lote4);
    }

    private Usuario crearUsuario(String nombres, String apellidos, String correo, String clave, RolUsuario rol) {
        return usuarioRepository.findByCorreo(correo)
                .orElseGet(() -> usuarioRepository.save(Usuario.builder()
                        .nombres(nombres)
                        .apellidos(apellidos)
                        .correo(correo)
                        .clave(passwordEncoder.encode(clave))
                        .rol(rol)
                        .build()));
    }

    private InsumoQuimico crearInsumo(String codigoCas, String nombre, String pureza, NivelPeligrosidad nivel,
            String stock) {
        return insumoRepository.findByCodigoCas(codigoCas)
                .orElseGet(() -> insumoRepository.save(InsumoQuimico.builder()
                        .codigoCas(codigoCas)
                        .nombre(nombre)
                        .nivelPureza(new BigDecimal(pureza))
                        .nivelPeligrosidad(nivel)
                        .stockDisponible(new BigDecimal(stock))
                        .build()));
    }

    private Lote crearLote(String codigo, int diasAtras, String volumen, EstadoLote estado, Usuario usuario,
            InsumoQuimico insumo) {
        return loteRepository.save(Lote.builder()
                .codigoLote(codigo)
                .fechaFabricacion(LocalDate.now().minusDays(diasAtras))
                .volumenProducido(new BigDecimal(volumen))
                .estado(estado)
                .usuario(usuario)
                .insumoPrincipal(insumo)
                .build());
    }

    private void crearResiduo(String tipo, String volumen, DisposicionFinal disposicion, boolean certificado,
            Lote lote) {
        residuoRepository.save(ResiduoIndustrial.builder()
                .tipoResiduo(tipo)
                .volumenLitros(new BigDecimal(volumen))
                .disposicionFinal(disposicion)
                .requiereCertificado(certificado)
                .lote(lote)
                .build());
    }
}
