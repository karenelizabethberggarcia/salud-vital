package saludvital.db;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

public final class Conexion {

    private static final String ARCHIVO_CONFIG = "config.properties";
    private static Properties config;

    private Conexion() {
    }

    private static Path buscarArchivo() {
        Path dir = Paths.get("").toAbsolutePath();
        for (int i = 0; i < 3 && dir != null; i++) {
            Path directo = dir.resolve(ARCHIVO_CONFIG);
            if (Files.isRegularFile(directo)) {
                return directo;
            }
            Path enSubcarpeta = dir.resolve("salud-vital").resolve(ARCHIVO_CONFIG);
            if (Files.isRegularFile(enSubcarpeta)) {
                return enSubcarpeta;
            }
            dir = dir.getParent();
        }
        return null;
    }

    private static synchronized Properties cargarConfig() {
        if (config == null) {
            Path archivo = buscarArchivo();
            if (archivo == null) {
                throw new IllegalStateException("No se encontró " + ARCHIVO_CONFIG
                        + ". Carpeta de ejecución: " + Paths.get("").toAbsolutePath());
            }
            Properties p = new Properties();
            try (InputStream in = Files.newInputStream(archivo)) {
                p.load(in);
            } catch (IOException e) {
                throw new IllegalStateException("No se pudo leer " + archivo, e);
            }
            config = p;
        }
        return config;
    }

    public static Connection obtener() throws SQLException {
        Properties p = cargarConfig();
        return DriverManager.getConnection(
                p.getProperty("db.url"),
                p.getProperty("db.usuario"),
                p.getProperty("db.clave"));
    }
}