package saludvital.vista.recepcion;

import saludvital.dao.CatalogoDAO;
import saludvital.modelo.Opcion;
import saludvital.modelo.Paciente;
import saludvital.servicio.PacienteServicio;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Pantalla "Pacientes" del recepcionista: buscar por documento y registrar un paciente nuevo. */
public class PacientesPanel extends JPanel {

    private final PacienteServicio servicio = new PacienteServicio();
    private final CatalogoDAO catalogos = new CatalogoDAO();

    // Busqueda
    private final JTextField txtBuscar = new JTextField(16);

    // Formulario
    private final JComboBox<String> cmbTipoDoc = new JComboBox<>(new String[]{"CC", "TI", "CE", "PA", "RC"});
    private final JTextField txtDocumento = new JTextField(16);
    private final JTextField txtNombres = new JTextField(20);
    private final JTextField txtApellidos = new JTextField(20);
    private final JTextField txtNacimiento = new JTextField(10);
    private final JTextField txtCorreo = new JTextField(20);
    private final JTextField txtCalle = new JTextField(20);
    private final JTextField txtCiudad = new JTextField(14);
    private final JTextField txtTelefonos = new JTextField(20);
    private final JComboBox<Opcion> cmbCategoria = new JComboBox<>();
    private final JComboBox<Opcion> cmbAseguradora = new JComboBox<>();
    private final JComboBox<Opcion> cmbEmpresa = new JComboBox<>();
    private final JTextField txtAcudiente = new JTextField(16);
    private final JLabel lblEstado = new JLabel(" ");

