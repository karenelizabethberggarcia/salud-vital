package saludvital.vista.direccion;

import saludvital.dao.ReportesDAO;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.sql.SQLException;

public class DeudasPanel extends JPanel {

    private final ReportesDAO dao = new ReportesDAO();
    private final JComboBox<String> cbEstado = new JComboBox<>(new String[]{"vigente", "saldada", "todas"});
    private final JLabel lblTotal = new JLabel("Total saldo pendiente (vigentes en lista): $0.00");
    private final DefaultTableModel modelo = new DefaultTableModel(
            new Object[]{"ID Deuda", "Factura", "Atención", "Emisión", "ID Paciente", "Paciente", "Saldo Pendiente", "Estado"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };

    public DeudasPanel() {
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton btnActualizar = new JButton("Actualizar");
        top.add(new JLabel("Estado:"));
        top.add(cbEstado);
        top.add(btnActualizar);

        add(top, BorderLayout.NORTH);
        add(new JScrollPane(new JTable(modelo)), BorderLayout.CENTER);
        add(lblTotal, BorderLayout.SOUTH);

        btnActualizar.addActionListener(e -> cargar());
        cbEstado.addActionListener(e -> cargar());
        cargar();
    }

    private void cargar() {
        String estado = (String) cbEstado.getSelectedItem();
        try {
            modelo.setRowCount(0);
            BigDecimal total = BigDecimal.ZERO;
            for (Object[] fila : dao.listarDeudas(estado)) {
                modelo.addRow(fila);
                if ("vigente".equalsIgnoreCase(String.valueOf(fila[7]))) {
                    total = total.add((BigDecimal) fila[6]);
                }
            }
            lblTotal.setText("Total saldo pendiente (vigentes en lista): $" + total);
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Error al cargar deudas: " + ex.getMessage(),
                    "Deudas", JOptionPane.ERROR_MESSAGE);
        }
    }
}