package com.jempe.admin.service;

import com.jempe.admin.entity.*;
import com.jempe.admin.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Pantalla de cuentas del ADMIN. Solo maneja datos de ACCESO
 * (usuario, rol, activo, a quien pertenece). Ningun dato de salud.
 */
@Service
@RequiredArgsConstructor
public class UsuarioAdminService {

    private final UsuarioRepository usuarioRepo;
    private final PadreTutorRepository padreRepo;
    private final AtletaRepository atletaRepo;
    private final EntrenadorRepository entrenadorRepo;

    public record UsuarioVista(Long id, String username, Rol rol, boolean activo,
                               String vinculadoA, String correo) { }

    /** Persona registrada por el club que todavia no tiene cuenta. */
    public record PersonaSinCuenta(Long id, String nombre, String detalle,
                                   boolean puedeInvitar, String motivo) { }

    @Transactional(readOnly = true)
    public List<UsuarioVista> listarUsuarios() {
        return usuarioRepo.findAllByOrderByRolAscUsernameAsc().stream()
                .map(u -> new UsuarioVista(u.getId(), u.getUsername(), u.getRol(),
                        Boolean.TRUE.equals(u.getActivo()), vinculadoA(u), u.getCorreo()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<PersonaSinCuenta> padresSinCuenta() {
        return padreRepo.findAll().stream()
                .filter(p -> !usuarioRepo.existsByPadreTutorId(p.getId()))
                .map(p -> new PersonaSinCuenta(p.getId(), p.getNombre() + " " + p.getApellido(),
                        textoCorreo(p.getCorreo()), true, ""))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<PersonaSinCuenta> atletasSinCuenta() {
        return atletaRepo.findAll().stream()
                .filter(a -> !usuarioRepo.existsByAtletaId(a.getId()))
                .map(this::atletaSinCuenta)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<PersonaSinCuenta> entrenadoresSinCuenta() {
        return entrenadorRepo.findAll().stream()
                .filter(e -> !usuarioRepo.existsByEntrenadorId(e.getId()))
                .map(e -> new PersonaSinCuenta(e.getId(), e.getNombre() + " " + e.getApellido(),
                        textoCorreo(e.getCorreo()), true, ""))
                .toList();
    }

    @Transactional
    public void cambiarEstado(Long usuarioId, boolean activo, String quienLoHace) {
        Usuario u = usuarioRepo.findById(usuarioId)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado."));
        if (!activo && u.getUsername().equalsIgnoreCase(quienLoHace)) {
            throw new IllegalStateException("No puedes desactivar tu propia cuenta.");
        }
        u.setActivo(activo);
    }

    private PersonaSinCuenta atletaSinCuenta(Atleta a) {
        String nombre = a.getNombre() + " " + a.getApellido();
        boolean menor = ReglasCuenta.esMenorDeEdad(a.getFechaNacimiento());
        PadreTutor padre = a.getPadreTutor();
        if (!menor) {
            return new PersonaSinCuenta(a.getId(), nombre, "Mayor de edad", true, "");
        }
        if (padre == null) {
            return new PersonaSinCuenta(a.getId(), nombre, "Menor de edad", false,
                    "Registra primero a su padre/tutor");
        }
        if (!Boolean.TRUE.equals(padre.getConsentimientoDatos())) {
            return new PersonaSinCuenta(a.getId(), nombre, "Menor de edad", false,
                    "Falta el consentimiento de " + padre.getNombre() + " " + padre.getApellido());
        }
        return new PersonaSinCuenta(a.getId(), nombre, "Menor de edad · consentimiento OK", true, "");
    }

    private String vinculadoA(Usuario u) {
        if (u.getAtleta() != null)     return "Atleta: " + u.getAtleta().getNombre() + " " + u.getAtleta().getApellido();
        if (u.getPadreTutor() != null) return "Padre/Tutor: " + u.getPadreTutor().getNombre() + " " + u.getPadreTutor().getApellido();
        if (u.getEntrenador() != null) return "Entrenador: " + u.getEntrenador().getNombre() + " " + u.getEntrenador().getApellido();
        return "—";
    }

    private String textoCorreo(String correo) {
        return (correo == null || correo.isBlank()) ? "Sin correo (comparte el enlace a mano)" : correo;
    }
}
