package saludvital.dao;

import saludvital.db.Conexion;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class ConsultaCostosDAO {

    /** 1. Obtiene el costo base vigente de un tipo de consulta. */
    public BigDecimal obtenerCostoBase(int codTipo) throws SQLException {
        final String sql = "SELECT costo_base FROM public.tipo_consulta WHERE cod_tipo = ?";
        try (Connection con = Conexion.obtener();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, codTipo);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getBigDecimal("costo_base") : BigDecimal.ZERO;
            }
        }
    }

    /** Verifica si existe el paciente. */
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

    /**
     * 2. Obtiene la empresa de convenio del paciente (si tiene) y sus descuentos.
     * Retorna filas: {nit, empresa, estado_convenio, porcentaje, f_inicio, f_fin, vigente_hoy}
     */
    public List<Object[]> listarDescuentosPaciente(String idPaciente) throws SQLException {
        final String sql = """
                SELECT
                    ec.nit,
                    ec.nombre AS empresa,
                    ec.estado AS estado_convenio,
                    d.porcentaje,
                    d.f_inicio,
                    d.f_fin,
                    CASE
                        WHEN ec.estado = 'activo'
                         AND CURRENT_DATE BETWEEN d.f_inicio AND d.f_fin
                        THEN 'SÍ'
                        ELSE 'NO'
                    END AS vigente_hoy
                FROM public.paciente p
                INNER JOIN public.emp_convenio ec ON p.nit = ec.nit
                LEFT JOIN public.descuento d ON ec.nit = d.nit
                WHERE p.n_identificacion = ?
                ORDER BY d.f_inicio DESC NULLS LAST""";

        List<Object[]> filas = new ArrayList<>();
        try (Connection con = Conexion.obtener();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, idPaciente);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    filas.add(new Object[]{
                            rs.getString("nit"),
                            rs.getString("empresa"),
                            rs.getString("estado_convenio"),
                            rs.getBigDecimal("porcentaje"),
                            rs.getDate("f_inicio"),
                            rs.getDate("f_fin"),
                            rs.getString("vigente_hoy")
                    });
                }
            }
        }
        return filas;
    }

    /** 3. Retorna el mayor porcentaje de descuento vigente hoy para el paciente (0 si no aplica). */
    public BigDecimal obtenerPorcentajeDescuentoVigente(String idPaciente) throws SQLException {
        final String sql = """
                SELECT COALESCE(MAX(d.porcentaje), 0) AS pct
                FROM public.paciente p
                INNER JOIN public.emp_convenio ec ON p.nit = ec.nit
                INNER JOIN public.descuento d ON ec.nit = d.nit
                WHERE p.n_identificacion = ?
                AND ec.estado = 'activo'
                AND CURRENT_DATE BETWEEN d.f_inicio AND d.f_fin""";

        try (Connection con = Conexion.obtener();
                PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, idPaciente);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getBigDecimal("pct") : BigDecimal.ZERO;
            }
        }
    }
}