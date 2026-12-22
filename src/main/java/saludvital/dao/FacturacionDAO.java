package saludvital.dao;

import saludvital.db.Conexion;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class FacturacionDAO {

    public record ServicioItem(int codServicio, String nombre, BigDecimal costoUnitario) {
        @Override
        public String toString() {
            return nombre + " ($" + costoUnitario + ")";
        }
    }

    public record MedioPagoItem(int codMedio, String nombre) {
        @Override
        public String toString() {
            return nombre;
        }
    }

    public record CargoFila(int idCargo, LocalDateTime fechaHora, String servicio, int cantidad,
                            BigDecimal costoUnitario, BigDecimal subtotal, Integer numFactura) {}

    public record ResumenAtencion(int numAtencion, LocalDate fecha, String estadoAtencion,
                                    String paciente, String tipoConsulta, BigDecimal costoBase,
                                    BigDecimal porcentajeDescuento, BigDecimal totalServicios,
                                    BigDecimal totalNeto, Integer numFactura, String estadoFactura,
                                    BigDecimal totalPagado, BigDecimal saldoPendiente) {}

    public List<ServicioItem> listarServicios() throws SQLException {
        String sql = "SELECT cod_servicio, nombre, costo_unitario FROM public.srv_adicional ORDER BY nombre";
        List<ServicioItem> lista = new ArrayList<>();
        try (Connection con = Conexion.obtener();
                PreparedStatement ps = con.prepareStatement(sql);
                ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                lista.add(new ServicioItem(
                        rs.getInt("cod_servicio"),
                        rs.getString("nombre"),
                        rs.getBigDecimal("costo_unitario")));
            }
        }
        return lista;
    }

    public List<MedioPagoItem> listarMediosPago() throws SQLException {
        String sql = "SELECT cod_medio, nombre FROM public.medio_pago ORDER BY cod_medio";
        List<MedioPagoItem> lista = new ArrayList<>();
        try (Connection con = Conexion.obtener();
                PreparedStatement ps = con.prepareStatement(sql);
                ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                lista.add(new MedioPagoItem(rs.getInt("cod_medio"), rs.getString("nombre")));
            }
        }
        return lista;
    }

    public List<CargoFila> listarCargosPorAtencion(int numAtencion) throws SQLException {
        String sql = """
            SELECT
                C.ID_CARGO,
                C.F_HORA,
                S.NOMBRE,
                C.CANTIDAD,
                S.COSTO_UNITARIO,
                (C.CANTIDAD * S.COSTO_UNITARIO) AS SUBTOTAL,
                C.NUM_FACTURA
            FROM
                PUBLIC.CARGO C
                JOIN PUBLIC.SRV_ADICIONAL S ON S.COD_SERVICIO = C.COD_SERVICIO
            WHERE
                C.NUM_ATENCION = ?
            ORDER BY
                C.ID_CARGO""";
        List<CargoFila> lista = new ArrayList<>();
        try (Connection con = Conexion.obtener();
                PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, numAtencion);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Integer numFac = rs.getObject("num_factura") == null ? null : rs.getInt("num_factura");
                    lista.add(new CargoFila(
                            rs.getInt("id_cargo"),
                            rs.getTimestamp("f_hora").toLocalDateTime(),
                            rs.getString("nombre"),
                            rs.getInt("cantidad"),
                            rs.getBigDecimal("costo_unitario"),
                            rs.getBigDecimal("subtotal"),
                            numFac));
                }
            }
        }
        return lista;
    }

    public ResumenAtencion obtenerResumenAtencion(int numAtencion) throws SQLException {
        String sql = """
            SELECT
                A.NUM_ATENCION,
                A.FECHA,
                A.ESTADO AS ESTADO_ATENCION,
                PER.NOMBRES || ' ' || PER.APELLIDOS AS PACIENTE,
                TC.NOMBRE AS TIPO_CONSULTA,
                TC.COSTO_BASE,
                COALESCE(
                    (
                        SELECT
                            MAX(D.PORCENTAJE)
                        FROM
                            PUBLIC.EMP_CONVENIO EC
                            JOIN PUBLIC.DESCUENTO D ON D.NIT = EC.NIT
                        WHERE
                            EC.NIT = P.NIT
                            AND EC.ESTADO = 'activo'
                            AND A.FECHA BETWEEN D.F_INICIO AND D.F_FIN
                    ),
                    0
                ) AS PORCENTAJE_DESC,
                COALESCE(
                    (
                        SELECT
                            SUM(C.CANTIDAD * S.COSTO_UNITARIO)
                        FROM
                            PUBLIC.CARGO C
                            JOIN PUBLIC.SRV_ADICIONAL S ON S.COD_SERVICIO = C.COD_SERVICIO
                        WHERE
                            C.NUM_ATENCION = A.NUM_ATENCION
                    ),
                    0
                ) AS TOTAL_SERVICIOS,
                F.NUM_FACTURA,
                F.ESTADO AS ESTADO_FACTURA,
                COALESCE(
                    (
                        SELECT
                            SUM(PG.VALOR)
                        FROM
                            PUBLIC.PAGO PG
                        WHERE
                            PG.NUM_FACTURA = F.NUM_FACTURA
                    ),
                    0
                ) AS TOTAL_PAGADO
            FROM
                PUBLIC.ATENCION A
                JOIN PUBLIC.PACIENTE P ON P.N_IDENTIFICACION = A.N_ID_PACIENTE
                JOIN PUBLIC.PERSONA PER ON PER.N_IDENTIFICACION = P.N_IDENTIFICACION
                JOIN PUBLIC.TIPO_CONSULTA TC ON TC.COD_TIPO = A.COD_TIPO
                LEFT JOIN PUBLIC.FACTURA F ON F.NUM_ATENCION = A.NUM_ATENCION
            WHERE
                A.NUM_ATENCION = ?""";
        try (Connection con = Conexion.obtener();
                PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, numAtencion);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                BigDecimal costoBase = rs.getBigDecimal("costo_base");
                BigDecimal pctDesc = rs.getBigDecimal("porcentaje_desc");
                BigDecimal totalServicios = rs.getBigDecimal("total_servicios");

                BigDecimal bruto = costoBase.add(totalServicios);
                BigDecimal descuento = bruto.multiply(pctDesc)
                        .divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
                BigDecimal totalNeto = bruto.subtract(descuento).max(BigDecimal.ZERO);

                BigDecimal totalPagado = rs.getBigDecimal("total_pagado");
                BigDecimal saldo = totalNeto.subtract(totalPagado).max(BigDecimal.ZERO);
                Integer numFactura = rs.getObject("num_factura") == null ? null : rs.getInt("num_factura");

                return new ResumenAtencion(
                        rs.getInt("num_atencion"),
                        rs.getDate("fecha").toLocalDate(),
                        rs.getString("estado_atencion"),
                        rs.getString("paciente"),
                        rs.getString("tipo_consulta"),
                        costoBase,
                        pctDesc,
                        totalServicios,
                        totalNeto,
                        numFactura,
                        rs.getString("estado_factura"),
                        totalPagado,
                        saldo);
            }
        }
    }

    public int agregarCargo(int numAtencion, int codServicio, int cantidad) throws SQLException {
        if (cantidad <= 0) {
            throw new IllegalArgumentException("La cantidad debe ser mayor a 0.");
        }
        try (Connection con = Conexion.obtener()) {
            con.setAutoCommit(false);
            try {
                int nuevoId = siguienteId(con, "SELECT COALESCE(MAX(id_cargo), 0) + 1 FROM public.cargo");
                String sql = """
                        INSERT INTO public.cargo (id_cargo, f_hora, cantidad, num_atencion, cod_servicio, num_factura)
                        VALUES (?, ?, ?, ?, ?, NULL)
                        """;
                try (PreparedStatement ps = con.prepareStatement(sql)) {
                    ps.setInt(1, nuevoId);
                    ps.setTimestamp(2, Timestamp.valueOf(LocalDateTime.now()));
                    ps.setInt(3, cantidad);
                    ps.setInt(4, numAtencion);
                    ps.setInt(5, codServicio);
                    ps.executeUpdate();
                }
                con.commit();
                return nuevoId;
            } catch (SQLException e) {
                con.rollback();
                throw e;
            }
        }
    }

    public int generarFactura(int numAtencion) throws SQLException {
        ResumenAtencion r = obtenerResumenAtencion(numAtencion);
        if (r == null) {
            throw new IllegalStateException("No existe la atención #" + numAtencion);
        }
        if (r.numFactura() != null) {
            throw new IllegalStateException("La atención ya tiene la factura #" + r.numFactura());
        }

        try (Connection con = Conexion.obtener()) {
            con.setAutoCommit(false);
            try {
                int numFactura = siguienteId(con, "SELECT COALESCE(MAX(num_factura), 0) + 1 FROM public.factura");
                String sqlFac = """
                        INSERT INTO public.factura (num_factura, f_emision, estado, num_atencion)
                        VALUES (?, CURRENT_DATE, 'pendiente', ?)
                        """;
                try (PreparedStatement ps = con.prepareStatement(sqlFac)) {
                    ps.setInt(1, numFactura);
                    ps.setInt(2, numAtencion);
                    ps.executeUpdate();
                }

                // Asociar cargos pendientes de esta atención a la factura
                String sqlCargo = "UPDATE public.cargo SET num_factura = ? WHERE num_atencion = ? AND num_factura IS NULL";
                try (PreparedStatement ps = con.prepareStatement(sqlCargo)) {
                    ps.setInt(1, numFactura);
                    ps.setInt(2, numAtencion);
                    ps.executeUpdate();
                }

                // Crear registro inicial en deuda si el total es mayor a 0
                if (r.totalNeto().compareTo(BigDecimal.ZERO) > 0) {
                    int idDeuda = siguienteId(con, "SELECT COALESCE(MAX(id_deuda), 0) + 1 FROM public.deuda");
                    String sqlDeuda = """
                            INSERT INTO public.deuda (id_deuda, saldo_pendiente, estado, num_factura)
                            VALUES (?, ?, 'vigente', ?)
                            """;
                    try (PreparedStatement ps = con.prepareStatement(sqlDeuda)) {
                        ps.setInt(1, idDeuda);
                        ps.setBigDecimal(2, r.totalNeto());
                        ps.setInt(3, numFactura);
                        ps.executeUpdate();
                    }
                } else {
                    String sqlPagada = "UPDATE public.factura SET estado = 'pagada' WHERE num_factura = ?";
                    try (PreparedStatement ps = con.prepareStatement(sqlPagada)) {
                        ps.setInt(1, numFactura);
                        ps.executeUpdate();
                    }
                }

                con.commit();
                return numFactura;
            } catch (SQLException e) {
                con.rollback();
                throw e;
            }
        }
    }

    public int registrarPago(int numAtencion, int codMedio, BigDecimal valor) throws SQLException {
        if (valor == null || valor.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("El valor del pago debe ser mayor a 0.");
        }
        ResumenAtencion r = obtenerResumenAtencion(numAtencion);
        if (r == null || r.numFactura() == null) {
            throw new IllegalStateException("Primero debe generar la factura de la atención.");
        }
        if (valor.compareTo(r.saldoPendiente()) > 0) {
            throw new IllegalArgumentException("El pago ($" + valor + ") supera el saldo pendiente ($" + r.saldoPendiente() + ").");
        }

        int numFactura = r.numFactura();
        BigDecimal nuevoSaldo = r.saldoPendiente().subtract(valor).max(BigDecimal.ZERO);
        String estadoDeuda = nuevoSaldo.compareTo(BigDecimal.ZERO) == 0 ? "saldada" : "vigente";
        String estadoFactura = nuevoSaldo.compareTo(BigDecimal.ZERO) == 0 ? "pagada" : "pendiente";

        try (Connection con = Conexion.obtener()) {
            con.setAutoCommit(false);
            try {
                int numPago = siguienteId(con,
                        "SELECT COALESCE(MAX(num_pago), 0) + 1 FROM public.pago WHERE num_factura = " + numFactura);

                String sqlPago = """
                        INSERT INTO public.pago (num_factura, num_pago, f_hora, valor, cod_medio)
                        VALUES (?, ?, ?, ?, ?)
                        """;
                try (PreparedStatement ps = con.prepareStatement(sqlPago)) {
                    ps.setInt(1, numFactura);
                    ps.setInt(2, numPago);
                    ps.setTimestamp(3, Timestamp.valueOf(LocalDateTime.now()));
                    ps.setBigDecimal(4, valor);
                    ps.setInt(5, codMedio);
                    ps.executeUpdate();
                }

                String sqlDeuda = "UPDATE public.deuda SET saldo_pendiente = ?, estado = ? WHERE num_factura = ?";
                try (PreparedStatement ps = con.prepareStatement(sqlDeuda)) {
                    ps.setBigDecimal(1, nuevoSaldo);
                    ps.setString(2, estadoDeuda);
                    ps.setInt(3, numFactura);
                    ps.executeUpdate();
                }

                String sqlFac = "UPDATE public.factura SET estado = ? WHERE num_factura = ?";
                try (PreparedStatement ps = con.prepareStatement(sqlFac)) {
                    ps.setString(1, estadoFactura);
                    ps.setInt(2, numFactura);
                    ps.executeUpdate();
                }

                con.commit();
                return numPago;
            } catch (SQLException e) {
                con.rollback();
                throw e;
            }
        }
    }

    private int siguienteId(Connection con, String sql) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(sql);
                ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getInt(1);
        }
    }
}