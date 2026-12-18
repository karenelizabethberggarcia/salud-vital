package saludvital.servicio;

import saludvital.dao.UsuarioDAO;
import saludvital.modelo.Sesion;
import saludvital.modelo.UsuarioAutenticado;
import saludvital.seguridad.Contrasenas;

import java.sql.SQLException;
import java.util.Optional;

/** Regla de negocio del login: usuario existe, esta activo y la clave coincide. */
public class AutenticacionServicio {

    private final UsuarioDAO usuarioDAO = new UsuarioDAO();

    /**
     * @return el usuario autenticado, o vacio si las credenciales no son validas.
     *         (No se distingue "usuario inexistente" de "clave incorrecta" a proposito.)
     */
    public Optional<UsuarioAutenticado> iniciarSesion(String login, String clave) throws SQLException {
        Optional<UsuarioAutenticado> encontrado = usuarioDAO.buscarPorLogin(login);
        if (encontrado.isEmpty()) {
            return Optional.empty();
        }
        UsuarioAutenticado u = encontrado.get();
        if (!u.activo() || !Contrasenas.verificar(clave, u.contrasenaHash())) {
            return Optional.empty();
        }
        Sesion.iniciar(u);
        return Optional.of(u);
    }
}
