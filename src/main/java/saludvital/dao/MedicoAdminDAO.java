package saludvital.dao;

import saludvital.db.Conexion;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Time;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

public class MedicoAdminDAO {

    public record EspecialidadItem(int cod, String nombre) {
        @Override
        public String toString() {
            return nombre;
        }
    }

    public List<EspecialidadItem> listarEspecialidades() throws SQLException {
        final String sql = "SELECT cod_especialidad, nombre FROM public.especialidad ORDER BY nombre";
        List<EspecialidadItem> lista = new ArrayList<>();
        try (Connection con = Conexion.obtener();
                PreparedStatement ps = con.prepareStatement(sql);
                ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                lista.add(new EspecialidadItem(rs.getInt("cod_especialidad"), rs.getString("nombre")));
            }
        }
        return lista;
    }

    public List<Object[]> listarMedicos() throws SQLException {
        final String sql = """
                SELECT m.n_identificacion, p.nombres, p.apellidos, m.r_medico,
                        e.nombre AS especialidad, m.estado, m.n_id_supervisor
                FROM public.medico m
                INNER JOIN public.persona p ON m.n_identificacion = p.n_identificacion
                INNER JOIN public.especialidad e ON m.cod_especialidad = e.cod_especialidad
                ORDER BY p.apellidos, p.nombres
                """;
        List<Object[]> filas = new ArrayList<>();
        try (Connection con = Conexion.obtener();
                PreparedStatement ps = con.prepareStatement(sql);
                ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                filas.add(new Object[]{
                        rs.getString("n_identificacion"),
                        rs.getString("nombres"),
                        rs.getString("apellidos"),
                        rs.getString("r_medico"),
                        rs.getString("especialidad"),
                        rs.getString("estado"),
                        rs.getString("n_id_supervisor")
                });
            }
        }
        return filas;
    }

    public void registrarMedico(String id, String tDoc, String nombres, String apellidos,
                                LocalDate fNac, String correo, String rMedico,
                                int codEspecialidad, String estado, String idSupervisor) throws SQLException {
        final String sqlPer = """
                INSERT INTO public.persona (n_identificacion, t_documento, nombres, apellidos, f_nacimiento, correo)
                VALUES (?, ?, ?, ?, ?, ?)
                """;
        final String sqlMed = """
                INSERT INTO public.medico (n_identificacion, r_medico, estado, cod_especialidad, n_id_supervisor)
                VALUES (?, ?, ?, ?, ?)
                """;

        try (Connection con = Conexion.obtener()) {
            con.setAutoCommit(false);
            try (PreparedStatement psPer = con.prepareStatement(sqlPer);
                    PreparedStatement psMed = con.prepareStatement(sqlMed)) {
                psPer.setString(1, id);
                psPer.setString(2, tDoc);
                psPer.setString(3, nombres);
                psPer.setString(4, apellidos);
                psPer.setDate(5, Date.valueOf(fNac));
                if (correo == null || correo.isBlank()) {
                    psPer.setNull(6, Types.VARCHAR);
                } else {
                    psPer.setString(6, correo);
                }
                psPer.executeUpdate();

                psMed.setString(1, id);
                psMed.setString(2, rMedico);
                psMed.setString(3, estado);
                psMed.setInt(4, codEspecialidad);
                if (idSupervisor == null || idSupervisor.isBlank()) {
                    psMed.setNull(5, Types.VARCHAR);
                } else {
                    psMed.setString(5, idSupervisor);
                }
                psMed.executeUpdate();

                con.commit();
            } catch (SQLException ex) {
                con.rollback();
                throw ex;
            } finally {
                con.setAutoCommit(true);
            }
        }
    }

    public void cambiarEstadoMedico(String id, String estado) throws SQLException {
        final String sql = "UPDATE public.medico SET estado = ? WHERE n_identificacion = ?";
        try (Connection con = Conexion.obtener();
                PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, estado);
            ps.setString(2, id);
            ps.executeUpdate();
        }
    }

    public List<Object[]> listarHorarios(String idMedico) throws SQLException {
        final String sql = """
                SELECT dia_semana, h_inicio, h_fin
                FROM public.h_medico
                WHERE n_identificacion = ?
                ORDER BY dia_semana, h_inicio
                """;
        List<Object[]> filas = new ArrayList<>();
        try (Connection con = Conexion.obtener();
                PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, idMedico);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    filas.add(new Object[]{
                            rs.getShort("dia_semana"),
                            rs.getTime("h_inicio"),
                            rs.getTime("h_fin")
                    });
                }
            }
        }
        return filas;
    }

    public void agregarHorario(String idMedico, short diaSemana, LocalTime inicio, LocalTime fin) throws SQLException {
        final String sql = """
                INSERT INTO public.h_medico (n_identificacion, dia_semana, h_inicio, h_fin)
                VALUES (?, ?, ?, ?)
                """;
        try (Connection con = Conexion.obtener();
                PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, idMedico);
            ps.setShort(2, diaSemana);
            ps.setTime(3, Time.valueOf(inicio));
            ps.setTime(4, Time.valueOf(fin));
            ps.executeUpdate();
        }
    }
}