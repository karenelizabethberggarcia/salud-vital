package saludvital.modelo;

import java.time.LocalDate;
import java.util.List;

/**
 * Un paciente completo: sus datos de PERSONA, sus telefonos (TELEFONO_PERSONA) y sus datos de PACIENTE.
 * codAseguradora, nit y nIdAcudiente pueden ser null (relaciones opcionales).
 */
public record Paciente(
        String nIdentificacion,
        String tDocumento,
        String nombres,
        String apellidos,
        LocalDate fNacimiento,
        String correo,
        String calle,
        String ciudad,
        List<String> telefonos,
        LocalDate fRegistro,
        int codCategoria,
        Integer codAseguradora,
        String nit,
        String nIdAcudiente) {
}
