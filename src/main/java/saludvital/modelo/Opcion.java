package saludvital.modelo;

/**
 * Un elemento de una lista desplegable: el codigo que se guarda en la base y el texto que ve el usuario.
 * El codigo es String para servir tanto a codigos numericos (categoria) como al NIT de una empresa.
 * Un codigo nulo representa "ninguna".
 */
public record Opcion(String codigo, String texto) {

    public static final Opcion NINGUNA = new Opcion(null, "— Ninguna —");

    @Override
    public String toString() {
        return texto; // lo que muestra el JComboBox
    }
}
