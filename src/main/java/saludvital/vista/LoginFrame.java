package saludvital.vista;

import saludvital.modelo.UsuarioAutenticado;
import saludvital.servicio.AutenticacionServicio;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.sql.SQLException;
import java.util.Optional;

public class LoginFrame extends JFrame {

    private final JTextField txtLogin = new JTextField(18);
    private final JPasswordField txtClave = new JPasswordField(18);
    private final JButton btnIngresar = new JButton("Ingresar");
    private final AutenticacionServicio autenticacion = new AutenticacionServicio();

    public LoginFrame() {
        super("Centro Médico Salud Vital - Ingreso");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setContentPane(construirPanel());
        getRootPane().setDefaultButton(btnIngresar); // Enter = ingresar
        pack();
        setLocationRelativeTo(null);
        setResizable(false);
    }

    private JPanel construirPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(6, 6, 6, 6);
        c.anchor = GridBagConstraints.WEST;

        c.gridx = 0; c.gridy = 0; c.gridwidth = 2;
        JLabel titulo = new JLabel("Salud Vital");
        titulo.setFont(titulo.getFont().deriveFont(java.awt.Font.BOLD, 20f));
        panel.add(titulo, c);

        c.gridwidth = 1;
        c.gridx = 0; c.gridy = 1;
        panel.add(new JLabel("Usuario:"), c);
        c.gridx = 1;
        panel.add(txtLogin, c);

        c.gridx = 0; c.gridy = 2;
        panel.add(new JLabel("Contraseña:"), c);
        c.gridx = 1;
        panel.add(txtClave, c);

        c.gridx = 0; c.gridy = 3; c.gridwidth = 2;
        c.anchor = GridBagConstraints.EAST;
        panel.add(btnIngresar, c);

        btnIngresar.addActionListener(e -> intentarIngreso());
        return panel;
    }

    private void intentarIngreso() {
        String login = txtLogin.getText().trim();
        String clave = new String(txtClave.getPassword());
        if (login.isEmpty() || clave.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Ingresa usuario y contraseña.",
                    "Datos incompletos", JOptionPane.WARNING_MESSAGE);
            return;
        }
        try {
            Optional<UsuarioAutenticado> usuario = autenticacion.iniciarSesion(login, clave);
            if (usuario.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Usuario o contraseña incorrectos.",
                        "No se pudo ingresar", JOptionPane.ERROR_MESSAGE);
                txtClave.setText("");
                return;
            }
            new MenuPrincipalFrame(usuario.get()).setVisible(true);
            dispose();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this,
                    "Error de base de datos: " + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }
}
