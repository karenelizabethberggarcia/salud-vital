package saludvital.vista.administracion;

import saludvital.dao.TipoConsultaDAO;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.math.BigDecimal;
import java.sql.SQLException;

public class AdminCostosPanel extends JPanel {

    private final TipoConsultaDAO dao = new TipoConsultaDAO();

    private final DefaultTableModel modelo = new DefaultTableModel(
            new String[]{"Código", "Tipo de Consulta", "Costo Base Vigente"}, 0
    ) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable tabla = new JTable(modelo);
    private final JTextField txtNuevoCosto = new JTextField(12);

    public AdminCostosPanel() {
        setLayout(new BorderLayout(0, 8));
        setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));

        add(new JScrollPane(tabla), BorderLayout.CENTER);
        add(construirPanelInferior(), BorderLayout.SOUTH);

        tabla.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && tabla.getSelectedRow() >= 0) {
                Object valor = modelo.getValueAt(tabla.getSelectedRow(), 2);
                txtNuevoCosto.setText(valor != null ? valor.toString() : "");
            }
        });

        cargar();
    }

    private JPanel construirPanelInferior() {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 4));
        p.setBorder(BorderFactory.createTitledBorder("Actualizar Costo Base"));

        JButton btnRefrescar = new JButton("Refrescar");
        JButton btnGuardar = new JButton("Guardar Nuevo Costo");

        btnRefrescar.addActionListener(e -> cargar());
        btnGuardar.addActionListener(e -> guardar());

        p.add(new JLabel("Nuevo costo ($):"));
        p.add(txtNuevoCosto);
        p.add(btnRefrescar);
        p.add(btnGuardar);
        return p;
    }

    private void cargar() {
        try {
            modelo.setRowCount(0);
            for (Object[] fila : dao.listar()) {
                modelo.addRow(fila);
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Error cargando tipos de consulta: " + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void guardar() {
        int fila = tabla.getSelectedRow();
        if (fila < 0) {
            JOptionPane.showMessageDialog(this, "Selecciona un tipo de consulta de la tabla.",
                    "Aviso", JOptionPane.WARNING_MESSAGE);
            return;
        }
        String texto = txtNuevoCosto.getText().trim();
        if (texto.isEmpty()) {
            JOptionPane.showMessageDialog(this, "El costo no puede estar vacío.",
                    "Validación", JOptionPane.WARNING_MESSAGE);
            return;
        }
        try {
            int codTipo = (int) modelo.getValueAt(fila, 0);
            BigDecimal nuevoCosto = new BigDecimal(texto);
            if (nuevoCosto.compareTo(BigDecimal.ZERO) < 0) {
                JOptionPane.showMessageDialog(this, "El costo no puede ser negativo.",
                        "Validación", JOptionPane.WARNING_MESSAGE);
                return;
            }
            dao.actualizarCosto(codTipo, nuevoCosto);
            JOptionPane.showMessageDialog(this, "Costo actualizado correctamente.",
                    "Listo", JOptionPane.INFORMATION_MESSAGE);
            cargar();
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Ingresa un número válido para el costo.",
                    "Validación", JOptionPane.WARNING_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error actualizando costo: " + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }
}