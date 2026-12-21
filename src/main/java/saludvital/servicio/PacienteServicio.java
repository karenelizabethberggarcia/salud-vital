package saludvital.servicio;

import saludvital.dao.PacienteDAO;
import saludvital.modelo.Paciente;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.Optional;
import java.util.Set;

/**
 * Reglas de negocio de pacientes. Aqui no hay SQL: se validan los datos ANTES de ir a la base
 * para dar mensajes claros al usuario. Las restricciones de la base (CHECK, FK, UNIQUE) siguen
 * siendo la ultima defensa; estas validaciones las reflejan.
 *
 * Las validaciones fallidas lanzan IllegalArgumentException con el mensaje para el usuario.
 */
public class PacienteServicio {

    private static final Set<String> TIPOS_DOCUMENTO = Set.of("CC", "TI", "CE", "PA", "RC");

    private final PacienteDAO pacienteDAO = new PacienteDAO();

    public void registrar(Paciente p) throws SQLException {
        validar(p);

        if (pacienteDAO.buscarPorDocumento(p.nIdentificacion()).isPresent()) {
            throw new IllegalArgumentException("Ya existe un paciente con el documento " + p.nIdentificacion() + ".");
        }
        if (!esVacio(p.nIdAcudiente())
                && pacienteDAO.buscarPorDocumento(p.nIdAcudiente()).isEmpty()) {
            throw new IllegalArgumentException(
                    "El acudiente " + p.nIdAcudiente() + " no está registrado como paciente. Regístralo primero.");
        }
        pacienteDAO.registrar(p);
    }

    public Optional<Paciente> buscar(String documento) throws SQLException {
        if (esVacio(documento)) {
            throw new IllegalArgumentException("Escribe el número de documento a buscar.");
        }
        return pacienteDAO.buscarPorDocumento(documento.trim());
    }

    /** Validaciones que no necesitan la base de datos. Public static para poder probarlas solas. */
    public static void validar(Paciente p) {
        if (esVacio(p.nIdentificacion())) {
            throw new IllegalArgumentException("El número de documento es obligatorio.");
        }
        if (p.nIdentificacion().length() > 20) {
            throw new IllegalArgumentException("El documento no puede pasar de 20 caracteres.");
        }
        if (p.tDocumento() == null || !TIPOS_DOCUMENTO.contains(p.tDocumento())) {
            throw new IllegalArgumentException("Elige un tipo de documento válido.");
        }
        if (esVacio(p.nombres()) || p.nombres().length() > 80) {
            throw new IllegalArgumentException("Los nombres son obligatorios (máximo 80 caracteres).");
        }
        if (esVacio(p.apellidos()) || p.apellidos().length() > 80) {
            throw new IllegalArgumentException("Los apellidos son obligatorios (máximo 80 caracteres).");
        }
        if (p.fNacimiento() == null) {
            throw new IllegalArgumentException("La fecha de nacimiento es obligatoria.");
        }
        if (p.fNacimiento().isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("La fecha de nacimiento no puede ser futura.");
        }
        if (!esVacio(p.correo())
                && (!p.correo().contains("@") || p.correo().contains(" ") || p.correo().length() > 100)) {
            throw new IllegalArgumentException("El correo no tiene un formato válido.");
        }
        if (p.calle() != null && p.calle().length() > 100) {
            throw new IllegalArgumentException("La calle no puede pasar de 100 caracteres.");
        }
        if (p.ciudad() != null && p.ciudad().length() > 60) {
            throw new IllegalArgumentException("La ciudad no puede pasar de 60 caracteres.");
        }
        for (String telefono : p.telefonos()) {
            if (telefono.length() > 20) {
                throw new IllegalArgumentException("El teléfono " + telefono + " pasa de 20 caracteres.");
            }
        }
        if (p.nIdentificacion().equals(p.nIdAcudiente())) {
            throw new IllegalArgumentException("Un paciente no puede ser su propio acudiente.");
        }
    }

    private static boolean esVacio(String s) {
        return s == null || s.isBlank();
    }
}
