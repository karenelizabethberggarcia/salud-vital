package saludvital.vista.administracion;

import saludvital.dao.ConvenioDAO;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;

public class AdminConveniosPanel extends JPanel {

    private final ConvenioDAO dao = new ConvenioDAO();

    // Convenios
    private final JTextField txtNit = new JTextField(12);
    private final JTextField txtNombreEmpresa = new JTextField(20);
    private final DefaultTableModel modeloConvenios = new DefaultTableModel(
            new String[]{"NIT", "Empresa", "Estado"}, 0
    ) {
        @Override
        public boolean isCellEditable(int r, int c) {
            return false;
        }
    };
    private final JTable tablaConvenios = new JTable(modeloConvenios);

    // Descuentos
    private final JTextField txtCodDesc = new JTextField(6);
    private final JTextField txtPorcentaje = new JTextField(6);
    private final JTextField txtFInicio = new JTextField(LocalDate.now().toString(), 9);
    private final JTextField txtFFin = new JTextField(LocalDate.now().plusMonths(1).toString(), 9);
    private final DefaultTableModel modeloDescuentos = new DefaultTableModel(
            new String[]{"Código", "NIT", "Porcentaje (%)", "F. Inicio", "F. Fin"}, 0
    ) {
        @Override
        public boolean isCellEditable(int r, int c) {
            return false;
        }
    };
    private final JTable tablaDescuentos = new JTable(modeloDescuentos);

    public AdminConveniosPanel() {
        setLayout(new BorderLayout(0, 8));
        setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT,
                construirSeccionConvenios(), construirSeccionDescuentos());
        split.setResizeWeight(0.45);
        add(split, BorderLayout.CENTER);

        tablaConvenios.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && tablaConvenios.getSelectedRow() >= 0) {
                int f = tablaConvenios.getSelectedRow();
                String nit = modeloConvenios.getValueAt(f, 0).toString();
                txtNit.setText(nit);
                txtNombreEmpresa.setText(modeloConvenios.getValueAt(f, 1).toString());
                cargarDescuentos(nit);
            }
        });

        cargarConvenios();
        sugerirCodDescuento();
    }

    private JPanel construirSeccionConvenios() {
        JPanel p = new JPanel(new BorderLayout(0, 6));
        p.setBorder(BorderFactory.createTitledBorder("Empresas con Convenio"));

        JPanel form = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        JButton btnRegistrar = new JButton("Registrar Convenio");
        JButton btnActivar = new JButton("Activar");
        JButton btnDesactivar = new JButton("Desactivar");

        btnRegistrar.addActionListener(e -> registrarConvenio());
        btnActivar.addActionListener(e -> cambiarEstado("activo"));
        btnDesactivar.addActionListener(e -> cambiarEstado("inactivo"));

        form.add(new JLabel("NIT:"));
        form.add(txtNit);
        form.add(new JLabel("Nombre:"));
        form.add(txtNombreEmpresa);
        form.add(btnRegistrar);
        form.add(btnActivar);
        form.add(btnDesactivar);

        p.add(form, BorderLayout.NORTH);
        p.add(new JScrollPane(tablaConvenios), BorderLayout.CENTER);
        return p;
    }

    private JPanel construirSeccionDescuentos() {
        JPanel p = new JPanel(new BorderLayout(0, 6));
        p.setBorder(BorderFactory.createTitledBorder("Descuentos del Convenio Seleccionado"));

        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(4, 5, 4, 5);
        c.anchor = GridBagConstraints.WEST;

        c.gridx = 0; c.gridy = 0; form.add(new JLabel("Cod:"), c);
        c.gridx = 1; form.add(txtCodDesc, c);
        c.gridx = 2; form.add(new JLabel("% Desc:"), c);
        c.gridx = 3; form.add(txtPorcentaje, c);
        c.gridx = 4; form.add(new JLabel("Inicio (AAAA-MM-DD):"), c);
        c.gridx = 5; form.add(txtFInicio, c);
        c.gridx = 6; form.add(new JLabel("Fin (AAAA-MM-DD):"), c);
        c.gridx = 7; form.add(txtFFin, c);

        JButton btnAgregarDesc = new JButton("Agregar Descuento");
        btnAgregarDesc.addActionListener(e -> registrarDescuento());
        c.gridx = 8; form.add(btnAgregarDesc, c);

        p.add(form, BorderLayout.NORTH);
        p.add(new JScrollPane(tablaDescuentos), BorderLayout.CENTER);
        return p;
    }

    private void cargarConvenios() {
        try {
            modeloConvenios.setRowCount(0);
            for (Object[] fila : dao.listarConvenios()) {
                modeloConvenios.addRow(fila);
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Error cargando convenios: " + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void cargarDescuentos(String nit) {
        try {
            modeloDescuentos.setRowCount(0);
            for (Object[] fila : dao.listarDescuentosPorConvenio(nit)) {
                modeloDescuentos.addRow(fila);
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Error cargando descuentos: " + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void sugerirCodDescuento() {
        try {
            txtCodDesc.setText(String.valueOf(dao.siguienteCodigoDescuento()));
        } catch (SQLException ex) {
            txtCodDesc.setText("1");
        }
    }

    private void registrarConvenio() {
        try {
            dao.registrarConvenio(txtNit.getText(), txtNombreEmpresa.getText());
            JOptionPane.showMessageDialog(this, "Convenio registrado correctamente.",
                    "Listo", JOptionPane.INFORMATION_MESSAGE);
            cargarConvenios();
        } catch (SQLException ex) {
            if ("23505".equals(ex.getSQLState())) {
                JOptionPane.showMessageDialog(this, "Ya existe un convenio con ese NIT.",
                        "Duplicado", JOptionPane.WARNING_MESSAGE);
            } else {
                JOptionPane.showMessageDialog(this, "Error registrando convenio: " + ex.getMessage(),
                        "Error", JOptionPane.ERROR_MESSAGE);
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                    "Validación", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void cambiarEstado(String nuevoEstado) {
        int fila = tablaConvenios.getSelectedRow();
        if (fila < 0) {
            JOptionPane.showMessageDialog(this, "Selecciona un convenio de la tabla.",
                    "Aviso", JOptionPane.WARNING_MESSAGE);
            return;
        }
        String nit = modeloConvenios.getValueAt(fila, 0).toString();
        try {
            dao.cambiarEstadoConvenio(nit, nuevoEstado);
            JOptionPane.showMessageDialog(this, "Convenio marcado como " + nuevoEstado + ".",
                    "Listo", JOptionPane.INFORMATION_MESSAGE);
            cargarConvenios();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error cambiando estado: " + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void registrarDescuento() {
        String nit = txtNit.getText().trim();
        if (nit.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Selecciona o escribe el NIT de un convenio.",
                    "Aviso", JOptionPane.WARNING_MESSAGE);
            return;
        }
        try {
            int cod = Integer.parseInt(txtCodDesc.getText().trim());
            BigDecimal pct = new BigDecimal(txtPorcentaje.getText().trim());
            LocalDate inicio = LocalDate.parse(txtFInicio.getText().trim());
            LocalDate fin = LocalDate.parse(txtFFin.getText().trim());

            dao.registrarDescuento(cod, nit, pct, inicio, fin);
            JOptionPane.showMessageDialog(this, "Descuento agregado correctamente.",
                    "Listo", JOptionPane.INFORMATION_MESSAGE);
            cargarDescuentos(nit);
            sugerirCodDescuento();
            txtPorcentaje.setText("");
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error agregando descuento: " + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }
}