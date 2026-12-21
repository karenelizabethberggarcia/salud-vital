package saludvital.modelo;

import java.time.LocalTime;

public class MedicoDisponible {
    private final String nIdentificacion;
    private final String nombreCompleto;
    private final String rMedico;
    private final String especialidad;
    private final int diaSemana;
    private final LocalTime hInicio;
    private final LocalTime hFin;

    public MedicoDisponible(String nIdentificacion, String nombreCompleto, String rMedico,
                            String especialidad, int diaSemana, LocalTime hInicio, LocalTime hFin) {
        this.nIdentificacion = nIdentificacion;
        this.nombreCompleto = nombreCompleto;
        this.rMedico = rMedico;
        this.especialidad = especialidad;
        this.diaSemana = diaSemana;
        this.hInicio = hInicio;
        this.hFin = hFin;
    }

    public String getnIdentificacion() { return nIdentificacion; }
    public String getNombreCompleto() { return nombreCompleto; }
    public String getrMedico() { return rMedico; }
    public String getEspecialidad() { return especialidad; }
    public int getDiaSemana() { return diaSemana; }
    public LocalTime gethInicio() { return hInicio; }
    public LocalTime gethFin() { return hFin; }
}