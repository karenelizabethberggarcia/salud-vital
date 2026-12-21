package saludvital.modelo;

import java.time.LocalDate;
import java.time.LocalTime;

public class CitaResumen {
    private final int numAtencion;
    private final LocalDate fecha;
    private final LocalTime hora;
    private final String idPaciente;
    private final String nombrePaciente;
    private final String idMedico;
    private final String nombreMedico;
    private final String tipoConsulta;
    private final String estado;

    public CitaResumen(int numAtencion, LocalDate fecha, LocalTime hora,
                       String idPaciente, String nombrePaciente,
                       String idMedico, String nombreMedico,
                       String tipoConsulta, String estado) {
        this.numAtencion = numAtencion;
        this.fecha = fecha;
        this.hora = hora;
        this.idPaciente = idPaciente;
        this.nombrePaciente = nombrePaciente;
        this.idMedico = idMedico;
        this.nombreMedico = nombreMedico;
        this.tipoConsulta = tipoConsulta;
        this.estado = estado;
    }

    public int getNumAtencion() { return numAtencion; }
    public LocalDate getFecha() { return fecha; }
    public LocalTime getHora() { return hora; }
    public String getIdPaciente() { return idPaciente; }
    public String getNombrePaciente() { return nombrePaciente; }
    public String getIdMedico() { return idMedico; }
    public String getNombreMedico() { return nombreMedico; }
    public String getTipoConsulta() { return tipoConsulta; }
    public String getEstado() { return estado; }
}