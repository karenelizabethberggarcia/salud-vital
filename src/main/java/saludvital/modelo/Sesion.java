package saludvital.modelo;

/** Usuario con sesion activa; las pantallas consultan aqui el perfil actual. */
public final class Sesion {

    private static UsuarioAutenticado actual;

    private Sesion() {
    }

    public static void iniciar(UsuarioAutenticado usuario) {
        actual = usuario;
    }

    public static void cerrar() {
        actual = null;
    }

    public static UsuarioAutenticado actual() {
        return actual;
    }
}