    public PacientesPanel() {
        setLayout(new BorderLayout(0, 8));
        setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));
        add(construirBusqueda(), BorderLayout.NORTH);
        add(construirFormulario(), BorderLayout.CENTER);
        add(construirBotones(), BorderLayout.SOUTH);
        add(new JScrollPane(construirFormulario()), BorderLayout.CENTER);
        cargarListas();
    }

    // ---------------------------------------------------------------- construccion de la pantalla

    private JPanel construirBusqueda() {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        p.setBorder(BorderFactory.createTitledBorder("Buscar paciente"));
        JButton btnBuscar = new JButton("Buscar");
        btnBuscar.addActionListener(e -> buscar());
        txtBuscar.addActionListener(e -> buscar()); // Enter tambien busca
        p.add(new JLabel("Documento:"));
        p.add(txtBuscar);
        p.add(btnBuscar);
        return p;
    }

    private JPanel construirFormulario() {
            JPanel p = new JPanel(new GridBagLayout());
            p.setBorder(BorderFactory.createTitledBorder("Datos del paciente"));
            GridBagConstraints c = new GridBagConstraints();
            c.insets = new Insets(3, 8, 3, 8);
            c.anchor = GridBagConstraints.WEST;

            int fila = 0;
            fila = agregar(p, c, fila, "Tipo de documento *", cmbTipoDoc);
            fila = agregar(p, c, fila, "Documento *", txtDocumento);
            fila = agregar(p, c, fila, "Nombres *", txtNombres);
            fila = agregar(p, c, fila, "Apellidos *", txtApellidos);
            fila = agregar(p, c, fila, "Fecha de nacimiento * (AAAA-MM-DD)", txtNacimiento);
            fila = agregar(p, c, fila, "Correo", txtCorreo);
            fila = agregar(p, c, fila, "Calle", txtCalle);
            fila = agregar(p, c, fila, "Ciudad", txtCiudad);
            fila = agregar(p, c, fila, "Teléfonos (separados por coma)", txtTelefonos);
            fila = agregar(p, c, fila, "Categoría *", cmbCategoria);
            fila = agregar(p, c, fila, "Aseguradora", cmbAseguradora);
            fila = agregar(p, c, fila, "Empresa con convenio", cmbEmpresa);
            agregar(p, c, fila, "Documento del acudiente", txtAcudiente);
            return p;
        }

        private int agregar(JPanel p, GridBagConstraints c, int fila, String etiqueta, java.awt.Component campo) {
            c.gridx = 0;
            c.gridy = fila;
            c.weightx = 0.0;
            c.fill = GridBagConstraints.NONE;
            p.add(new JLabel(etiqueta + ":"), c);

            c.gridx = 1;
            c.weightx = 1.0;
            c.fill = GridBagConstraints.HORIZONTAL;
            p.add(campo, c);
            return fila + 1;
        }

    private JPanel construirBotones() {
        JPanel p = new JPanel(new BorderLayout());
        JPanel botones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 4));
        JButton btnLimpiar = new JButton("Limpiar");
        JButton btnRegistrar = new JButton("Registrar paciente");
        btnLimpiar.addActionListener(e -> limpiar());
        btnRegistrar.addActionListener(e -> registrar());
        botones.add(btnLimpiar);
        botones.add(btnRegistrar);
        p.add(lblEstado, BorderLayout.WEST);
        p.add(botones, BorderLayout.EAST);
        return p;
    }

    // ---------------------------------------------------------------- listas desplegables

    private void cargarListas() {
        cmbAseguradora.addItem(Opcion.NINGUNA);
        cmbEmpresa.addItem(Opcion.NINGUNA);
        try {
            catalogos.listarCategorias().forEach(cmbCategoria::addItem);
            catalogos.listarAseguradoras().forEach(cmbAseguradora::addItem);
            catalogos.listarEmpresasConvenio().forEach(cmbEmpresa::addItem);
        } catch (SQLException | IllegalStateException ex) {
            lblEstado.setText("No se pudieron cargar las listas: " + ex.getMessage());
        }
    }

    // ---------------------------------------------------------------- acciones

    private void registrar() {
        try {
            Paciente p = leerFormulario();
            servicio.registrar(p);
            JOptionPane.showMessageDialog(this, "Paciente registrado correctamente.",
                    "Listo", JOptionPane.INFORMATION_MESSAGE);
            limpiar();
        } catch (IllegalArgumentException ex) { // validaciones y fecha mal escrita
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Revisa los datos", JOptionPane.WARNING_MESSAGE);
        } catch (SQLException | IllegalStateException ex) {
            JOptionPane.showMessageDialog(this, "Error de base de datos: " + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void buscar() {
        try {
            Optional<Paciente> encontrado = servicio.buscar(txtBuscar.getText());
            if (encontrado.isEmpty()) {
                JOptionPane.showMessageDialog(this, "No hay un paciente con ese documento.",
                        "Sin resultados", JOptionPane.INFORMATION_MESSAGE);
                return;
            }
            mostrar(encontrado.get());
            lblEstado.setText("Paciente cargado (solo consulta).");
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Revisa los datos", JOptionPane.WARNING_MESSAGE);
        } catch (SQLException | IllegalStateException ex) {
            JOptionPane.showMessageDialog(this, "Error de base de datos: " + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    // ---------------------------------------------------------------- formulario <-> modelo

    private Paciente leerFormulario() {
        LocalDate nacimiento;
        try {
            nacimiento = LocalDate.parse(txtNacimiento.getText().trim());
        } catch (DateTimeParseException ex) {
            throw new IllegalArgumentException("La fecha de nacimiento debe escribirse como AAAA-MM-DD (ej. 1990-05-23).");
        }
        Opcion categoria = (Opcion) cmbCategoria.getSelectedItem();
        if (categoria == null || categoria.codigo() == null) {
            throw new IllegalArgumentException("Elige una categoría de paciente.");
        }
        Opcion aseguradora = (Opcion) cmbAseguradora.getSelectedItem();
        Opcion empresa = (Opcion) cmbEmpresa.getSelectedItem();

        return new Paciente(
                txtDocumento.getText().trim(),
                (String) cmbTipoDoc.getSelectedItem(),
                txtNombres.getText().trim(),
                txtApellidos.getText().trim(),
                nacimiento,
                txtCorreo.getText().trim(),
                txtCalle.getText().trim(),
                txtCiudad.getText().trim(),
                separarTelefonos(txtTelefonos.getText()),
                LocalDate.now(),
                Integer.parseInt(categoria.codigo()),
                aseguradora == null || aseguradora.codigo() == null ? null : Integer.valueOf(aseguradora.codigo()),
                empresa == null ? null : empresa.codigo(),
                txtAcudiente.getText().isBlank() ? null : txtAcudiente.getText().trim());
    }

    private void mostrar(Paciente p) {
        cmbTipoDoc.setSelectedItem(p.tDocumento());
        txtDocumento.setText(p.nIdentificacion());
        txtNombres.setText(p.nombres());
        txtApellidos.setText(p.apellidos());
        txtNacimiento.setText(p.fNacimiento().toString());
        txtCorreo.setText(p.correo() == null ? "" : p.correo());
        txtCalle.setText(p.calle() == null ? "" : p.calle());
        txtCiudad.setText(p.ciudad() == null ? "" : p.ciudad());
        txtTelefonos.setText(String.join(", ", p.telefonos()));
        seleccionar(cmbCategoria, String.valueOf(p.codCategoria()));
        seleccionar(cmbAseguradora, p.codAseguradora() == null ? null : String.valueOf(p.codAseguradora()));
        seleccionar(cmbEmpresa, p.nit());
        txtAcudiente.setText(p.nIdAcudiente() == null ? "" : p.nIdAcudiente());
    }

    private void seleccionar(JComboBox<Opcion> combo, String codigo) {
        for (int i = 0; i < combo.getItemCount(); i++) {
            String actual = combo.getItemAt(i).codigo();
            if (codigo == null ? actual == null : codigo.equals(actual)) {
                combo.setSelectedIndex(i);
                return;
            }
        }
    }

    private List<String> separarTelefonos(String texto) {
        List<String> telefonos = new ArrayList<>();
        for (String parte : texto.split(",")) {
            if (!parte.isBlank()) {
                telefonos.add(parte.trim());
            }
        }
        return telefonos;
    }

    private void limpiar() {
        for (JTextField t : new JTextField[]{txtBuscar, txtDocumento, txtNombres, txtApellidos, txtNacimiento,
                txtCorreo, txtCalle, txtCiudad, txtTelefonos, txtAcudiente}) {
            t.setText("");
        }
        cmbTipoDoc.setSelectedIndex(0);
        if (cmbCategoria.getItemCount() > 0) {
            cmbCategoria.setSelectedIndex(0);
        }
        cmbAseguradora.setSelectedIndex(0);
        cmbEmpresa.setSelectedIndex(0);
        lblEstado.setText(" ");
    }
}
