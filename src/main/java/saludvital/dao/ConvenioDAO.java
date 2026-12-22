package saludvital.dao;

import saludvital.db.Conexion;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class ConvenioDAO {

    /** Lista todas las empresas con convenio (activas e inactivas). */
    public List<Object[]> listarConvenios() throws SQLException {
        final String sql = """
                SELECT nit, nombre, estado
                FROM public.emp_convenio
                ORDER BY nombre""";
        List<Object[]> filas = new ArrayList<>();
        try (Connection con = Conexion.obtener();
                PreparedStatement ps = con.prepareStatement(sql);
                ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                filas.add(new Object[]{
                        rs.getString("nit"),
                        rs.getString("nombre"),
                        rs.getString("estado")
                });
            }
        }
        return filas;
    }

    public void registrarConvenio(String nit, String nombre) throws SQLException {
        if (nit == null || nit.isBlank() || nombre == null || nombre.isBlank()) {
            throw new IllegalArgumentException("El NIT y el nombre son obligatorios.");
        }
        final String sql = """
                INSERT INTO public.emp_convenio (nit, nombre, estado)
                VALUES (?, ?, 'activo')""";
        try (Connection con = Conexion.obtener();
                PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, nit.trim());
            ps.setString(2, nombre.trim());
            ps.executeUpdate();
        }
    }

    /** Activa o desactiva un convenio sin eliminar su historial. */
    public void cambiarEstadoConvenio(String nit, String nuevoEstado) throws SQLException {
        if (!"activo".equals(nuevoEstado) && !"inactivo".equals(nuevoEstado)) {
            throw new IllegalArgumentException("Estado inválido. Debe ser 'activo' o 'inactivo'.");
        }
        final String sql = "UPDATE public.emp_convenio SET estado = ? WHERE nit = ?";
        try (Connection con = Conexion.obtener();
                PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, nuevoEstado);
            ps.setString(2, nit);
            ps.executeUpdate();
        }
    }

    /** Lista todos los descuentos asociados a un convenio (NIT). */
    public List<Object[]> listarDescuentosPorConvenio(String nit) throws SQLException {
        final String sql = """
                SELECT cod_descuento, nit, porcentaje, f_inicio, f_fin
                FROM public.descuento
                WHERE nit = ?
                ORDER BY f_inicio DESC""";
        List<Object[]> filas = new ArrayList<>();
        try (Connection con = Conexion.obtener();
                PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, nit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    filas.add(new Object[]{
                            rs.getInt("cod_descuento"),
                            rs.getString("nit"),
                            rs.getBigDecimal("porcentaje"),
                            rs.getDate("f_inicio"),
                            rs.getDate("f_fin")
                    });
                }
            }
        }
        return filas;
    }

    public int siguienteCodigoDescuento() throws SQLException {
        final String sql = "SELECT COALESCE(MAX(cod_descuento), 0) + 1 FROM public.descuento";
        try (Connection con = Conexion.obtener();
                PreparedStatement ps = con.prepareStatement(sql);
                ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 1;
        }
    }

    public void registrarDescuento(int codDescuento, String nit, BigDecimal porcentaje,
                                    LocalDate fInicio, LocalDate fFin) throws SQLException {
        if (porcentaje == null || porcentaje.compareTo(BigDecimal.ZERO) <= 0
                || porcentaje.compareTo(new BigDecimal("100")) > 0) {
            throw new IllegalArgumentException("El porcentaje debe ser mayor a 0 y menor o igual a 100.");
        }
        if (fFin.isBefore(fInicio)) {
            throw new IllegalArgumentException("La fecha de fin no puede ser anterior a la fecha de inicio.");
        }
        final String sql = """
                INSERT INTO public.descuento (cod_descuento, nit, porcentaje, f_inicio, f_fin)
                VALUES (?, ?, ?, ?, ?)""";
        try (Connection con = Conexion.obtener();
                PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, codDescuento);
            ps.setString(2, nit.trim());
            ps.setBigDecimal(3, porcentaje);
            ps.setDate(4, Date.valueOf(fInicio));
            ps.setDate(5, Date.valueOf(fFin));
            ps.executeUpdate();
        }
    }
}