package saludvital.dao;

import saludvital.db.Conexion;
import saludvital.seguridad.Contrasenas;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class UsuarioAdminDAO {

    public record RolItem(int codRol, String nombre) {
        @Override
        public String toString() {
            return nombre;
        }
    }

    public List<RolItem> listarRoles() throws SQLException {
        final String sql = "SELECT cod_rol, nombre FROM public.rol ORDER BY cod_rol";
        List<RolItem> lista = new ArrayList<>();
        try (Connection con = Conexion.obtener();
                PreparedStatement ps = con.prepareStatement(sql);
                ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                lista.add(new RolItem(rs.getInt("cod_rol"), rs.getString("nombre")));
            }
        }
        return lista;
    }

    public List<Object[]> listarUsuarios() throws SQLException {
        final String sql = """
                SELECT u.login, r.nombre AS rol, u.estado
                FROM public.usuario u
                INNER JOIN public.rol r ON u.cod_rol = r.cod_rol
                ORDER BY u.login
                """;
        List<Object[]> filas = new ArrayList<>();
        try (Connection con = Conexion.obtener();
                PreparedStatement ps = con.prepareStatement(sql);
                ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                filas.add(new Object[]{
                        rs.getString("login"),
                        rs.getString("rol"),
                        rs.getString("estado")
                });
            }
        }
        return filas;
    }

    public void crearUsuario(String login, String contrasenaPlana, String estado, int codRol) throws SQLException {
        final String sql = "INSERT INTO public.usuario (login, contrasena, estado, cod_rol) VALUES (?, ?, ?, ?)";
        String hash = Contrasenas.generarHash(contrasenaPlana);
        try (Connection con = Conexion.obtener();
                PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, login);
            ps.setString(2, hash);
            ps.setString(3, estado);
            ps.setInt(4, codRol);
            ps.executeUpdate();
        }
    }

    public void actualizarUsuario(String login, String estado, int codRol, String nuevaContrasena) throws SQLException {
        boolean cambiarClave = nuevaContrasena != null && !nuevaContrasena.isBlank();
        final String sql = cambiarClave
                ? "UPDATE public.usuario SET estado = ?, cod_rol = ?, contrasena = ? WHERE login = ?"
                : "UPDATE public.usuario SET estado = ?, cod_rol = ? WHERE login = ?";

        try (Connection con = Conexion.obtener();
                PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, estado);
            ps.setInt(2, codRol);
            if (cambiarClave) {
                ps.setString(3, Contrasenas.generarHash(nuevaContrasena));
                ps.setString(4, login);
            } else {
                ps.setString(3, login);
            }
            ps.executeUpdate();
        }
    }
}