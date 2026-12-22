package saludvital.vista.administracion;

import saludvital.dao.UsuarioAdminDAO;
import saludvital.dao.UsuarioAdminDAO.RolItem;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.SQLException;

public class UsuariosPanel extends JPanel {

    private final UsuarioAdminDAO dao = new UsuarioAdminDAO();
    private final JTextField txtLogin = new JTextField(14);
    private final JPasswordField txtClave = new JPasswordField(14);
    private final JComboBox<RolItem> cbRol = new JComboBox<>();
    private final JComboBox<String> cbEstado = new JComboBox<>(new String[]{"activo", "inactivo"});
    private final DefaultTableModel modelo = new DefaultTableModel(new Object[]{"Login", "Rol", "Estado"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable tabla = new JTable(modelo);

    public UsuariosPanel() {
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        JPanel form = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton btnCrear = new JButton("Crear");
        JButton btnActualizar = new JButton("Actualizar");
        JButton btnLimpiar = new JButton("Limpiar");

        form.add(new JLabel("Login:"));
        form.add(txtLogin);
        form.add(new JLabel("Contraseña (opc. al editar):"));
        form.add(txtClave);
        form.add(new JLabel("Rol:"));
        form.add(cbRol);
        form.add(new JLabel("Estado:"));
        form.add(cbEstado);
        form.add(btnCrear);
        form.add(btnActualizar);
        form.add(btnLimpiar);

        add(form, BorderLayout.NORTH);
        add(new JScrollPane(tabla), BorderLayout.CENTER);

        tabla.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && tabla.getSelectedRow() >= 0) {
                int r = tabla.getSelectedRow();
                txtLogin.setText(String.valueOf(modelo.getValueAt(r, 0)));
                txtLogin.setEditable(false);
                String rolNom = String.valueOf(modelo.getValueAt(r, 1));
                for (int i = 0; i < cbRol.getItemCount(); i++) {
                    if (cbRol.getItemAt(i).nombre().equals(rolNom)) {
                        cbRol.setSelectedIndex(i);
                        break;
                    }
                }
                cbEstado.setSelectedItem(String.valueOf(modelo.getValueAt(r, 2)));
                txtClave.setText("");
            }
        });

        btnCrear.addActionListener(e -> crear());
        btnActualizar.addActionListener(e -> actualizar());
        btnLimpiar.addActionListener(e -> limpiar());

        cargarRoles();
        cargarUsuarios();
    }

    private void cargarRoles() {
        try {
            cbRol.removeAllItems();
            for (RolItem r : dao.listarRoles()) {
                cbRol.addItem(r);
            }
        } catch (SQLException ex) {
            mostrarError("Error al cargar roles: " + ex.getMessage());
        }
    }

    private void cargarUsuarios() {
        try {
            modelo.setRowCount(0);
            for (Object[] fila : dao.listarUsuarios()) {
                modelo.addRow(fila);
            }
        } catch (SQLException ex) {
            mostrarError("Error al cargar usuarios: " + ex.getMessage());
        }
    }

    private void crear() {
        String login = txtLogin.getText().trim();
        String clave = new String(txtClave.getPassword());
        RolItem rol = (RolItem) cbRol.getSelectedItem();
        if (login.isEmpty() || clave.isEmpty() || rol == null) {
            mostrarError("Login, contraseña y rol son obligatorios.");
            return;
        }
        try {
            dao.crearUsuario(login, clave, (String) cbEstado.getSelectedItem(), rol.codRol());
            JOptionPane.showMessageDialog(this, "Usuario creado correctamente.");
            limpiar();
            cargarUsuarios();
        } catch (SQLException ex) {
            mostrarError("Error al crear usuario: " + ex.getMessage());
        }
    }

    private void actualizar() {
        String login = txtLogin.getText().trim();
        String clave = new String(txtClave.getPassword());
        RolItem rol = (RolItem) cbRol.getSelectedItem();
        if (login.isEmpty() || rol == null) {
            mostrarError("Seleccione un usuario de la tabla.");
            return;
        }
        try {
            dao.actualizarUsuario(login, (String) cbEstado.getSelectedItem(), rol.codRol(), clave);
            JOptionPane.showMessageDialog(this, "Usuario actualizado correctamente.");
            limpiar();
            cargarUsuarios();
        } catch (SQLException ex) {
            mostrarError("Error al actualizar usuario: " + ex.getMessage());
        }
    }

    private void limpiar() {
        txtLogin.setText("");
        txtLogin.setEditable(true);
        txtClave.setText("");
        tabla.clearSelection();
    }

    private void mostrarError(String msg) {
        JOptionPane.showMessageDialog(this, msg, "Usuarios", JOptionPane.ERROR_MESSAGE);
    }
}