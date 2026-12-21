package saludvital.dao;

import saludvital.db.Conexion;
import saludvital.modelo.Paciente;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class PacienteDAO {

    /**
     * Registra un paciente nuevo. El orden importa por las llaves foraneas:
     * primero PERSONA, luego sus telefonos y al final PACIENTE.
     */
    public void registrar(Paciente p) throws SQLException {
        // 1. Insertar la persona (8 parámetros ?)
        final String sqlPersona = """
                INSERT INTO public.persona (
                    n_identificacion,
                    t_documento,
                    nombres,
                    apellidos,
                    f_nacimiento,
                    correo,
                    calle,
                    ciudad
                )
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)""";

        // 2. Insertar cada teléfono (2 parámetros ?)
        final String sqlTelefono = """
                INSERT INTO public.telefono_persona (
                    n_identificacion,
                    telefono
                )
                VALUES (?, ?)""";

        // 3. Insertar el paciente (6 parámetros ?)
        final String sqlPaciente = """
                INSERT INTO public.paciente (
                    n_identificacion,
                    f_registro,
                    cod_categoria,
                    cod_aseguradora,
                    nit,
                    n_id_acudiente
                )
                VALUES (?, ?, ?, ?, ?, ?)""";

        exigir(sqlPersona, "registrar (sqlPersona)");
        exigir(sqlTelefono, "registrar (sqlTelefono)");
        exigir(sqlPaciente, "registrar (sqlPaciente)");

        try (Connection con = Conexion.obtener()) {
            con.setAutoCommit(false);
            try {
                try (PreparedStatement ps = con.prepareStatement(sqlPersona)) {
                    ps.setString(1, p.nIdentificacion());
                    ps.setString(2, p.tDocumento());
                    ps.setString(3, p.nombres());
                    ps.setString(4, p.apellidos());
                    ps.setDate(5, Date.valueOf(p.fNacimiento()));
                    textoONulo(ps, 6, p.correo());
                    textoONulo(ps, 7, p.calle());
                    textoONulo(ps, 8, p.ciudad());
                    ps.executeUpdate();
                }
                for (String telefono : p.telefonos()) {
                    try (PreparedStatement ps = con.prepareStatement(sqlTelefono)) {
                        ps.setString(1, p.nIdentificacion());
                        ps.setString(2, telefono);
                        ps.executeUpdate();
                    }
                }
                try (PreparedStatement ps = con.prepareStatement(sqlPaciente)) {
                    ps.setString(1, p.nIdentificacion());
                    ps.setDate(2, Date.valueOf(p.fRegistro()));
                    ps.setInt(3, p.codCategoria());
                    if (p.codAseguradora() == null) {
                        ps.setNull(4, Types.INTEGER);
                    } else {
                        ps.setInt(4, p.codAseguradora());
                    }
                    textoONulo(ps, 5, p.nit());
                    textoONulo(ps, 6, p.nIdAcudiente());
                    ps.executeUpdate();
                }
                con.commit();
            } catch (SQLException | RuntimeException e) {
                con.rollback();
                throw e;
            }
        }
    }

    /**
     * Busca un paciente por su numero de documento.
     */
    public Optional<Paciente> buscarPorDocumento(String documento) throws SQLException {
        // 1 parámetro ? en el WHERE
        final String sqlPaciente = """
            SELECT
                p.n_identificacion,
                p.t_documento,
                p.nombres,
                p.apellidos,
                p.f_nacimiento,
                p.correo,
                p.calle,
                p.ciudad,
                pa.f_registro,
                pa.cod_categoria,
                pa.cod_aseguradora,
                pa.nit,
                pa.n_id_acudiente
            FROM public.persona p
            INNER JOIN public.paciente pa
                ON p.n_identificacion = pa.n_identificacion
            WHERE p.n_identificacion = ?""";

        // 1 parámetro ? en el WHERE
        final String sqlTelefonos = """
            SELECT telefono
            FROM public.telefono_persona
            WHERE n_identificacion = ?""";

        exigir(sqlPaciente, "buscarPorDocumento (sqlPaciente)");
        exigir(sqlTelefonos, "buscarPorDocumento (sqlTelefonos)");

        try (Connection con = Conexion.obtener()) {
            Paciente base;
            try (PreparedStatement ps = con.prepareStatement(sqlPaciente)) {
                ps.setString(1, documento);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        return Optional.empty();
                    }
                    int codAseguradora = rs.getInt("cod_aseguradora");
                    Integer aseguradora = rs.wasNull() ? null : codAseguradora;
                    base = new Paciente(
                            rs.getString("n_identificacion"),
                            rs.getString("t_documento"),
                            rs.getString("nombres"),
                            rs.getString("apellidos"),
                            rs.getDate("f_nacimiento").toLocalDate(),
                            rs.getString("correo"),
                            rs.getString("calle"),
                            rs.getString("ciudad"),
                            new ArrayList<>(),
                            rs.getDate("f_registro").toLocalDate(),
                            rs.getInt("cod_categoria"),
                            aseguradora,
                            rs.getString("nit"),
                            rs.getString("n_id_acudiente"));
                }
            }
            List<String> telefonos = new ArrayList<>();
            try (PreparedStatement ps = con.prepareStatement(sqlTelefonos)) {
                ps.setString(1, documento);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        telefonos.add(rs.getString("telefono"));
                    }
                }
            }
            return Optional.of(new Paciente(
                    base.nIdentificacion(), base.tDocumento(), base.nombres(), base.apellidos(),
                    base.fNacimiento(), base.correo(), base.calle(), base.ciudad(), telefonos,
                    base.fRegistro(), base.codCategoria(), base.codAseguradora(), base.nit(),
                    base.nIdAcudiente()));
        }
    }

    /** Un texto vacio se guarda como NULL, no como cadena vacia. */
    private static void textoONulo(PreparedStatement ps, int indice, String valor) throws SQLException {
        if (valor == null || valor.isBlank()) {
            ps.setNull(indice, Types.VARCHAR);
        } else {
            ps.setString(indice, valor);
        }
    }

    private static void exigir(String sql, String donde) {
        if (sql.isBlank()) {
            throw new IllegalStateException("Falta escribir la consulta en PacienteDAO." + donde);
        }
    }
}