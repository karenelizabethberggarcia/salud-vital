package saludvital.vista.recepcion;

import saludvital.dao.CatalogoDAO;
import saludvital.dao.ConsultaCostosDAO;
import saludvital.modelo.Opcion;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.SQLException;
import java.util.List;

public class CostosDescuentosPanel extends JPanel {

    private final ConsultaCostosDAO dao = new ConsultaCostosDAO();
    private final CatalogoDAO catalogos = new CatalogoDAO();

    private final JComboBox<Opcion> cmbTipoConsulta = new JComboBox<>();
    private final JTextField txtIdPaciente = new JTextField(15);

    private final JLabel lblCostoBase = new JLabel("$0.00");
    private final JLabel lblDescuentoPct = new JLabel("0% ($0.00)");
    private final JLabel lblTotalPagar = new JLabel("$0.00");

    private final DefaultTableModel modeloDescuentos = new DefaultTableModel(
            new String[]{"NIT", "Empresa Convenio", "Estado Convenio", "Descuento (%)",
                    "F. Inicio", "F. Fin", "Vigente Hoy"}, 0
    ) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable tablaDescuentos = new JTable(modeloDescuentos);

    public CostosDescuentosPanel() {
        setLayout(new BorderLayout(0, 10));
        setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));

        add(construirPanelSuperior(), BorderLayout.NORTH);
        add(construirTablaDescuentos(), BorderLayout.CENTER);
        add(construirResumenTotal(), BorderLayout.SOUTH);

        cargarTiposConsulta();
        mostrarCostoBase();
    }

    private JPanel construirPanelSuperior() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setBorder(BorderFactory.createTitledBorder("Consulta de Costo de Consulta y Descuentos"));
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(5, 6, 5, 6);
        c.anchor = GridBagConstraints.WEST;

        c.gridx = 0; c.gridy = 0;
        p.add(new JLabel("Tipo de consulta:"), c);
        c.gridx = 1; c.weightx = 1.0; c.fill = GridBagConstraints.HORIZONTAL;
        p.add(cmbTipoConsulta, c);

        JButton btnVerCosto = new JButton("Ver Costo Base");
        btnVerCosto.addActionListener(e -> mostrarCostoBase());
        c.gridx = 2; c.weightx = 0.0; c.fill = GridBagConstraints.NONE;
        p.add(btnVerCosto, c);

        c.gridx = 0; c.gridy = 1;
        p.add(new JLabel("ID Paciente:"), c);
        c.gridx = 1; c.weightx = 1.0; c.fill = GridBagConstraints.HORIZONTAL;
        p.add(txtIdPaciente, c);

        JPanel botones = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        JButton btnVerDescuentos = new JButton("Consultar Descuentos");
        JButton btnCalcularTotal = new JButton("Calcular Costo Total");

        btnVerDescuentos.addActionListener(e -> consultarDescuentos());
        btnCalcularTotal.addActionListener(e -> calcularTotal());

        botones.add(btnVerDescuentos);
        botones.add(btnCalcularTotal);

        c.gridx = 2; c.weightx = 0.0; c.fill = GridBagConstraints.NONE;
        p.add(botones, c);

        return p;
    }

    private JPanel construirTablaDescuentos() {
        JPanel p = new JPanel(new BorderLayout());
        p.setBorder(BorderFactory.createTitledBorder("Convenio y descuentos del paciente"));
        p.add(new JScrollPane(tablaDescuentos), BorderLayout.CENTER);
        return p;
    }

    private JPanel construirResumenTotal() {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.RIGHT, 20, 8));
        p.setBorder(BorderFactory.createTitledBorder("Resumen de Cobro"));

        Font negrita = lblTotalPagar.getFont().deriveFont(Font.BOLD, 14f);
        lblTotalPagar.setFont(negrita);

        p.add(new JLabel("Costo base:"));
        p.add(lblCostoBase);
        p.add(new JLabel("Descuento vigente:"));
        p.add(lblDescuentoPct);
        p.add(new JLabel("Total a pagar:"));
        p.add(lblTotalPagar);
        return p;
    }

    private void cargarTiposConsulta() {
        try {
            cmbTipoConsulta.removeAllItems();
            for (Opcion op : catalogos.listarTiposConsulta()) {
                cmbTipoConsulta.addItem(op);
            }
            cmbTipoConsulta.addActionListener(e -> mostrarCostoBase());
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Error cargando tipos de consulta: " + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void mostrarCostoBase() {
        Opcion tipo = (Opcion) cmbTipoConsulta.getSelectedItem();
        if (tipo == null || tipo.codigo() == null) return;
        try {
            BigDecimal base = dao.obtenerCostoBase(Integer.parseInt(tipo.codigo()));
            lblCostoBase.setText("$" + base.setScale(2, RoundingMode.HALF_UP));
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Error consultando costo base: " + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void consultarDescuentos() {
        String id = txtIdPaciente.getText().trim();
        if (id.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Ingresa la identificación del paciente.",
                    "Validación", JOptionPane.WARNING_MESSAGE);
            return;
        }
        try {
            if (!dao.existePaciente(id)) {
                modeloDescuentos.setRowCount(0);
                JOptionPane.showMessageDialog(this, "No existe un paciente con ID " + id,
                        "No encontrado", JOptionPane.ERROR_MESSAGE);
                return;
            }
            List<Object[]> filas = dao.listarDescuentosPaciente(id);
            modeloDescuentos.setRowCount(0);
            for (Object[] f : filas) {
                modeloDescuentos.addRow(f);
            }
            if (filas.isEmpty()) {
                JOptionPane.showMessageDialog(this, "El paciente no tiene convenio; no aplica descuento.",
                        "Sin convenio", JOptionPane.INFORMATION_MESSAGE);
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Error consultando descuentos: " + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void calcularTotal() {
        String id = txtIdPaciente.getText().trim();
        Opcion tipo = (Opcion) cmbTipoConsulta.getSelectedItem();
        if (id.isEmpty() || tipo == null) {
            JOptionPane.showMessageDialog(this, "Indica el ID del paciente y el tipo de consulta.",
                    "Validación", JOptionPane.WARNING_MESSAGE);
            return;
        }
        try {
            if (!dao.existePaciente(id)) {
                JOptionPane.showMessageDialog(this, "No existe un paciente con ID " + id,
                        "No encontrado", JOptionPane.ERROR_MESSAGE);
                return;
            }
            BigDecimal base = dao.obtenerCostoBase(Integer.parseInt(tipo.codigo()));
            BigDecimal pct = dao.obtenerPorcentajeDescuentoVigente(id);
            BigDecimal valorDesc = base.multiply(pct)
                    .divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
            BigDecimal total = base.subtract(valorDesc).setScale(2, RoundingMode.HALF_UP);

            lblCostoBase.setText("$" + base.setScale(2, RoundingMode.HALF_UP));
            lblDescuentoPct.setText(pct.stripTrailingZeros().toPlainString() + "% (-$" + valorDesc + ")");
            lblTotalPagar.setText("$" + total);

            consultarDescuentos();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Error calculando total: " + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }
}