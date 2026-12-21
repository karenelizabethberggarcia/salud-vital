package saludvital.vista.administracion;

import saludvital.db.Conexion;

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
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class AdminCatalogosPanel extends JPanel {

    private record CatalogoDef(String etiqueta, String tabla, String colCodigo) {
        @Override
        public String toString() {
            return etiqueta;
        }
    }

    private final JComboBox<CatalogoDef> cmbCatalogo = new JComboBox<>(new CatalogoDef[]{
            new CatalogoDef("Especialidades", "public.especialidad", "cod_especialidad"),
            new CatalogoDef("Aseguradoras", "public.aseguradora", "cod_aseguradora"),
            new CatalogoDef("Categorías de Paciente", "public.c_paciente", "cod_categoria"),
            new CatalogoDef("Tipos de Servicio", "public.tipo_servicio", "cod_tipo_servicio"),
            new CatalogoDef("Medios de Pago", "public.medio_pago", "cod_medio")
    });

    private final JTextField txtCodigo = new JTextField(6);
    private final JTextField txtNombre = new JTextField(20);

    private final DefaultTableModel modelo = new DefaultTableModel(
            new String[]{"Código", "Nombre"}, 0
    ) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable tabla = new JTable(modelo);

    public AdminCatalogosPanel() {
        setLayout(new BorderLayout(0, 8));
        setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));

        add(construirBarraSuperior(), BorderLayout.NORTH);
        add(new JScrollPane(tabla), BorderLayout.CENTER);
        add(construirPanelInferior(), BorderLayout.SOUTH);

        cmbCatalogo.addActionListener(e -> {
            cargar();
            sugerirCodigo();
        });

        tabla.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && tabla.getSelectedRow() >= 0) {
                int f = tabla.getSelectedRow();
                txtCodigo.setText(modelo.getValueAt(f, 0).toString());
                txtNombre.setText(modelo.getValueAt(f, 1).toString());
            }
        });

        cargar();
        sugerirCodigo();
    }

    private JPanel construirBarraSuperior() {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        p.add(new JLabel("Catálogo:"));
        p.add(cmbCatalogo);
        JButton btnRefrescar = new JButton("Refrescar");
        btnRefrescar.addActionListener(e -> {
            cargar();
            sugerirCodigo();
        });
        p.add(btnRefrescar);
        return p;
    }

    private JPanel construirPanelInferior() {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 4));
        p.setBorder(BorderFactory.createTitledBorder("Crear o Modificar Registro"));

        JButton btnNuevo = new JButton("Nuevo");
        JButton btnCrear = new JButton("Crear");
        JButton btnModificar = new JButton("Modificar");

        btnNuevo.addActionListener(e -> {
            txtNombre.setText("");
            tabla.clearSelection();
            sugerirCodigo();
        });
        btnCrear.addActionListener(e -> crear());
        btnModificar.addActionListener(e -> modificar());

        p.add(new JLabel("Código:"));
        p.add(txtCodigo);
        p.add(new JLabel("Nombre:"));
        p.add(txtNombre);
        p.add(btnNuevo);
        p.add(btnCrear);
        p.add(btnModificar);
        return p;
    }

    private CatalogoDef actual() {
        return (CatalogoDef) cmbCatalogo.getSelectedItem();
    }

    private void cargar() {
        CatalogoDef cat = actual();
        String sql = "SELECT " + cat.colCodigo() + ", nombre FROM " + cat.tabla() + " ORDER BY " + cat.colCodigo();
        try (Connection con = Conexion.obtener();
                PreparedStatement ps = con.prepareStatement(sql);
                ResultSet rs = ps.executeQuery()) {
            modelo.setRowCount(0);
            while (rs.next()) {
                modelo.addRow(new Object[]{rs.getInt(1), rs.getString(2)});
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Error cargando catálogo: " + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void sugerirCodigo() {
        CatalogoDef cat = actual();
        String sql = "SELECT COALESCE(MAX(" + cat.colCodigo() + "), 0) + 1 FROM " + cat.tabla();
        try (Connection con = Conexion.obtener();
                PreparedStatement ps = con.prepareStatement(sql);
                ResultSet rs = ps.executeQuery()) {
            txtCodigo.setText(rs.next() ? String.valueOf(rs.getInt(1)) : "1");
        } catch (SQLException ex) {
            txtCodigo.setText("1");
        }
    }

    private void crear() {
        CatalogoDef cat = actual();
        String nombre = txtNombre.getText().trim();
        if (nombre.isEmpty()) {
            JOptionPane.showMessageDialog(this, "El nombre no puede estar vacío.",
                    "Validación", JOptionPane.WARNING_MESSAGE);
            return;
        }
        String sql = "INSERT INTO " + cat.tabla() + " (" + cat.colCodigo() + ", nombre) VALUES (?, ?)";
        try (Connection con = Conexion.obtener();
                PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, Integer.parseInt(txtCodigo.getText().trim()));
            ps.setString(2, nombre);
            ps.executeUpdate();
            JOptionPane.showMessageDialog(this, "Registro creado correctamente.",
                    "Listo", JOptionPane.INFORMATION_MESSAGE);
            cargar();
            sugerirCodigo();
            txtNombre.setText("");
        } catch (SQLException ex) {
            if ("23505".equals(ex.getSQLState())) {
                JOptionPane.showMessageDialog(this, "No se permite repetir nombres ni códigos en este catálogo.",
                        "Duplicado", JOptionPane.WARNING_MESSAGE);
            } else {
                JOptionPane.showMessageDialog(this, "Error creando registro: " + ex.getMessage(),
                        "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void modificar() {
        CatalogoDef cat = actual();
        String nombre = txtNombre.getText().trim();
        if (nombre.isEmpty()) {
            JOptionPane.showMessageDialog(this, "El nombre no puede estar vacío.",
                    "Validación", JOptionPane.WARNING_MESSAGE);
            return;
        }
        String sql = "UPDATE " + cat.tabla() + " SET nombre = ? WHERE " + cat.colCodigo() + " = ?";
        try (Connection con = Conexion.obtener();
                PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, nombre);
            ps.setInt(2, Integer.parseInt(txtCodigo.getText().trim()));
            ps.executeUpdate();
            JOptionPane.showMessageDialog(this, "Registro modificado correctamente.",
                    "Listo", JOptionPane.INFORMATION_MESSAGE);
            cargar();
        } catch (SQLException ex) {
            if ("23505".equals(ex.getSQLState())) {
                JOptionPane.showMessageDialog(this, "Ya existe otro registro con ese nombre en este catálogo.",
                        "Duplicado", JOptionPane.WARNING_MESSAGE);
            } else {
                JOptionPane.showMessageDialog(this, "Error modificando registro: " + ex.getMessage(),
                        "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }
}