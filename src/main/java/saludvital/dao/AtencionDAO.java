package saludvital.dao;

import saludvital.db.Conexion;
import saludvital.modelo.CitaResumen;

import java.sql.*;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

public class AtencionDAO {

    /**
     * Lista las citas de una fecha específica (o todas si quieres mostrar historial).
     */
    public List<CitaResumen> listarCitasPorFecha(LocalDate fecha) throws SQLException {

        final String sql = """
        SELECT
            A.NUM_ATENCION,
            A.FECHA,
            C.H_PROGRAMADA,
            A.N_ID_PACIENTE,
            CONCAT(PP.NOMBRES, ' ', PP.APELLIDOS) AS NOMBRE_PACIENTE,
            A.N_ID_MEDICO,
            CONCAT(PM.NOMBRES, ' ', PM.APELLIDOS) AS NOMBRE_MEDICO,
            TC.NOMBRE AS TIPO_CONSULTA,
            A.ESTADO
        FROM
            PUBLIC.CITA C
            INNER JOIN PUBLIC.ATENCION A ON C.NUM_ATENCION = A.NUM_ATENCION
            INNER JOIN PUBLIC.PACIENTE PA ON A.N_ID_PACIENTE = PA.N_IDENTIFICACION
            INNER JOIN PUBLIC.PERSONA PP ON PA.N_IDENTIFICACION = PP.N_IDENTIFICACION
            INNER JOIN PUBLIC.MEDICO M ON A.N_ID_MEDICO = M.N_IDENTIFICACION
            INNER JOIN PUBLIC.PERSONA PM ON M.N_IDENTIFICACION = PM.N_IDENTIFICACION
            INNER JOIN PUBLIC.TIPO_CONSULTA TC ON A.COD_TIPO = TC.COD_TIPO
        WHERE
            A.FECHA = ?
        ORDER BY
            C.H_PROGRAMADA,
            A.NUM_ATENCION""";

        List<CitaResumen> lista = new ArrayList<>();
        try (Connection con = Conexion.obtener();
            PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(fecha));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(new CitaResumen(
                        rs.getInt("num_atencion"),
                        rs.getDate("fecha").toLocalDate(),
                        rs.getTime("h_programada").toLocalTime(),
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

    /**
     * Agenda una cita usando una transacción (inserta en ATENCION y luego en CITA).
     */
    public void agendarCita(int numAtencion, LocalDate fecha, LocalTime hora,
                            String idPaciente, String idMedico, int codTipo) throws SQLException {

        final String sqlAtencion = """ 
            INSERT INTO
                ATENCION (
                    NUM_ATENCION,
                    FECHA,
                    ESTADO,
                    N_ID_PACIENTE,
                    N_ID_MEDICO,
                    COD_TIPO
                )
                                                    
            VALUES
                (?, ?, 'programada', ?, ?, ?)""";

        final String sqlCita = """ 
            INSERT INTO
                CITA (
                    NUM_ATENCION,
                    H_PROGRAMADA
                )
                                                    
            VALUES
                (?, ?)""";
        try (Connection con = Conexion.obtener()) {
            con.setAutoCommit(false);
            try (PreparedStatement ps1 = con.prepareStatement(sqlAtencion);
                PreparedStatement ps2 = con.prepareStatement(sqlCita)) {

                ps1.setInt(1, numAtencion);
                ps1.setDate(2, Date.valueOf(fecha));
                ps1.setString(3, idPaciente);
                ps1.setString(4, idMedico);
                ps1.setInt(5, codTipo);
                ps1.executeUpdate();

                ps2.setInt(1, numAtencion);
                ps2.setTime(2, Time.valueOf(hora));
                ps2.executeUpdate();

                con.commit();
            } catch (SQLException ex) {
                con.rollback();
                throw ex;
            }
        }

        final String sqlValidarEnCurso = """
            SELECT num_atencion
            FROM public.atencion
            WHERE n_id_paciente = (SELECT n_id_paciente FROM public.atencion WHERE num_atencion = ?)
                AND estado = 'en curso'
                AND num_atencion <> ?
            LIMIT 1""";

        try (PreparedStatement psVal = Conexion.obtener().prepareStatement(sqlValidarEnCurso)) {
            psVal.setInt(1, numAtencion);
            psVal.setInt(2, numAtencion);
            try (ResultSet rs = psVal.executeQuery()) {
                if (rs.next()) {
                    throw new IllegalStateException(
                            "El paciente ya tiene la atención #" + rs.getInt("num_atencion") + " en curso.");
                }
            }
        }
                            }

    /**
     * Registra la llegada del paciente cambiando el estado a 'en curso'.
     */
    public void registrarLlegada(int numAtencion) throws SQLException {
        final String sql = """
            UPDATE ATENCION
            SET
                ESTADO = 'en curso'
            WHERE
                NUM_ATENCION = ?
                AND ESTADO = 'programada'
            """;

        try (Connection con = Conexion.obtener();
            PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, numAtencion);
            int filas = ps.executeUpdate();
            if (filas == 0) {
                throw new SQLException("La cita no existe o no está en estado 'programada'.");
            }
        }
    }

    /**
     * Cancela una cita registrando fecha, motivo y cambiando el estado a 'cancelada'.
     */
    public void cancelarCita(int numAtencion, String motivo) throws SQLException {
        final String sqlAtencion = """
            UPDATE ATENCION
            SET
                ESTADO = 'cancelada'
            WHERE
                NUM_ATENCION = ?
                AND ESTADO = 'programada'  """;

        final String sqlCita = """
            UPDATE CITA
            SET 
                f_cancelacion = CURRENT_DATE, 
                mot_cancelacion = ?
            WHERE 
                num_atencion = ?
            """;

        try (Connection con = Conexion.obtener()) {
            con.setAutoCommit(false);
            try (PreparedStatement ps1 = con.prepareStatement(sqlAtencion);
                    PreparedStatement ps2 = con.prepareStatement(sqlCita)) {

                ps1.setInt(1, numAtencion);
                if (ps1.executeUpdate() == 0) {
                    throw new SQLException("Solo se pueden cancelar citas en estado 'programada'.");
                }

                ps2.setString(1, motivo);
                ps2.setInt(2, numAtencion);
                ps2.executeUpdate();

                con.commit();
            } catch (SQLException ex) {
                con.rollback();
                throw ex;
            }
        }
    }
}
