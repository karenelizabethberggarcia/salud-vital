package saludvital.modelo;

import java.time.LocalDate;
import java.time.LocalTime;

public record SinCita(
        int numAtencion,
        int numTurno,
        LocalDate fecha,
        LocalTime horaLlegada,
        String idPaciente,
        String nombrePaciente,
        String idMedico,
        String nombreMedico,
        String tipoConsulta,
        String estado
) {}