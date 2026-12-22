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

    /** Reporte 4: Listado de servicios adicionales y especialidades (Dirección). */
    public List<Object[]> listarServiciosAdicionales() throws SQLException {
        final String sql = """
                SELECT sa.cod_servicio, sa.nombre, ts.nombre AS tipo_servicio, sa.costo_unitario
                FROM public.srv_adicional sa
                INNER JOIN public.tipo_servicio ts ON sa.cod_tipo_servicio = ts.cod_tipo_servicio
                ORDER BY ts.nombre, sa.nombre
                """;
        List<Object[]> filas = new ArrayList<>();
        try (Connection con = Conexion.obtener();
                PreparedStatement ps = con.prepareStatement(sql);
                ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                filas.add(new Object[]{
                        rs.getInt("cod_servicio"),
                        rs.getString("nombre"),
                        rs.getString("tipo_servicio"),
                        rs.getBigDecimal("costo_unitario")
                });
            }
        }
        return filas;
    }

    public List<Object[]> listarEspecialidades() throws SQLException {
        final String sql = """
                SELECT e.cod_especialidad, e.nombre, COUNT(m.n_identificacion) AS medicos_activos
                FROM public.especialidad e
                LEFT JOIN public.medico m
                        ON m.cod_especialidad = e.cod_especialidad
                        AND m.estado = 'activo'
                GROUP BY e.cod_especialidad, e.nombre
                ORDER BY e.nombre
                """;
        List<Object[]> filas = new ArrayList<>();
        try (Connection con = Conexion.obtener();
                PreparedStatement ps = con.prepareStatement(sql);
                ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                filas.add(new Object[]{
                        rs.getInt("cod_especialidad"),
                        rs.getString("nombre"),
                        rs.getInt("medicos_activos")
                });
            }
        }
        return filas;
    }

    /** Reporte 5: Porcentaje de ocupación de los médicos en un rango de fechas. */
    public List<Object[]> porcentajeOcupacionMedicos(LocalDate desde, LocalDate hasta) throws SQLException {
        final String sql = """
                SELECT
                    m.n_identificacion,
                    CONCAT(p.nombres, ' ', p.apellidos) AS medico,
                    e.nombre AS especialidad,
                    COUNT(a.num_atencion) AS total_atenciones,
                    COUNT(a.num_atencion) FILTER (WHERE a.estado = 'atendida') AS atendidas,
                    CASE
                        WHEN COUNT(a.num_atencion) = 0 THEN 0
                        ELSE ROUND(
                            (COUNT(a.num_atencion) FILTER (WHERE a.estado IN ('atendida', 'en curso', 'programada'))::numeric
                             / NULLIF(COUNT(a.num_atencion), 0)) * 100, 2
                        )
                    END AS ocupacion_pct
                FROM public.medico m
                INNER JOIN public.persona p ON m.n_identificacion = p.n_identificacion
                INNER JOIN public.especialidad e ON m.cod_especialidad = e.cod_especialidad
                LEFT JOIN public.atencion a
                        ON a.n_id_medico = m.n_identificacion
                        AND a.fecha BETWEEN ?::date AND ?::date
                WHERE m.estado = 'activo'
                GROUP BY m.n_identificacion, p.nombres, p.apellidos, e.nombre
                ORDER BY ocupacion_pct DESC, total_atenciones DESC
                """;
        List<Object[]> filas = new ArrayList<>();
        try (Connection con = Conexion.obtener();
                PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(desde));
            ps.setDate(2, Date.valueOf(hasta));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    filas.add(new Object[]{
                            rs.getString("medico"),
                            rs.getString("especialidad"),
                            rs.getInt("total_atenciones"),
                            rs.getInt("atendidas"),
                            rs.getBigDecimal("ocupacion_pct") + " %"
                    });
                }
            }
        }
        return filas;
    }

    /** Reporte 6: Servicios adicionales más solicitados en un rango de fechas. */
    public List<Object[]> serviciosMasSolicitados(LocalDate desde, LocalDate hasta) throws SQLException {
        final String sql = """
                SELECT
                    sa.nombre AS servicio,
                    ts.nombre AS tipo_servicio,
                    COALESCE(SUM(c.cantidad), 0) AS total_solicitado,
                    COALESCE(SUM(c.cantidad * sa.costo_unitario), 0) AS total_valor
                FROM public.srv_adicional sa
                INNER JOIN public.tipo_servicio ts ON sa.cod_tipo_servicio = ts.cod_tipo_servicio
                LEFT JOIN public.cargo c
                        ON c.cod_servicio = sa.cod_servicio
                        AND c.f_hora::date BETWEEN ?::date AND ?::date
                GROUP BY sa.cod_servicio, sa.nombre, ts.nombre
                ORDER BY total_solicitado DESC, sa.nombre
                """;
        List<Object[]> filas = new ArrayList<>();
        try (Connection con = Conexion.obtener();
                PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(desde));
            ps.setDate(2, Date.valueOf(hasta));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    filas.add(new Object[]{
                            rs.getString("servicio"),
                            rs.getString("tipo_servicio"),
                            rs.getInt("total_solicitado"),
                            rs.getBigDecimal("total_valor")
                    });
                }
            }
        }
        return filas;
    }

    /** Reporte 7: Pacientes con deudas (Dirección). */
    public List<Object[]> listarDeudas(String estado) throws SQLException {
        boolean filtrar = estado != null && !estado.isBlank() && !"todas".equalsIgnoreCase(estado);
        final String sql = """
            SELECT
                D.ID_DEUDA,
                D.NUM_FACTURA,
                F.NUM_ATENCION,
                F.F_EMISION,
                P.N_IDENTIFICACION,
                CONCAT(PER.NOMBRES, ' ', PER.APELLIDOS) AS PACIENTE,
                D.SALDO_PENDIENTE,
                D.ESTADO
            FROM
                PUBLIC.DEUDA D
                INNER JOIN PUBLIC.FACTURA F ON D.NUM_FACTURA = F.NUM_FACTURA
                INNER JOIN PUBLIC.ATENCION A ON F.NUM_ATENCION = A.NUM_ATENCION
                INNER JOIN PUBLIC.PACIENTE P ON A.N_ID_PACIENTE = P.N_IDENTIFICACION
                INNER JOIN PUBLIC.PERSONA PER ON P.N_IDENTIFICACION = PER.N_IDENTIFICACION
            WHERE
                (
                    ? IS NULL
                    OR D.ESTADO = ?
                )
            ORDER BY
                D.ESTADO DESC,
                F.F_EMISION DESC,
                D.NUM_FACTURA DESC;""";

        List<Object[]> filas = new ArrayList<>();
        try (Connection con = Conexion.obtener();
                PreparedStatement ps = con.prepareStatement(sql)) {
            if (filtrar) {
                ps.setString(1, estado);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    filas.add(new Object[]{
                            rs.getInt("id_deuda"),
                            rs.getInt("num_factura"),
                            rs.getInt("num_atencion"),
                            rs.getDate("f_emision"),
                            rs.getString("n_identificacion"),
                            rs.getString("paciente"),
                            rs.getBigDecimal("saldo_pendiente"),
                            rs.getString("estado")
                    });
                }
            }
        }
        return filas;
    }
}