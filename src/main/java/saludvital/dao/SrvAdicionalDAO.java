package saludvital.dao;

import saludvital.db.Conexion;
import saludvital.modelo.Opcion;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class SrvAdicionalDAO {

    /** Lista los tipos de servicio para el ComboBox. */
    public List<Opcion> listarTiposServicio() throws SQLException {
        final String sql = "SELECT cod_tipo_servicio, nombre FROM public.tipo_servicio ORDER BY nombre";
        List<Opcion> lista = new ArrayList<>();
        try (Connection con = Conexion.obtener();
                PreparedStatement ps = con.prepareStatement(sql);
                ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                lista.add(new Opcion(
                        String.valueOf(rs.getInt("cod_tipo_servicio")),
                        rs.getString("nombre")
                ));
            }
        }
        return lista;
    }

    /** Lista todos los servicios adicionales con su tipo y costo unitario vigente. */
    public List<Object[]> listar() throws SQLException {
        final String sql = """
                SELECT
                    s.cod_servicio,
                    s.nombre,
                    s.costo_unitario,
                    s.cod_tipo_servicio,
                    t.nombre AS tipo_servicio
                FROM public.srv_adicional s
                INNER JOIN public.tipo_servicio t ON s.cod_tipo_servicio = t.cod_tipo_servicio
                ORDER BY s.cod_servicio""";
        List<Object[]> filas = new ArrayList<>();
        try (Connection con = Conexion.obtener();
                PreparedStatement ps = con.prepareStatement(sql);
                ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                filas.add(new Object[]{
                        rs.getInt("cod_servicio"),
                        rs.getString("nombre"),
                        rs.getBigDecimal("costo_unitario"),
                        rs.getInt("cod_tipo_servicio"),
                        rs.getString("tipo_servicio")
                });
            }
        }
        return filas;
    }

    public int siguienteCodigo() throws SQLException {
        final String sql = "SELECT COALESCE(MAX(cod_servicio), 0) + 1 FROM public.srv_adicional";
        try (Connection con = Conexion.obtener();
                PreparedStatement ps = con.prepareStatement(sql);
                ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 1;
        }
    }

    public void registrar(int codServicio, String nombre, BigDecimal costoUnitario, int codTipoServicio)
            throws SQLException {
        validar(nombre, costoUnitario);
        final String sql = """
                INSERT INTO public.srv_adicional (cod_servicio, nombre, costo_unitario, cod_tipo_servicio)
                VALUES (?, ?, ?, ?)""";
        try (Connection con = Conexion.obtener();
                PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, codServicio);
            ps.setString(2, nombre.trim());
            ps.setBigDecimal(3, costoUnitario);
            ps.setInt(4, codTipoServicio);
            ps.executeUpdate();
        }
    }

    public void actualizar(int codServicio, String nombre, BigDecimal costoUnitario, int codTipoServicio)
            throws SQLException {
        validar(nombre, costoUnitario);
        final String sql = """
                UPDATE public.srv_adicional
                SET nombre = ?, costo_unitario = ?, cod_tipo_servicio = ?
                WHERE cod_servicio = ?""";
        try (Connection con = Conexion.obtener();
                PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, nombre.trim());
            ps.setBigDecimal(2, costoUnitario);
            ps.setInt(3, codTipoServicio);
            ps.setInt(4, codServicio);
            ps.executeUpdate();
        }
    }

    private void validar(String nombre, BigDecimal costo) {
        if (nombre == null || nombre.isBlank()) {
            throw new IllegalArgumentException("El nombre del servicio no puede estar vacío.");
        }
        if (costo == null || costo.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("El costo no puede ser vacío ni negativo.");
        }
    }
}