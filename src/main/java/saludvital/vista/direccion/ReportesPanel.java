package saludvital.vista.direccion;

import saludvital.dao.ReportesDAO;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

public class ReportesPanel extends JPanel {

    private final ReportesDAO dao = new ReportesDAO();

    // Pestaña 1: Citas de paciente
    private final JTextField txtIdPaciente = new JTextField(12);
    private final JTextField txtDesdeCitas = new JTextField(10);
    private final JTextField txtHastaCitas = new JTextField(10);
    private final JComboBox<String> cbEstadoCita = new JComboBox<>(
            new String[]{"", "programada", "en curso", "atendida", "cancelada"});
    private final DefaultTableModel modCitas = crearModelo(
            "N° Atención", "Fecha", "Hora", "Médico", "Tipo Consulta", "Estado");

    // Pestaña 2: Consolidado mensual de servicios
    private final JSpinner spMes = new JSpinner(new SpinnerNumberModel(LocalDate.now().getMonthValue(), 1, 12, 1));
    private final JSpinner spAnio = new JSpinner(new SpinnerNumberModel(LocalDate.now().getYear(), 2020, 2035, 1));
    private final DefaultTableModel modServicios = crearModelo(
            "Servicio", "Tipo Servicio", "Total Recaudado");

    // Pestaña 3: Tasa de cancelación por especialidad
    private final JTextField txtDesdeCanc = new JTextField(LocalDate.now().withDayOfMonth(1).toString(), 10);
    private final JTextField txtHastaCanc = new JTextField(LocalDate.now().toString(), 10);
    private final DefaultTableModel modCancelacion = crearModelo(
            "Especialidad", "Total Citas", "Canceladas", "Tasa Cancelación");

    // Pestaña 4: Listado de servicios y especialidades
    private final DefaultTableModel modCatServicios = crearModelo(
            "Código", "Servicio", "Tipo Servicio", "Costo Unitario");
    private final DefaultTableModel modCatEspecialidades = crearModelo(
            "Código", "Especialidad", "Médicos Activos");

    // Pestaña 5: Porcentaje de ocupación de los médicos
    private final JTextField txtDesdeOcup = new JTextField(LocalDate.now().withDayOfMonth(1).toString(), 10);
    private final JTextField txtHastaOcup = new JTextField(LocalDate.now().toString(), 10);
    private final DefaultTableModel modOcupacion = crearModelo(
            "Médico", "Especialidad", "Total Atenciones", "Atendidas", "Ocupación");

    // Pestaña 6: Servicios más solicitados
    private final JTextField txtDesdeSol = new JTextField(LocalDate.now().withDayOfMonth(1).toString(), 10);
    private final JTextField txtHastaSol = new JTextField(LocalDate.now().toString(), 10);
    private final DefaultTableModel modSolicitados = crearModelo(
            "Servicio", "Tipo Servicio", "Total Solicitado", "Valor Total");

    public ReportesPanel() {
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Citas de Paciente", construirTabCitas());
        tabs.addTab("Ingresos por Servicios", construirTabServicios());
        tabs.addTab("Tasa de Cancelación", construirTabCancelacion());
        tabs.addTab("Servicios y Especialidades", construirTabCatalogos());
        tabs.addTab("Ocupación de Médicos", construirTabOcupacion());
        tabs.addTab("Servicios más Solicitados", construirTabSolicitados());
        add(tabs, BorderLayout.CENTER);

        cargarCatalogos();
    }

    private JPanel construirTabCitas() {
        JPanel p = new JPanel(new BorderLayout(6, 6));
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton btnBuscar = new JButton("Consultar");

        top.add(new JLabel("ID Paciente:"));
        top.add(txtIdPaciente);
        top.add(new JLabel("Desde (opc.):"));
        top.add(txtDesdeCitas);
        top.add(new JLabel("Hasta (opc.):"));
        top.add(txtHastaCitas);
        top.add(new JLabel("Estado:"));
        top.add(cbEstadoCita);
        top.add(btnBuscar);

        p.add(top, BorderLayout.NORTH);
        p.add(new JScrollPane(new JTable(modCitas)), BorderLayout.CENTER);

        btnBuscar.addActionListener(e -> cargarCitas());
        return p;
    }

