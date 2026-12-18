package saludvital.dao;

import saludvital.db.Conexion;
import saludvital.modelo.Perfil;
import saludvital.modelo.UsuarioAutenticado;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

public class UsuarioDAO {

    /**
     * Busca un usuario por su login y trae su rol.
     * Tu consulta debe devolver estas columnas (usa alias si hace falta):
     * login, contrasena, estado, nombre_rol
     */
    public Optional<UsuarioAutenticado> buscarPorLogin(String login) throws SQLException {
        final String sql = " SELECT login, contrasena, estado, nombre AS nombre_rol " +
                " FROM usuario u " +
                " JOIN rol r ON u.cod_rol = r.cod_rol " +
                " WHERE login = ? " +
                " GROUP BY u.login, u.contrasena, u.estado, r.nombre ";

        try (Connection con = Conexion.obtener();
            PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, login);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                return Optional.of(new UsuarioAutenticado(
                        rs.getString("login"),
                        rs.getString("contrasena"),
                        "activo".equals(rs.getString("estado")),
                        Perfil.desdeNombreRol(rs.getString("nombre_rol"))));
            }
        }
    }
}
