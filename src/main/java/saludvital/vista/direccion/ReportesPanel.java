package saludvital.vista.direccion;

import saludvital.dao.ReportesDAO;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public class ReportesPanel extends JPanel {

    private final ReportesDAO dao = new ReportesDAO();

    public ReportesPanel() {
        setLayout(new BorderLayout());
        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Citas de un Paciente", crearTabCitasPaciente());
        tabs.addTab("Consolidado Servicios", crearTabConsolidadoServicios());
        tabs.addTab("Tasa de Cancelación", crearTabTasaCancelacion());
        add(tabs, BorderLayout.CENTER);
    }

    // --- 1. Informe de citas de un paciente ---
    private JPanel crearTabCitasPaciente() {
        JPanel panel = new JPanel(new BorderLayout(0, 8));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));

        JTextField txtId = new JTextField(12);
        JTextField txtDesde = new JTextField("2026-12-01", 9);
        JTextField txtHasta = new JTextField("2026-12-31", 9);
        JComboBox<String> cmbEstado = new JComboBox<>(
                new String[]{"Todos", "programada", "en curso", "atendida", "cancelada"});
        JButton btnBuscar = new JButton("Consultar");

        JPanel filtros = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        filtros.setBorder(BorderFactory.createTitledBorder("Filtros"));
        filtros.add(new JLabel("ID Paciente:"));
        filtros.add(txtId);
        filtros.add(new JLabel("Desde:"));
        filtros.add(txtDesde);
        filtros.add(new JLabel("Hasta:"));
        filtros.add(txtHasta);
        filtros.add(new JLabel("Estado:"));
        filtros.add(cmbEstado);
        filtros.add(btnBuscar);

        DefaultTableModel modelo = new DefaultTableModel(
                new String[]{"N° Atención", "Fecha", "Hora", "Médico", "Tipo Consulta", "Estado"}, 0) {
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };
        JTable tabla = new JTable(modelo);

        btnBuscar.addActionListener(e -> {
            String id = txtId.getText().trim();
            if (id.isEmpty()) {
                JOptionPane.showMessageDialog(panel, "Ingresa el ID del paciente.",
                        "Aviso", JOptionPane.WARNING_MESSAGE);
                return;
            }
            try {
                if (!dao.existePaciente(id)) {
                    modelo.setRowCount(0);
                    JOptionPane.showMessageDialog(panel, "No existe un paciente con ID " + id,
                            "No encontrado", JOptionPane.ERROR_MESSAGE);
                    return;
                }
                LocalDate desde = txtDesde.getText().trim().isEmpty() ? null : LocalDate.parse(txtDesde.getText().trim());
                LocalDate hasta = txtHasta.getText().trim().isEmpty() ? null : LocalDate.parse(txtHasta.getText().trim());
                String estado = "Todos".equals(cmbEstado.getSelectedItem())
                        ? null : (String) cmbEstado.getSelectedItem();

                List<Object[]> filas = dao.citasDePaciente(id, desde, hasta, estado);
                modelo.setRowCount(0);
                for (Object[] f : filas) {
                    modelo.addRow(f);
                }
                if (filas.isEmpty()) {
                    JOptionPane.showMessageDialog(panel, "No hay citas con los filtros indicados.",
                            "Sin resultados", JOptionPane.INFORMATION_MESSAGE);
                }
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(panel, "Error consultando citas: " + ex.getMessage(),
                        "Error", JOptionPane.ERROR_MESSAGE);
            }
        });

        panel.add(filtros, BorderLayout.NORTH);
        panel.add(new JScrollPane(tabla), BorderLayout.CENTER);
        return panel;
    }

    // --- 2. Consolidado mensual de ingresos por servicios adicionales ---
    private JPanel crearTabConsolidadoServicios() {
        JPanel panel = new JPanel(new BorderLayout(0, 8));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));

        JComboBox<Integer> cmbMes = new JComboBox<>(new Integer[]{1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12});
        cmbMes.setSelectedItem(12);
        JTextField txtAnio = new JTextField("2026", 6);
        JButton btnBuscar = new JButton("Generar Consolidado");
        JLabel lblTotal = new JLabel("Total general del mes: $0.00");

        JPanel filtros = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        filtros.setBorder(BorderFactory.createTitledBorder("Periodo"));
        filtros.add(new JLabel("Mes:"));
        filtros.add(cmbMes);
        filtros.add(new JLabel("Año:"));
        filtros.add(txtAnio);
        filtros.add(btnBuscar);

        DefaultTableModel modelo = new DefaultTableModel(
                new String[]{"Servicio Adicional", "Tipo de Servicio", "Total Recaudado ($)"}, 0) {
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };
        JTable tabla = new JTable(modelo);

        btnBuscar.addActionListener(e -> {
            try {
                int mes = (int) cmbMes.getSelectedItem();
                int anio = Integer.parseInt(txtAnio.getText().trim());
                List<Object[]> filas = dao.consolidadoServicios(mes, anio);
                modelo.setRowCount(0);
                BigDecimal total = BigDecimal.ZERO;
                for (Object[] f : filas) {
                    modelo.addRow(f);
                    total = total.add((BigDecimal) f[2]);
                }
                lblTotal.setText("Total general del mes: $" + total);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(panel, "Error generando consolidado: " + ex.getMessage(),
                        "Error", JOptionPane.ERROR_MESSAGE);
            }
        });

        JPanel sur = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        sur.add(lblTotal);

        panel.add(filtros, BorderLayout.NORTH);
        panel.add(new JScrollPane(tabla), BorderLayout.CENTER);
        panel.add(sur, BorderLayout.SOUTH);
        return panel;
    }

    // --- 3. Tasa de cancelación de citas ---
    private JPanel crearTabTasaCancelacion() {
        JPanel panel = new JPanel(new BorderLayout(0, 8));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));

        JTextField txtDesde = new JTextField("2026-12-01", 9);
        JTextField txtHasta = new JTextField("2026-12-31", 9);
        JButton btnBuscar = new JButton("Calcular Tasa");
        JLabel lblTotal = new JLabel("Tasa global del periodo: -");

        JPanel filtros = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        filtros.setBorder(BorderFactory.createTitledBorder("Periodo"));
        filtros.add(new JLabel("Desde:"));
        filtros.add(txtDesde);
        filtros.add(new JLabel("Hasta:"));
        filtros.add(txtHasta);
        filtros.add(btnBuscar);

        DefaultTableModel modelo = new DefaultTableModel(
                new String[]{"Especialidad", "Total Citas", "Canceladas", "Tasa de Cancelación"}, 0) {
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };
        JTable tabla = new JTable(modelo);

        btnBuscar.addActionListener(e -> {
            try {
                LocalDate desde = LocalDate.parse(txtDesde.getText().trim());
                LocalDate hasta = LocalDate.parse(txtHasta.getText().trim());
                List<Object[]> filas = dao.tasaCancelacion(desde, hasta);
                modelo.setRowCount(0);
                int totalCitas = 0;
                int totalCanceladas = 0;
                for (Object[] f : filas) {
                    modelo.addRow(f);
                    totalCitas += (int) f[1];
                    totalCanceladas += (int) f[2];
                }
                if (totalCitas == 0) {
                    lblTotal.setText("No hay citas agendadas en este periodo.");
                } else {
                    double pct = (totalCanceladas * 100.0) / totalCitas;
                    lblTotal.setText(String.format("Tasa global del periodo: %.2f %% (%d de %d)",
                            pct, totalCanceladas, totalCitas));
                }
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(panel, "Error calculando tasa: " + ex.getMessage(),
                        "Error", JOptionPane.ERROR_MESSAGE);
            }
        });

        JPanel sur = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        sur.add(lblTotal);

        panel.add(filtros, BorderLayout.NORTH);
        panel.add(new JScrollPane(tabla), BorderLayout.CENTER);
        panel.add(sur, BorderLayout.SOUTH);
        return panel;
    }
}