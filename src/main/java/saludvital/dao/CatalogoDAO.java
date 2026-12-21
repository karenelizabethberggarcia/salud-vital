package saludvital.dao;

import saludvital.db.Conexion;
import saludvital.modelo.Opcion;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * Consultas a las tablas de catalogo, para llenar las listas desplegables.
 *
 * CONTRATO de cada consulta: sin parametros, y debe devolver exactamente dos columnas
 * con estos alias: codigo, texto. Ordenadas por el texto para que la lista se vea ordenada.
 */
public class CatalogoDAO {

    /** Categorias de paciente (tabla C_PACIENTE). codigo = cod_categoria, texto = nombre. */
    public List<Opcion> listarCategorias() throws SQLException {
        final String sql = """
        SELECT
            COD_CATEGORIA AS CODIGO,
            NOMBRE AS TEXTO
        FROM
            C_PACIENTE
        ORDER BY
            NOMBRE""";
        return listar(sql, "listarCategorias");
    }

    /** Aseguradoras (tabla ASEGURADORA). codigo = cod_aseguradora, texto = nombre. */
    public List<Opcion> listarAseguradoras() throws SQLException {
        final String sql = """
        SELECT
            COD_ASEGURADORA AS CODIGO,
            NOMBRE AS TEXTO
        FROM
            ASEGURADORA
        ORDER BY
            NOMBRE""";
        return listar(sql, "listarAseguradoras");
    }

    /**
     * Empresas con convenio (tabla EMP_CONVENIO). codigo = nit, texto = nombre.
     * Piensa si deben aparecer las empresas inactivas.
     */
    public List<Opcion> listarEmpresasConvenio() throws SQLException {
        final String sql = """
        SELECT
            NIT AS CODIGO,
            NOMBRE AS TEXTO
        FROM
            EMP_CONVENIO
        ORDER BY
            NOMBRE""";
        return listar(sql, "listarEmpresasConvenio");
    }

    /** Especialidades médicas (tabla ESPECIALIDAD). codigo = cod_especialidad, texto = nombre. */
    public List<Opcion> listarEspecialidades() throws SQLException {
        final String sql = """
        SELECT
            COD_ESPECIALIDAD AS CODIGO,
            NOMBRE AS TEXTO
        FROM
            ESPECIALIDAD
        ORDER BY
            NOMBRE""";
        return listar(sql, "listarEspecialidades");
    }

    private List<Opcion> listar(String sql, String metodo) throws SQLException {
        if (sql.isBlank()) {
            throw new IllegalStateException("Falta escribir la consulta en CatalogoDAO." + metodo);
        }
        List<Opcion> opciones = new ArrayList<>();
        try (Connection con = Conexion.obtener();
            PreparedStatement ps = con.prepareStatement(sql);
            ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                opciones.add(new Opcion(rs.getString("codigo"), rs.getString("texto")));
            }
        }
        return opciones;
    }

        /** Tipos de consulta (tabla TIPO_CONSULTA). codigo = cod_tipo, texto = nombre. */
    public List<Opcion> listarTiposConsulta() throws SQLException {

        final String sql = """
            SELECT
                COD_TIPO AS CODIGO,
                NOMBRE AS TEXTO
            FROM
                TIPO_CONSULTA
            ORDER BY
                NOMBRE """;
        return listar(sql, "listarTiposConsulta");
    }
}
