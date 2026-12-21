package saludvital.vista.administracion;

import saludvital.dao.SrvAdicionalDAO;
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
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.math.BigDecimal;
import java.sql.SQLException;

public class AdminServiciosPanel extends JPanel {

    private final SrvAdicionalDAO dao = new SrvAdicionalDAO();

    private final JTextField txtCodigo = new JTextField(8);
    private final JTextField txtNombre = new JTextField(20);
    private final JTextField txtCosto = new JTextField(12);
    private final JComboBox<Opcion> cmbTipo = new JComboBox<>();

    private final DefaultTableModel modelo = new DefaultTableModel(
            new String[]{"Código", "Nombre Servicio", "Costo Unitario ($)", "Cod. Tipo", "Tipo de Servicio"}, 0
    ) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable tabla = new JTable(modelo);

    public AdminServiciosPanel() {
        setLayout(new BorderLayout(0, 8));
        setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));

        add(construirFormulario(), BorderLayout.NORTH);
        add(new JScrollPane(tabla), BorderLayout.CENTER);

        tabla.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && tabla.getSelectedRow() >= 0) {
                int f = tabla.getSelectedRow();
                txtCodigo.setText(modelo.getValueAt(f, 0).toString());
                txtNombre.setText(modelo.getValueAt(f, 1).toString());
                txtCosto.setText(modelo.getValueAt(f, 2).toString());
                String codTipo = modelo.getValueAt(f, 3).toString();
                for (int i = 0; i < cmbTipo.getItemCount(); i++) {
                    if (codTipo.equals(cmbTipo.getItemAt(i).codigo())) {
                        cmbTipo.setSelectedIndex(i);
                        break;
                    }
                }
            }
        });

        cargarTipos();
        cargarTabla();
        sugerirCodigo();
    }

    private JPanel construirFormulario() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setBorder(BorderFactory.createTitledBorder("Gestionar Servicios Adicionales"));
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(4, 6, 4, 6);
        c.anchor = GridBagConstraints.WEST;

        agregarCampo(p, c, 0, 0, "Código:", txtCodigo);
        agregarCampo(p, c, 2, 0, "Nombre:", txtNombre);
        agregarCampo(p, c, 0, 1, "Costo Unitario ($):", txtCosto);
        agregarCampo(p, c, 2, 1, "Tipo de Servicio:", cmbTipo);

        JPanel botones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        JButton btnNuevo = new JButton("Nuevo");
        JButton btnRegistrar = new JButton("Registrar");
        JButton btnActualizar = new JButton("Actualizar");

        btnNuevo.addActionListener(e -> {
            txtNombre.setText("");
            txtCosto.setText("");
            tabla.clearSelection();
            sugerirCodigo();
        });
        btnRegistrar.addActionListener(e -> registrar());
        btnActualizar.addActionListener(e -> actualizar());

        botones.add(btnNuevo);
        botones.add(btnRegistrar);
        botones.add(btnActualizar);

        c.gridx = 0;
        c.gridy = 2;
        c.gridwidth = 4;
        c.fill = GridBagConstraints.HORIZONTAL;
        p.add(botones, c);

        return p;
    }

    private void agregarCampo(JPanel p, GridBagConstraints c, int x, int y,
                              String etiqueta, java.awt.Component comp) {
        c.gridwidth = 1;
        c.gridx = x;
        c.gridy = y;
        c.weightx = 0.0;
        c.fill = GridBagConstraints.NONE;
        p.add(new JLabel(etiqueta), c);

        c.gridx = x + 1;
        c.weightx = 1.0;
        c.fill = GridBagConstraints.HORIZONTAL;
        p.add(comp, c);
    }

    private void cargarTipos() {
        try {
            cmbTipo.removeAllItems();
            for (Opcion op : dao.listarTiposServicio()) {
                cmbTipo.addItem(op);
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Error cargando tipos de servicio: " + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void cargarTabla() {
        try {
            modelo.setRowCount(0);
            for (Object[] fila : dao.listar()) {
                modelo.addRow(fila);
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Error cargando servicios: " + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void sugerirCodigo() {
        try {
            txtCodigo.setText(String.valueOf(dao.siguienteCodigo()));
        } catch (SQLException ex) {
            txtCodigo.setText("1");
        }
    }

    private void registrar() {
        try {
            int cod = Integer.parseInt(txtCodigo.getText().trim());
            String nombre = txtNombre.getText().trim();
            BigDecimal costo = new BigDecimal(txtCosto.getText().trim());
            Opcion tipo = (Opcion) cmbTipo.getSelectedItem();
            if (tipo == null) {
                throw new IllegalArgumentException("Selecciona un tipo de servicio.");
            }
            dao.registrar(cod, nombre, costo, Integer.parseInt(tipo.codigo()));
            JOptionPane.showMessageDialog(this, "Servicio registrado correctamente.",
                    "Listo", JOptionPane.INFORMATION_MESSAGE);
            cargarTabla();
            sugerirCodigo();
        } catch (SQLException ex) {
            if ("23505".equals(ex.getSQLState())) {
                JOptionPane.showMessageDialog(this, "Ya existe un servicio con ese código o nombre.",
                        "Duplicado", JOptionPane.WARNING_MESSAGE);
            } else {
                JOptionPane.showMessageDialog(this, "Error registrando servicio: " + ex.getMessage(),
                        "Error", JOptionPane.ERROR_MESSAGE);
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error: " + ex.getMessage(),
                    "Validación", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void actualizar() {
        try {
            int cod = Integer.parseInt(txtCodigo.getText().trim());
            String nombre = txtNombre.getText().trim();
            BigDecimal costo = new BigDecimal(txtCosto.getText().trim());
            Opcion tipo = (Opcion) cmbTipo.getSelectedItem();
            if (tipo == null) {
                throw new IllegalArgumentException("Selecciona un tipo de servicio.");
            }
            dao.actualizar(cod, nombre, costo, Integer.parseInt(tipo.codigo()));
            JOptionPane.showMessageDialog(this, "Servicio actualizado correctamente.",
                    "Listo", JOptionPane.INFORMATION_MESSAGE);
            cargarTabla();
        } catch (SQLException ex) {
            if ("23505".equals(ex.getSQLState())) {
                JOptionPane.showMessageDialog(this, "Ya existe otro servicio con ese nombre.",
                        "Duplicado", JOptionPane.WARNING_MESSAGE);
            } else {
                JOptionPane.showMessageDialog(this, "Error actualizando servicio: " + ex.getMessage(),
                        "Error", JOptionPane.ERROR_MESSAGE);
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error: " + ex.getMessage(),
                    "Validación", JOptionPane.WARNING_MESSAGE);
        }
    }
}