    private JPanel construirTabServicios() {
        JPanel p = new JPanel(new BorderLayout(6, 6));
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton btnBuscar = new JButton("Consultar");

        top.add(new JLabel("Mes:"));
        top.add(spMes);
        top.add(new JLabel("Año:"));
        top.add(spAnio);
        top.add(btnBuscar);

        p.add(top, BorderLayout.NORTH);
        p.add(new JScrollPane(new JTable(modServicios)), BorderLayout.CENTER);

        btnBuscar.addActionListener(e -> cargarServicios());
        return p;
    }

    private JPanel construirTabCancelacion() {
        JPanel p = new JPanel(new BorderLayout(6, 6));
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton btnBuscar = new JButton("Consultar");

        top.add(new JLabel("Desde (AAAA-MM-DD):"));
        top.add(txtDesdeCanc);
        top.add(new JLabel("Hasta:"));
        top.add(txtHastaCanc);
        top.add(btnBuscar);

        p.add(top, BorderLayout.NORTH);
        p.add(new JScrollPane(new JTable(modCancelacion)), BorderLayout.CENTER);

        btnBuscar.addActionListener(e -> cargarCancelacion());
        return p;
    }

    private JPanel construirTabCatalogos() {
        JPanel p = new JPanel(new BorderLayout(6, 6));
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton btnRefrescar = new JButton("Actualizar listados");
        top.add(btnRefrescar);
        p.add(top, BorderLayout.NORTH);

        JPanel centro = new JPanel(new GridLayout(1, 2, 10, 0));

        JPanel pSrv = new JPanel(new BorderLayout(4, 4));
        pSrv.setBorder(BorderFactory.createTitledBorder("Servicios Adicionales"));
        pSrv.add(new JScrollPane(new JTable(modCatServicios)), BorderLayout.CENTER);

        JPanel pEsp = new JPanel(new BorderLayout(4, 4));
        pEsp.setBorder(BorderFactory.createTitledBorder("Especialidades"));
        pEsp.add(new JScrollPane(new JTable(modCatEspecialidades)), BorderLayout.CENTER);

        centro.add(pSrv);
        centro.add(pEsp);
        p.add(centro, BorderLayout.CENTER);

        btnRefrescar.addActionListener(e -> cargarCatalogos());
        return p;
    }

    private JPanel construirTabOcupacion() {
        JPanel p = new JPanel(new BorderLayout(6, 6));
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton btnBuscar = new JButton("Consultar");

        top.add(new JLabel("Desde (AAAA-MM-DD):"));
        top.add(txtDesdeOcup);
        top.add(new JLabel("Hasta:"));
        top.add(txtHastaOcup);
        top.add(btnBuscar);

        p.add(top, BorderLayout.NORTH);
        p.add(new JScrollPane(new JTable(modOcupacion)), BorderLayout.CENTER);

        btnBuscar.addActionListener(e -> cargarOcupacion());
        return p;
    }

    private JPanel construirTabSolicitados() {
        JPanel p = new JPanel(new BorderLayout(6, 6));
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton btnBuscar = new JButton("Consultar");

        top.add(new JLabel("Desde (AAAA-MM-DD):"));
        top.add(txtDesdeSol);
        top.add(new JLabel("Hasta:"));
        top.add(txtHastaSol);
        top.add(btnBuscar);

        p.add(top, BorderLayout.NORTH);
        p.add(new JScrollPane(new JTable(modSolicitados)), BorderLayout.CENTER);

        btnBuscar.addActionListener(e -> cargarSolicitados());
        return p;
    }

