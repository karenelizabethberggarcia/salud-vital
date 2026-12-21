package saludvital.modelo;


//Los tres perfiles del sistema. 

public enum Perfil {
    RECEPCIONISTA,
    ADMINISTRADOR,
    DIRECCION;

    public static Perfil desdeNombreRol(String nombreRol) {
        for (Perfil p : values()) {
            if (p.name().equalsIgnoreCase(nombreRol)) {
                return p;
            }
        }
        throw new IllegalArgumentException("Rol desconocido: " + nombreRol);
    }
}
