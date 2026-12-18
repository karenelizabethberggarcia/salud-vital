package saludvital.modelo;

/** Datos del usuario que inicio sesion. Lo que el DAO devuelve al servicio de login. */
public record UsuarioAutenticado(String login, String contrasenaHash, boolean activo, Perfil perfil) {
}