    private void cargarCitas() {
        String id = txtIdPaciente.getText().trim();
        if (id.isEmpty()) {
            mostrarError("Ingrese la identificación del paciente.");
            return;
        }
        try {
            if (!dao.existePaciente(id)) {
                mostrarError("No existe un paciente con ID: " + id);
                return;
            }
            LocalDate desde = txtDesdeCitas.getText().trim().isEmpty() ? null : LocalDate.parse(txtDesdeCitas.getText().trim());
            LocalDate hasta = txtHastaCitas.getText().trim().isEmpty() ? null : LocalDate.parse(txtHastaCitas.getText().trim());
            String estado = (String) cbEstadoCita.getSelectedItem();

            modCitas.setRowCount(0);
            for (Object[] fila : dao.citasDePaciente(id, desde, hasta, estado)) {
                modCitas.addRow(fila);
            }
        } catch (DateTimeParseException ex) {
            mostrarError("Use formato de fecha AAAA-MM-DD.");
        } catch (SQLException ex) {
            mostrarError("Error al consultar citas: " + ex.getMessage());
        }
    }

    private void cargarServicios() {
        try {
            int mes = (Integer) spMes.getValue();
            int anio = (Integer) spAnio.getValue();
            modServicios.setRowCount(0);
            for (Object[] fila : dao.consolidadoServicios(mes, anio)) {
                modServicios.addRow(fila);
            }
        } catch (SQLException ex) {
            mostrarError("Error al consultar servicios: " + ex.getMessage());
        }
    }

    private void cargarCancelacion() {
        try {
            LocalDate desde = LocalDate.parse(txtDesdeCanc.getText().trim());
            LocalDate hasta = LocalDate.parse(txtHastaCanc.getText().trim());
            modCancelacion.setRowCount(0);
            for (Object[] fila : dao.tasaCancelacion(desde, hasta)) {
                modCancelacion.addRow(fila);
            }
        } catch (DateTimeParseException ex) {
            mostrarError("Use formato de fecha AAAA-MM-DD.");
        } catch (SQLException ex) {
            mostrarError("Error al consultar tasa de cancelación: " + ex.getMessage());
        }
    }

    private void cargarCatalogos() {
        try {
            modCatServicios.setRowCount(0);
            for (Object[] fila : dao.listarServiciosAdicionales()) {
                modCatServicios.addRow(fila);
            }
            modCatEspecialidades.setRowCount(0);
            for (Object[] fila : dao.listarEspecialidades()) {
                modCatEspecialidades.addRow(fila);
            }
        } catch (SQLException ex) {
            mostrarError("Error al cargar servicios y especialidades: " + ex.getMessage());
        }
    }

    private void cargarOcupacion() {
        try {
            LocalDate desde = LocalDate.parse(txtDesdeOcup.getText().trim());
            LocalDate hasta = LocalDate.parse(txtHastaOcup.getText().trim());
            modOcupacion.setRowCount(0);
            for (Object[] fila : dao.porcentajeOcupacionMedicos(desde, hasta)) {
                modOcupacion.addRow(fila);
            }
        } catch (DateTimeParseException ex) {
            mostrarError("Use formato de fecha AAAA-MM-DD.");
        } catch (SQLException ex) {
            mostrarError("Error al consultar ocupación de médicos: " + ex.getMessage());
        }
    }

    private void cargarSolicitados() {
        try {
            LocalDate desde = LocalDate.parse(txtDesdeSol.getText().trim());
            LocalDate hasta = LocalDate.parse(txtHastaSol.getText().trim());
            modSolicitados.setRowCount(0);
            for (Object[] fila : dao.serviciosMasSolicitados(desde, hasta)) {
                modSolicitados.addRow(fila);
            }
        } catch (DateTimeParseException ex) {
            mostrarError("Use formato de fecha AAAA-MM-DD.");
        } catch (SQLException ex) {
            mostrarError("Error al consultar servicios más solicitados: " + ex.getMessage());
        }
    }

    private static DefaultTableModel crearModelo(Object... columnas) {
        return new DefaultTableModel(columnas, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    private void mostrarError(String msg) {
        JOptionPane.showMessageDialog(this, msg, "Reportes", JOptionPane.ERROR_MESSAGE);
    }
}