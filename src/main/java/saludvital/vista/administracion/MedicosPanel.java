package saludvital.vista.administracion;

import saludvital.dao.MedicoAdminDAO;
import saludvital.dao.MedicoAdminDAO.EspecialidadItem;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;

public class MedicosPanel extends JPanel {

    private final MedicoAdminDAO dao = new MedicoAdminDAO();

    private final JTextField txtId = new JTextField(10);
    private final JComboBox<String> cbTDoc = new JComboBox<>(new String[]{"CC", "CE", "PA"});
    private final JTextField txtNombres = new JTextField(12);
    private final JTextField txtApellidos = new JTextField(12);
    private final JTextField txtFNac = new JTextField("1985-01-01", 8);
    private final JTextField txtRMedico = new JTextField(10);
    private final JComboBox<EspecialidadItem> cbEsp = new JComboBox<>();
    private final JComboBox<String> cbEstado = new JComboBox<>(new String[]{"activo", "inactivo"});

    private final JSpinner spDia = new JSpinner(new SpinnerNumberModel(1, 1, 7, 1));
    private final JTextField txtInicio = new JTextField("08:00:00", 7);
    private final JTextField txtFin = new JTextField("12:00:00", 7);

    private final DefaultTableModel modMedicos = crearModelo(
            "ID", "Nombres", "Apellidos", "Reg. Médico", "Especialidad", "Estado", "Supervisor");
    private final DefaultTableModel modHorarios = crearModelo(
            "Día (1-7)", "Hora Inicio", "Hora Fin");

    private final JTable tablaMedicos = new JTable(modMedicos);

    public MedicosPanel() {
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        JPanel form = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton btnRegistrar = new JButton("Registrar médico");
        JButton btnCambiarEstado = new JButton("Cambiar estado");
        form.add(new JLabel("ID:")); form.add(txtId);
        form.add(cbTDoc);
        form.add(new JLabel("Nombres:")); form.add(txtNombres);
        form.add(new JLabel("Apellidos:")); form.add(txtApellidos);
        form.add(new JLabel("F.Nac:")); form.add(txtFNac);
        form.add(new JLabel("RM:")); form.add(txtRMedico);
        form.add(cbEsp);
        form.add(cbEstado);
        form.add(btnRegistrar);
        form.add(btnCambiarEstado);

        JPanel centro = new JPanel(new GridLayout(1, 2, 8, 0));
        JPanel pMed = new JPanel(new BorderLayout());
        pMed.setBorder(BorderFactory.createTitledBorder("Médicos"));
        pMed.add(new JScrollPane(tablaMedicos), BorderLayout.CENTER);

        JPanel pHor = new JPanel(new BorderLayout());
        pHor.setBorder(BorderFactory.createTitledBorder("Horarios del médico seleccionado"));
        JPanel topHor = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton btnAddHor = new JButton("Agregar horario");
        topHor.add(new JLabel("Día (1-7):")); topHor.add(spDia);
        topHor.add(new JLabel("Inicio:")); topHor.add(txtInicio);
        topHor.add(new JLabel("Fin:")); topHor.add(txtFin);
        topHor.add(btnAddHor);
        pHor.add(topHor, BorderLayout.NORTH);
        pHor.add(new JScrollPane(new JTable(modHorarios)), BorderLayout.CENTER);

        centro.add(pMed);
        centro.add(pHor);

        add(form, BorderLayout.NORTH);
        add(centro, BorderLayout.CENTER);

        tablaMedicos.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && tablaMedicos.getSelectedRow() >= 0) {
                String id = String.valueOf(modMedicos.getValueAt(tablaMedicos.getSelectedRow(), 0));
                cargarHorarios(id);
            }
        });

        btnRegistrar.addActionListener(e -> registrar());
        btnCambiarEstado.addActionListener(e -> cambiarEstado());
        btnAddHor.addActionListener(e -> agregarHorario());

        cargarEspecialidades();
        cargarMedicos();
    }

    private void cargarEspecialidades() {
        try {
            cbEsp.removeAllItems();
            for (EspecialidadItem e : dao.listarEspecialidades()) {
                cbEsp.addItem(e);
            }
        } catch (SQLException ex) {
            mostrarError("Error al cargar especialidades: " + ex.getMessage());
        }
    }

    private void cargarMedicos() {
        try {
            modMedicos.setRowCount(0);
            for (Object[] fila : dao.listarMedicos()) {
                modMedicos.addRow(fila);
            }
        } catch (SQLException ex) {
            mostrarError("Error al cargar médicos: " + ex.getMessage());
        }
    }

    private void cargarHorarios(String idMedico) {
        try {
            modHorarios.setRowCount(0);
            for (Object[] fila : dao.listarHorarios(idMedico)) {
                modHorarios.addRow(fila);
            }
        } catch (SQLException ex) {
            mostrarError("Error al cargar horarios: " + ex.getMessage());
        }
    }

    private void registrar() {
        EspecialidadItem esp = (EspecialidadItem) cbEsp.getSelectedItem();
        if (esp == null) return;
        try {
            dao.registrarMedico(
                    txtId.getText().trim(),
                    (String) cbTDoc.getSelectedItem(),
                    txtNombres.getText().trim(),
                    txtApellidos.getText().trim(),
                    LocalDate.parse(txtFNac.getText().trim()),
                    null,
                    txtRMedico.getText().trim(),
                    esp.cod(),
                    (String) cbEstado.getSelectedItem(),
                    null);
            JOptionPane.showMessageDialog(this, "Médico registrado.");
            cargarMedicos();
        } catch (Exception ex) {
            mostrarError("Error al registrar médico: " + ex.getMessage());
        }
    }

    private void cambiarEstado() {
        int r = tablaMedicos.getSelectedRow();
        if (r < 0) {
            mostrarError("Seleccione un médico.");
            return;
        }
        String id = String.valueOf(modMedicos.getValueAt(r, 0));
        try {
            dao.cambiarEstadoMedico(id, (String) cbEstado.getSelectedItem());
            cargarMedicos();
        } catch (SQLException ex) {
            mostrarError("Error al cambiar estado: " + ex.getMessage());
        }
    }

    private void agregarHorario() {
        int r = tablaMedicos.getSelectedRow();
        if (r < 0) {
            mostrarError("Seleccione un médico.");
            return;
        }
        String id = String.valueOf(modMedicos.getValueAt(r, 0));
        try {
            short dia = ((Integer) spDia.getValue()).shortValue();
            LocalTime ini = LocalTime.parse(txtInicio.getText().trim());
            LocalTime fin = LocalTime.parse(txtFin.getText().trim());
            dao.agregarHorario(id, dia, ini, fin);
            cargarHorarios(id);
        } catch (Exception ex) {
            mostrarError("Error al agregar horario (use HH:MM:SS): " + ex.getMessage());
        }
    }

    private static DefaultTableModel crearModelo(Object... columnas) {
        return new DefaultTableModel(columnas, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    private void mostrarError(String msg) {
        JOptionPane.showMessageDialog(this, msg, "Médicos y Horarios", JOptionPane.ERROR_MESSAGE);
    }
}