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
        final String sql = """
        SELECT
            LOGIN,
            CONTRASENA,
            ESTADO,
            NOMBRE AS NOMBRE_ROL
        FROM
            USUARIO U
            JOIN ROL R ON U.COD_ROL = R.COD_ROL
        WHERE
            LOGIN = ?
        GROUP BY
            U.LOGIN,
            U.CONTRASENA,
            U.ESTADO,
            R.NOMBRE""";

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
