package saludvital.dao;

import saludvital.db.Conexion;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class TipoConsultaDAO {

    /** Lista todos los tipos de consulta con su costo base vigente. */
    public List<Object[]> listar() throws SQLException {
        final String sql = """
                SELECT cod_tipo, nombre, costo_base
                FROM public.tipo_consulta
                ORDER BY cod_tipo""";
        List<Object[]> lista = new ArrayList<>();
        try (Connection con = Conexion.obtener();
                PreparedStatement ps = con.prepareStatement(sql);
                ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                lista.add(new Object[]{
                        rs.getInt("cod_tipo"),
                        rs.getString("nombre"),
                        rs.getBigDecimal("costo_base")
                });
            }
        }
        return lista;
    }

    /** Modifica el costo base vigente. No acepta valores vacíos ni negativos. */
    public void actualizarCosto(int codTipo, BigDecimal nuevoCosto) throws SQLException {
        if (nuevoCosto == null || nuevoCosto.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("El costo no puede ser vacío ni negativo.");
        }
        final String sql = "UPDATE public.tipo_consulta SET costo_base = ? WHERE cod_tipo = ?";
        try (Connection con = Conexion.obtener();
                PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setBigDecimal(1, nuevoCosto);
            ps.setInt(2, codTipo);
            ps.executeUpdate();
        }
    }
}