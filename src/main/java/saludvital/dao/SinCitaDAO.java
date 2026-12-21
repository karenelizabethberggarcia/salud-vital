package saludvital.dao;

import saludvital.db.Conexion;
import saludvital.modelo.SinCita;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Time;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

public class SinCitaDAO {

    //Médicos activos con horario en el día y hora indicados
    public List<String[]> listarMedicosDisponibles(int diaSemana, LocalTime hora) throws SQLException {
        final String sql = """
            SELECT
                M.N_IDENTIFICACION,
                CONCAT(P.NOMBRES, ' ', P.APELLIDOS) AS NOMBRE_MEDICO,
                E.NOMBRE AS ESPECIALIDAD,
                H.H_INICIO,
                H.H_FIN
            FROM
                PUBLIC.MEDICO M
                INNER JOIN PUBLIC.PERSONA P ON M.N_IDENTIFICACION = P.N_IDENTIFICACION
                INNER JOIN PUBLIC.ESPECIALIDAD E ON M.COD_ESPECIALIDAD = E.COD_ESPECIALIDAD
                INNER JOIN PUBLIC.H_MEDICO H ON M.N_IDENTIFICACION = H.N_IDENTIFICACION
            WHERE
                M.ESTADO = 'activo'
                AND H.DIA_SEMANA = ?
                AND ? BETWEEN H.H_INICIO AND H.H_FIN
            ORDER BY
                NOMBRE_MEDICO""";

        List<String[]> medicos = new ArrayList<>();
        try (Connection con = Conexion.obtener();
                PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, diaSemana);
            ps.setTime(2, Time.valueOf(hora));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    medicos.add(new String[]{
                            rs.getString("n_identificacion"),
                            rs.getString("nombre_medico"),
                            rs.getString("especialidad"),
                            rs.getTime("h_inicio").toString(),
                            rs.getTime("h_fin").toString()
                    });
                }
            }
        }
        return medicos;
    }

    /** Calcula el siguiente número de turno para la fecha. */
    public int siguienteTurno(LocalDate fecha) throws SQLException {
        final String sql = """
            SELECT
                COALESCE(MAX(SC.NUM_TURNO), 0) + 1
            FROM
                PUBLIC.SIN_CITA SC
                INNER JOIN PUBLIC.ATENCION A ON SC.NUM_ATENCION = A.NUM_ATENCION
            WHERE
                A.FECHA = ?""";
        try (Connection con = Conexion.obtener();
                PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(fecha));
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 1;
            }
        }
    }

    /** Criterio 2: Registra la atención y el turno (num_turno, hora_llegada, médico, tipo). */
    public void registrar(int numAtencion, int numTurno, LocalDate fecha, LocalTime horaLlegada,
                            String idPaciente, String idMedico, int codTipo) throws SQLException {
        final String sqlAtencion = """
            INSERT INTO
                PUBLIC.ATENCION (
                    NUM_ATENCION,
                    FECHA,
                    ESTADO,
                    N_ID_PACIENTE,
                    N_ID_MEDICO,
                    COD_TIPO
                )
            VALUES
                (?, ?, 'en curso', ?, ?, ?)""";

        final String sqlSinCita = """
            INSERT INTO
                PUBLIC.SIN_CITA (
                    NUM_ATENCION,
                    NUM_TURNO,
                    HORA_LLEGADA
                )
            VALUES
                (?, ?, ?)""";

        try (Connection con = Conexion.obtener()) {
            con.setAutoCommit(false);
            try {
                try (PreparedStatement ps = con.prepareStatement(sqlAtencion)) {
                    ps.setInt(1, numAtencion);
                    ps.setDate(2, Date.valueOf(fecha));
                    ps.setString(3, idPaciente);
                    ps.setString(4, idMedico);
                    ps.setInt(5, codTipo);
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = con.prepareStatement(sqlSinCita)) {
                    ps.setInt(1, numAtencion);
                    ps.setInt(2, numTurno);
                    ps.setTime(3, Time.valueOf(horaLlegada));
                    ps.executeUpdate();
                }
                con.commit();
            } catch (SQLException | RuntimeException e) {
                con.rollback();
                throw e;
            }
        }
    }

    public List<SinCita> listarPorFecha(LocalDate fecha) throws SQLException {
        final String sql = """
            SELECT
                A.NUM_ATENCION,
                SC.NUM_TURNO,
                A.FECHA,
                SC.HORA_LLEGADA,
                A.N_ID_PACIENTE,
                CONCAT(PP.NOMBRES, ' ', PP.APELLIDOS) AS NOMBRE_PACIENTE,
                A.N_ID_MEDICO,
                CONCAT(PM.NOMBRES, ' ', PM.APELLIDOS) AS NOMBRE_MEDICO,
                TC.NOMBRE AS TIPO_CONSULTA,
                A.ESTADO
            FROM
                PUBLIC.ATENCION A
                INNER JOIN PUBLIC.SIN_CITA SC ON A.NUM_ATENCION = SC.NUM_ATENCION
                INNER JOIN PUBLIC.PERSONA PP ON A.N_ID_PACIENTE = PP.N_IDENTIFICACION
                INNER JOIN PUBLIC.PERSONA PM ON A.N_ID_MEDICO = PM.N_IDENTIFICACION
                INNER JOIN PUBLIC.TIPO_CONSULTA TC ON A.COD_TIPO = TC.COD_TIPO
            WHERE
                A.FECHA = ?
            ORDER BY
                SC.NUM_TURNO""";

        List<SinCita> lista = new ArrayList<>();
        try (Connection con = Conexion.obtener();
                PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(fecha));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(new SinCita(
                            rs.getInt("num_atencion"),
                            rs.getInt("num_turno"),
                            rs.getDate("fecha").toLocalDate(),
                            rs.getTime("hora_llegada").toLocalTime(),
                            rs.getString("n_id_paciente"),
                            rs.getString("nombre_paciente"),
                            rs.getString("n_id_medico"),
                            rs.getString("nombre_medico"),
                            rs.getString("tipo_consulta"),
                            rs.getString("estado")
                    ));
                }
            }
        }
        return lista;
    }
}