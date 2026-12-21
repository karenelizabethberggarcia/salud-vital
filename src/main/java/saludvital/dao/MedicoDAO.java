package saludvital.dao;

import saludvital.db.Conexion;
import saludvital.modelo.MedicoDisponible;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class MedicoDAO {

    public List<MedicoDisponible> listarPorEspecialidad(int codEspecialidad) throws SQLException {
        String sql = """
        SELECT
            M.N_IDENTIFICACION,
            CONCAT(P.NOMBRES, ' ', P.APELLIDOS) AS NOMBRE_COMPLETO,
            M.R_MEDICO,
            E.NOMBRE AS ESPECIALIDAD,
            H.DIA_SEMANA,
            H.H_INICIO,
            H.H_FIN
        FROM
            MEDICO M
            JOIN PERSONA P ON M.N_IDENTIFICACION = P.N_IDENTIFICACION
            JOIN ESPECIALIDAD E ON M.COD_ESPECIALIDAD = E.COD_ESPECIALIDAD
            JOIN H_MEDICO H ON M.N_IDENTIFICACION = H.N_IDENTIFICACION
        WHERE
            M.ESTADO = 'activo'
            AND M.COD_ESPECIALIDAD = ?;""";;

        List<MedicoDisponible> lista = new ArrayList<>();
        try (Connection con = Conexion.obtener();
            PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, codEspecialidad);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(new MedicoDisponible(
                        rs.getString("n_identificacion"),
                        rs.getString("nombre_completo"),
                        rs.getString("r_medico"),
                        rs.getString("especialidad"),
                        rs.getInt("dia_semana"),
                        rs.getTime("h_inicio").toLocalTime(),
                        rs.getTime("h_fin").toLocalTime()
                    ));
                }
            }
        }
        return lista;
    }
}