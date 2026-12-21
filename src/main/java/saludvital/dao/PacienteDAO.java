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

/**
 * Acceso a datos de pacientes. Un paciente vive en TRES tablas (PERSONA, TELEFONO_PERSONA y PACIENTE),
 * por eso registrar() usa una TRANSACCION: o se guardan las tres cosas, o no se guarda nada.
 * (Pregunta tipica de sustentacion: que pasaria sin transaccion si falla el INSERT en PACIENTE?)
 */
public class PacienteDAO {

    /**
     * Registra un paciente nuevo. El orden importa por las llaves foraneas:
     * primero PERSONA, luego sus telefonos y al final PACIENTE.
     */
    public void registrar(Paciente p) throws SQLException {
        // 1. Insertar las personas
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
                VALUES
                    ('1116234890', 'CC', 'Carlos Andrés', 'Mendoza López', '1990-03-15', 'carlos.mendoza@ejemplo.com', 'Carrera 40 # 26-10', 'Tuluá'),
                    ('1006789123', 'TI', 'Valentina', 'Rojas Castillo', '2009-11-02', 'valentina.rojas@ejemplo.com', 'Calle 14 # 8-45', 'Buga'),
                    ('9876543210', 'CE', 'Mateo', 'Herrera Silva', '1988-07-21', 'mateo.herrera@ejemplo.com', 'Avenida 6N # 23-18', 'Cali'),
                    ('9872345219', 'CC', 'Sofía', 'Martínez Ríos', '1996-01-30', 'sofia.martinez@ejemplo.com', 'Calle 52 # 15-09', 'Medellín'),
                    ('1116987456', 'CC', 'Julián David', 'Osorio Vega', '1993-09-12', 'julian.osorio@ejemplo.com', 'Carrera 27 # 33-20', 'Palmira');""";

        // 2. Insertar los teléfonos (incluyendo los que faltaban)
        final String sqlTelefono = """
                INSERT INTO public.telefono_persona (
                    n_identificacion,
                    telefono
                )
                VALUES
                    ('1234567021', '3123456789'),
                    ('1116234890', '3157894561'),
                    ('1116234890', '6022241122'),
                    ('1006789123', '3001234567'),
                    ('9876543210', '3209876543'),
                    ('9872345219', '3112223344'),
                    ('1116987456', '3186543210');""";
        // insertar los pacientes
        final String sqlPaciente = """
                INSERT INTO public.paciente (
                    n_identificacion,
                    f_registro,
                    cod_categoria,
                    cod_aseguradora,
                    nit,
                    n_id_acudiente
                )
                VALUES
                    ('1116987456', '2026-12-21', 1, 1, '800123456-1', NULL),
                    ('1116234890', '2026-12-21', 1, 1, '800123456-1', '1116987456'),
                    ('1006789123', '2026-12-21', 2, 1, '800123456-1', '1116987456'),
                    ('9876543210', '2026-12-21', 1, 2, '800987654-2', '1116234890')
                ON CONFLICT (n_identificacion) DO NOTHING;""";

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
     *
     * CONTRATO de la consulta principal (un parametro: n_identificacion), con estos alias exactos:
     *   n_identificacion, t_documento, nombres, apellidos, f_nacimiento, correo, calle, ciudad,
     *   f_registro, cod_categoria, cod_aseguradora, nit, n_id_acudiente
     * (une PERSONA con PACIENTE).
     *
     * CONTRATO de la consulta de telefonos (un parametro: n_identificacion): una columna con alias telefono.
     */
    public Optional<Paciente> buscarPorDocumento(String documento) throws SQLException {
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
                ON p.n_identificacion = pa.n_identificacion;""";
                
        final String sqlTelefonos = """
        SELECT
            p.n_identificacion,
            p.nombres,
            p.apellidos,
            t.telefono
        FROM public.persona p
        LEFT JOIN public.telefono_persona t
            ON p.n_identificacion = t.n_identificacion
        ORDER BY p.n_identificacion;""";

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
