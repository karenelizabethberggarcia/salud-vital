package saludvital.dao;

import saludvital.db.Conexion;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class ReportesDAO {

    /** Verifica si existe el paciente para mostrar un error claro si no existe. */
    public boolean existePaciente(String idPaciente) throws SQLException {
        final String sql = "SELECT 1 FROM public.paciente WHERE n_identificacion = ?";
        try (Connection con = Conexion.obtener();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, idPaciente);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    /** Reporte 1: Informe de citas de un paciente (filtros opcionales por fechas y estado). */
    public List<Object[]> citasDePaciente(String idPaciente, LocalDate desde, LocalDate hasta, String estado)
            throws SQLException {
        final String sql = """
                SELECT
                    a.num_atencion,
                    a.fecha,
                    c.h_programada,
                    CONCAT(pm.nombres, ' ', pm.apellidos) AS medico,
                    tc.nombre AS tipo_consulta,
                    a.estado
                FROM public.atencion a
                INNER JOIN public.cita c ON a.num_atencion = c.num_atencion
                INNER JOIN public.persona pm ON a.n_id_medico = pm.n_identificacion
                INNER JOIN public.tipo_consulta tc ON a.cod_tipo = tc.cod_tipo
                WHERE a.n_id_paciente = ?
                  AND (?::date IS NULL OR a.fecha >= ?::date)
                  AND (?::date IS NULL OR a.fecha <= ?::date)
                  AND (?::varchar IS NULL OR a.estado = ?::varchar)
                ORDER BY a.fecha DESC, c.h_programada DESC""";

        List<Object[]> filas = new ArrayList<>();
        try (Connection con = Conexion.obtener();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, idPaciente);

            if (desde == null) {
                ps.setNull(2, Types.DATE);
                ps.setNull(3, Types.DATE);
            } else {
                ps.setDate(2, Date.valueOf(desde));
                ps.setDate(3, Date.valueOf(desde));
            }

            if (hasta == null) {
                ps.setNull(4, Types.DATE);
                ps.setNull(5, Types.DATE);
            } else {
                ps.setDate(4, Date.valueOf(hasta));
                ps.setDate(5, Date.valueOf(hasta));
            }

            if (estado == null || estado.isBlank()) {
                ps.setNull(6, Types.VARCHAR);
                ps.setNull(7, Types.VARCHAR);
            } else {
                ps.setString(6, estado);
                ps.setString(7, estado);
            }

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    filas.add(new Object[]{
                            rs.getInt("num_atencion"),
                            rs.getDate("fecha"),
                            rs.getTime("h_programada"),
                            rs.getString("medico"),
                            rs.getString("tipo_consulta"),
                            rs.getString("estado")
                    });
                }
            }
        }
        return filas;
    }

    /** Reporte 2: Consolidado mensual de ingresos por servicios adicionales. */
    public List<Object[]> consolidadoServicios(int mes, int anio) throws SQLException {
        final String sql = """
            SELECT
                sa.nombre AS servicio,
                ts.nombre AS tipo_servicio,
                COALESCE(SUM(CASE WHEN f.num_factura IS NOT NULL THEN ca.cantidad * sa.costo_unitario ELSE 0 END), 0) AS total_recaudado
            FROM public.srv_adicional sa
            INNER JOIN public.tipo_servicio ts ON sa.cod_tipo_servicio = ts.cod_tipo_servicio
            LEFT JOIN public.cargo ca ON sa.cod_servicio = ca.cod_servicio
            LEFT JOIN public.factura f ON ca.num_factura = f.num_factura
                AND EXTRACT(MONTH FROM f.f_emision) = ?
                AND EXTRACT(YEAR FROM f.f_emision) = ?
            GROUP BY sa.cod_servicio, sa.nombre, ts.nombre
            ORDER BY total_recaudado DESC, sa.nombre""";

        List<Object[]> filas = new ArrayList<>();
        try (Connection con = Conexion.obtener();
                PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, mes);
            ps.setInt(2, anio);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    filas.add(new Object[]{
                            rs.getString("servicio"),
                            rs.getString("tipo_servicio"),
                            rs.getBigDecimal("total_recaudado")
                    });
                }
            }
        }
        return filas;
    }

    /** Reporte 3: Tasa de cancelación de citas por especialidad. */
    public List<Object[]> tasaCancelacion(LocalDate desde, LocalDate hasta) throws SQLException {
        final String sql = """
                SELECT
                    e.nombre AS especialidad,
                    COUNT(c.num_atencion) AS total_citas,
                    COUNT(c.num_atencion) FILTER (WHERE a.estado = 'cancelada') AS canceladas,
                    CASE
                        WHEN COUNT(c.num_atencion) = 0 THEN 0
                        ELSE ROUND(
                            (COUNT(c.num_atencion) FILTER (WHERE a.estado = 'cancelada')::numeric
                             / COUNT(c.num_atencion)) * 100, 2
                        )
                    END AS tasa_cancelacion_pct
                FROM public.cita c
                INNER JOIN public.atencion a ON c.num_atencion = a.num_atencion
                INNER JOIN public.medico m ON a.n_id_medico = m.n_identificacion
                INNER JOIN public.especialidad e ON m.cod_especialidad = e.cod_especialidad
                WHERE a.fecha BETWEEN ?::date AND ?::date
                GROUP BY e.cod_especialidad, e.nombre
                ORDER BY tasa_cancelacion_pct DESC""";

        List<Object[]> filas = new ArrayList<>();
        try (Connection con = Conexion.obtener();
                PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(desde));
            ps.setDate(2, Date.valueOf(hasta));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    filas.add(new Object[]{
                            rs.getString("especialidad"),
                            rs.getInt("total_citas"),
                            rs.getInt("canceladas"),
                            rs.getBigDecimal("tasa_cancelacion_pct") + " %"
                    });
                }
            }
        }
        return filas;
    }
}