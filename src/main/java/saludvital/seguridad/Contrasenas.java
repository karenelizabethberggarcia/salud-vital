package saludvital.seguridad;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.spec.InvalidKeySpecException;
import java.util.Base64;

/**
 * Hash de contrasenas con PBKDF2 (incluido en el JDK, sin librerias externas).
 * Formato guardado en USUARIO.contrasena: iteraciones$salt$hash (todo en Base64).
 * Cabe en VARCHAR(255).
 */
public final class Contrasenas {

    private static final int ITERACIONES = 120_000;
    private static final int LONGITUD_BITS = 256;
    private static final int LONGITUD_SALT = 16;

    private Contrasenas() {
    }

    public static String generarHash(String clave) {
        byte[] salt = new byte[LONGITUD_SALT];
        new SecureRandom().nextBytes(salt);
        byte[] hash = derivar(clave.toCharArray(), salt, ITERACIONES);
        return ITERACIONES + "$"
                + Base64.getEncoder().encodeToString(salt) + "$"
                + Base64.getEncoder().encodeToString(hash);
    }

    public static boolean verificar(String clave, String guardado) {
        String[] partes = guardado.split("\\$");
        if (partes.length != 3) {
            return false;
        }
        int iteraciones = Integer.parseInt(partes[0]);
        byte[] salt = Base64.getDecoder().decode(partes[1]);
        byte[] esperado = Base64.getDecoder().decode(partes[2]);
        byte[] obtenido = derivar(clave.toCharArray(), salt, iteraciones);
        return java.security.MessageDigest.isEqual(esperado, obtenido);
    }

    private static byte[] derivar(char[] clave, byte[] salt, int iteraciones) {
        try {
            PBEKeySpec spec = new PBEKeySpec(clave, salt, iteraciones, LONGITUD_BITS);
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(spec).getEncoded();
        } catch (NoSuchAlgorithmException | InvalidKeySpecException e) {
            throw new IllegalStateException("No se pudo calcular el hash", e);
        }
    }

    /**
     * Utilidad para crear el hash de tus usuarios de prueba:
     * java -cp target/classes saludvital.seguridad.Contrasenas MiClave123
     */
    public static void main(String[] args) {
        if (args.length != 1) {
            System.out.println("Uso: Contrasenas <clave>");
            return;
        }
        System.out.println(generarHash(args[0]));
    }
}
